package com.edgemind.llm

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

enum class RoutePolicy { LOCAL_ONLY, LOCAL_FIRST, CLOUD_FIRST, CLOUD_ONLY }

/**
 * Picks a provider per request. With a *_FIRST policy it falls back to the other side
 * if the preferred one is missing or fails before producing any output.
 */
class LlmRouter(
    private val local: () -> LlmProvider?,
    private val cloud: () -> LlmProvider?,
) {
    fun chat(
        messages: List<ChatMessage>,
        policy: RoutePolicy,
        params: GenParams = GenParams(),
    ): Flow<String> = flow {
        val order = when (policy) {
            RoutePolicy.LOCAL_ONLY -> listOf(local())
            RoutePolicy.LOCAL_FIRST -> listOf(local(), cloud())
            RoutePolicy.CLOUD_FIRST -> listOf(cloud(), local())
            RoutePolicy.CLOUD_ONLY -> listOf(cloud())
        }.filterNotNull()
        if (order.isEmpty()) throw LlmException("No provider configured for policy $policy")

        val errors = mutableListOf<Pair<String, Throwable>>()
        for (p in order) {
            var emitted = false
            try {
                p.chat(messages, params).collect { emitted = true; emit(it) }
                return@flow
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (emitted) throw e // can't fall back after partial output
                errors += p.id to e
            }
        }
        throw LlmException(
            errors.joinToString("\n") { (id, e) -> "$id: ${e.message ?: e::class.simpleName}" },
            errors.lastOrNull()?.second,
        )
    }
}
