// JNI bridge: load a GGUF model and run a one-shot chat completion, streaming UTF-8 bytes back.
#include <jni.h>
#include <android/log.h>
#include <algorithm>
#include <string>
#include <thread>
#include <vector>

#include "llama.h"
#include "common.h"
#include "chat.h"
#include "sampling.h"

#define TAG "EdgeMindLlama"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

namespace {

struct Engine {
    llama_model * model = nullptr;
    llama_context * ctx = nullptr;
    common_chat_templates_ptr templates;
    int n_ctx = 0;
    int n_batch = 512;
};

void throw_java(JNIEnv * env, const std::string & msg) {
    env->ThrowNew(env->FindClass("java/lang/IllegalStateException"), msg.c_str());
}

std::string jstr(JNIEnv * env, jstring s) {
    const char * c = env->GetStringUTFChars(s, nullptr);
    std::string out(c);
    env->ReleaseStringUTFChars(s, c);
    return out;
}

} // namespace

extern "C" {

JNIEXPORT void JNICALL
Java_com_edgemind_llama_LlamaNative_backendInit(JNIEnv *, jobject) {
    llama_backend_init();
}

JNIEXPORT jlong JNICALL
Java_com_edgemind_llama_LlamaNative_load(JNIEnv * env, jobject, jstring jpath, jint n_ctx, jint n_threads) {
    const std::string path = jstr(env, jpath);

    llama_model_params mp = llama_model_default_params();
    mp.load_mode = LLAMA_LOAD_MODE_MMAP; // keeps RSS low: weights are paged in from the file
    llama_model * model = llama_model_load_from_file(path.c_str(), mp);
    if (!model) { throw_java(env, "Failed to load model: " + path); return 0; }

    const int threads = n_threads > 0 ? n_threads
        : std::max(2, std::min(6, (int) std::thread::hardware_concurrency() - 2));

    llama_context_params cp = llama_context_default_params();
    cp.n_ctx = n_ctx;
    cp.n_batch = 512;
    cp.n_ubatch = 512;
    cp.n_threads = threads;
    cp.n_threads_batch = threads;
    llama_context * ctx = llama_init_from_model(model, cp);
    if (!ctx) { llama_model_free(model); throw_java(env, "Failed to create context"); return 0; }

    auto * e = new Engine();
    e->model = model;
    e->ctx = ctx;
    e->templates = common_chat_templates_init(model, "");
    e->n_ctx = (int) llama_n_ctx(ctx);
    e->n_batch = (int) llama_n_batch(ctx);
    LOGI("Loaded %s, n_ctx=%d threads=%d", path.c_str(), e->n_ctx, threads);
    return reinterpret_cast<jlong>(e);
}

JNIEXPORT void JNICALL
Java_com_edgemind_llama_LlamaNative_free(JNIEnv *, jobject, jlong handle) {
    auto * e = reinterpret_cast<Engine *>(handle);
    if (!e) return;
    e->templates.reset();
    if (e->ctx) llama_free(e->ctx);
    if (e->model) llama_model_free(e->model);
    delete e;
}

/**
 * Generates a reply. roles/contents are parallel arrays ("system" | "user" | "assistant").
 * callback.onBytes(byte[]) receives raw UTF-8 pieces (may split a character); returning false stops.
 * Returns the number of generated tokens.
 */
JNIEXPORT jint JNICALL
Java_com_edgemind_llama_LlamaNative_generate(JNIEnv * env, jobject, jlong handle,
        jobjectArray roles, jobjectArray contents, jint max_tokens, jfloat temperature, jobject callback) {
    auto * e = reinterpret_cast<Engine *>(handle);
    if (!e) { throw_java(env, "Model not loaded"); return 0; }

    jclass cb_cls = env->GetObjectClass(callback);
    jmethodID on_bytes = env->GetMethodID(cb_cls, "onBytes", "([B)Z");

    // 1. Format the conversation with the model's own (Jinja) chat template.
    common_chat_templates_inputs in;
    const jsize n = env->GetArrayLength(roles);
    for (jsize i = 0; i < n; i++) {
        common_chat_msg m;
        m.role = jstr(env, (jstring) env->GetObjectArrayElement(roles, i));
        m.content = jstr(env, (jstring) env->GetObjectArrayElement(contents, i));
        in.messages.push_back(std::move(m));
    }
    in.add_generation_prompt = true;
    in.use_jinja = true;
    in.enable_thinking = false; // short tasks: skip <think> on Qwen3-style models
    std::string prompt;
    try {
        prompt = common_chat_templates_apply(e->templates.get(), in).prompt.str();
    } catch (const std::exception & ex) {
        throw_java(env, std::string("Chat template failed: ") + ex.what());
        return 0;
    }

    // 2. Tokenize; keep the tail if the prompt would not leave room to answer.
    std::vector<llama_token> tokens = common_tokenize(e->ctx, prompt, /*add_special*/ true, /*parse_special*/ true);
    const int budget = e->n_ctx - max_tokens - 8;
    if (budget <= 0) { throw_java(env, "max_tokens exceeds context size"); return 0; }
    if ((int) tokens.size() > budget) tokens.erase(tokens.begin(), tokens.end() - budget);

    // 3. Fresh state for every request (one-shot tasks; no chat history is kept).
    llama_memory_clear(llama_get_memory(e->ctx), true);

    common_batch batch(e->ctx);
    int pos = 0;
    for (size_t i = 0; i < tokens.size(); i += e->n_batch) {
        batch.clear();
        const size_t end = std::min(tokens.size(), i + e->n_batch);
        for (size_t j = i; j < end; j++) batch.add(tokens[j], pos++, 0, j == tokens.size() - 1);
        if (llama_process(e->ctx, LLAMA_PROCESS_TYPE_DECODE, batch.get()) != 0) {
            throw_java(env, "Prompt decode failed");
            return 0;
        }
    }

    // 4. Sample.
    common_params_sampling sp;
    sp.temp = temperature;
    common_sampler * smpl = common_sampler_init(e->model, sp);
    const llama_vocab * vocab = llama_model_get_vocab(e->model);

    int produced = 0;
    for (; produced < max_tokens; produced++) {
        const llama_token tok = common_sampler_sample(smpl, e->ctx, -1);
        common_sampler_accept(smpl, tok, true);
        if (llama_vocab_is_eog(vocab, tok)) break;

        const std::string piece = common_token_to_piece(e->ctx, tok, /*special*/ false);
        if (!piece.empty()) {
            jbyteArray arr = env->NewByteArray((jsize) piece.size());
            env->SetByteArrayRegion(arr, 0, (jsize) piece.size(), (const jbyte *) piece.data());
            const jboolean keep_going = env->CallBooleanMethod(callback, on_bytes, arr);
            env->DeleteLocalRef(arr);
            if (env->ExceptionCheck() || !keep_going) { produced++; break; }
        }

        batch.clear();
        batch.add(tok, pos++, 0, true);
        if (llama_process(e->ctx, LLAMA_PROCESS_TYPE_DECODE, batch.get()) != 0) {
            LOGE("decode failed at pos %d", pos);
            break;
        }
    }
    common_sampler_free(smpl);
    return produced;
}

JNIEXPORT jstring JNICALL
Java_com_edgemind_llama_LlamaNative_systemInfo(JNIEnv * env, jobject) {
    return env->NewStringUTF(llama_print_system_info());
}

} // extern "C"
