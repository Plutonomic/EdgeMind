package com.edgemind.llm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Any OpenAI-compatible `/chat/completions` server: NVIDIA NIM, Ollama (`http://host:11434/v1`),
 * Gemini (`https://generativelanguage.googleapis.com/v1beta/openai`), OpenRouter, LM Studio, vLLM...
 *
 * @param baseUrl URL up to and including the version segment, e.g. `https://integrate.api.nvidia.com/v1`.
 */
class OpenAICompatProvider(
    private val baseUrl: String,
    private val apiKey: String?,
    private val model: String,
    private val client: OkHttpClient = Http.client,
    override val id: String = "openai-compat",
) : LlmProvider {
    override val isLocal = false

    override fun chat(messages: List<ChatMessage>, params: GenParams): Flow<String> = flow {
        val body = buildJsonObject {
            put("model", model)
            put("stream", true)
            put("temperature", params.temperature)
            put("max_tokens", params.maxTokens)
            putJsonArray("messages") {
                messages.forEach { m ->
                    addJsonObject {
                        put("role", m.role.name.lowercase())
                        put("content", m.content)
                    }
                }
            }
        }
        val req = Request.Builder()
            .url(baseUrl.trimEnd('/') + "/chat/completions")
            .post(body.toString().toRequestBody(JSON))
            .header("Accept", "text/event-stream")
            .apply { if (!apiKey.isNullOrBlank()) header("Authorization", "Bearer $apiKey") }
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw LlmException(resp.errorText())
            resp.forEachSseData { data ->
                if (data == "[DONE]" || data.isEmpty()) return@forEachSseData
                val obj = Json.parseToJsonElement(data).jsonObject
                obj["error"]?.let { throw LlmException(it.toString()) }
                val delta = obj["choices"]?.jsonArray?.firstOrNull()
                    ?.jsonObject?.get("delta")?.jsonObject
                    ?.get("content")?.jsonPrimitive?.contentOrNull
                if (!delta.isNullOrEmpty()) emit(delta)
            }
        }
    }.flowOn(Dispatchers.IO)

    companion object { private val JSON = "application/json".toMediaType() }
}
