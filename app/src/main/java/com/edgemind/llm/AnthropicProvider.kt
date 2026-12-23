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

/** Claude via the native Messages API (system prompt is a top-level field, not a message). */
class AnthropicProvider(
    private val apiKey: String,
    private val model: String = "claude-haiku-5-5",
    private val baseUrl: String = "https://api.anthropic.com",
    private val client: OkHttpClient = Http.client,
) : LlmProvider {
    override val id = "anthropic"
    override val isLocal = false

    override fun chat(messages: List<ChatMessage>, params: GenParams): Flow<String> = flow {
        val system = messages.filter { it.role == Role.SYSTEM }.joinToString("\n\n") { it.content }
        val body = buildJsonObject {
            put("model", model)
            put("stream", true)
            put("max_tokens", params.maxTokens)
            put("temperature", params.temperature)
            if (system.isNotBlank()) put("system", system)
            putJsonArray("messages") {
                messages.filter { it.role != Role.SYSTEM }.forEach { m ->
                    addJsonObject {
                        put("role", m.role.name.lowercase())
                        put("content", m.content)
                    }
                }
            }
        }
        val req = Request.Builder()
            .url(baseUrl.trimEnd('/') + "/v1/messages")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("x-api-key", apiKey)
            .header("anthropic-version", "2023-06-01")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw LlmException(resp.errorText())
            resp.forEachSseData { data ->
                if (data.isEmpty()) return@forEachSseData
                val obj = Json.parseToJsonElement(data).jsonObject
                when (obj["type"]?.jsonPrimitive?.contentOrNull) {
                    "content_block_delta" -> obj["delta"]?.jsonObject?.get("text")
                        ?.jsonPrimitive?.contentOrNull?.let { emit(it) }
                    "error" -> throw LlmException(obj["error"].toString())
                }
            }
        }
    }.flowOn(Dispatchers.IO)
}
