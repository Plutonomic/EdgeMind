package com.edgemind.llm

import kotlinx.coroutines.flow.Flow

enum class Role { SYSTEM, USER, ASSISTANT }

data class ChatMessage(val role: Role, val content: String)

data class GenParams(
    val temperature: Double = 0.3,
    val maxTokens: Int = 512,
)

class LlmException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A backend that can generate a chat completion as a stream of text chunks. */
interface LlmProvider {
    val id: String
    /** True when this provider runs fully on-device (no network). */
    val isLocal: Boolean

    fun chat(messages: List<ChatMessage>, params: GenParams = GenParams()): Flow<String>
}
