package com.edgemind.llm

import com.edgemind.llama.LlamaEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** On-device inference through llama.cpp. Shares one [LlamaEngine] so the model stays loaded. */
class LocalLlamaProvider(
    private val engine: LlamaEngine,
    private val modelPath: String,
) : LlmProvider {
    override val id = "local"
    override val isLocal = true

    override fun chat(messages: List<ChatMessage>, params: GenParams): Flow<String> = flow {
        checkModelFile(java.io.File(modelPath))
        val msgs = messages.map { it.role.name.lowercase() to it.content }
        val filter = ThinkFilter()
        engine.generate(modelPath, msgs, params.maxTokens, params.temperature.toFloat())
            .collect { chunk -> filter.push(chunk).takeIf { it.isNotEmpty() }?.let { emit(it) } }
    }
}

/** Drops a leading `<think>...</think>` block that some reasoning models emit even when asked not to. */
internal class ThinkFilter {
    private var buf = StringBuilder()
    private var passthrough = false

    fun push(chunk: String): String {
        if (passthrough) return chunk
        buf.append(chunk)
        val s = buf.trimStart().toString()
        if (s.startsWith("<think>")) {
            val end = s.indexOf("</think>")
            if (end < 0) return ""
            passthrough = true
            return s.substring(end + "</think>".length).trimStart()
        }
        if (s.isNotEmpty() && !"<think>".startsWith(s.take(7))) {
            passthrough = true
            return s
        }
        return ""
    }
}

/** Fails fast with a clear message for missing, truncated or non-GGUF files (e.g. an interrupted download). */
internal fun checkModelFile(f: java.io.File) {
    if (!f.exists()) throw LlmException("Model file missing: ${f.name}. Pick a model in the Models tab.")
    val magic = ByteArray(4)
    val n = runCatching { f.inputStream().use { it.read(magic) } }.getOrDefault(-1)
    if (n != 4 || String(magic, Charsets.US_ASCII) != "GGUF")
        throw LlmException("${f.name} is not a valid GGUF model. Delete it and download again.")
    val expected = com.edgemind.models.ModelCatalog.byFileName(f.name)?.sizeBytes ?: 0L
    if (expected > 0 && f.length() != expected)
        throw LlmException("${f.name} is incomplete (${f.length() / 1_000_000} of ${expected / 1_000_000} MB). Delete it and download again.")
}
