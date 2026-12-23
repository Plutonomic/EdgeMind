package com.edgemind.llm

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class ProvidersTest {
    private lateinit var server: MockWebServer
    private val msgs = listOf(ChatMessage(Role.SYSTEM, "sys"), ChatMessage(Role.USER, "hi"))

    @Before fun setUp() { server = MockWebServer().apply { start() } }
    @After fun tearDown() = server.shutdown()

    private fun sse(vararg lines: String) = MockResponse()
        .setHeader("Content-Type", "text/event-stream")
        .setBody(lines.joinToString("\n\n") { "data: $it" } + "\n\n")

    @Test fun openAiCompat_streamsDeltas_andSendsAuth() = runBlocking {
        server.enqueue(sse(
            """{"choices":[{"delta":{"role":"assistant"}}]}""",
            """{"choices":[{"delta":{"content":"Hel"}}]}""",
            """{"choices":[{"delta":{"content":"lo"}}]}""",
            "[DONE]",
        ))
        val p = OpenAICompatProvider(server.url("/v1").toString(), "k123", "m")
        assertEquals(listOf("Hel", "lo"), p.chat(msgs).toList())
        val req = server.takeRequest()
        assertEquals("/v1/chat/completions", req.path)
        assertEquals("Bearer k123", req.getHeader("Authorization"))
        assertTrue(req.body.readUtf8().contains("\"role\":\"system\""))
    }

    @Test fun openAiCompat_noKey_noAuthHeader() = runBlocking {
        server.enqueue(sse("[DONE]"))
        OpenAICompatProvider(server.url("/v1").toString(), "", "m").chat(msgs).toList()
        assertNull(server.takeRequest().getHeader("Authorization"))
    }

    @Test fun openAiCompat_httpError_throws() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401).setBody("bad key"))
        val e = runCatching { OpenAICompatProvider(server.url("/v1").toString(), "x", "m").chat(msgs).toList() }.exceptionOrNull()
        assertTrue(e is LlmException && e.message!!.contains("401"))
    }

    @Test fun anthropic_streamsText_andLiftsSystem() = runBlocking {
        server.enqueue(MockResponse().setBody(
            "event: message_start\ndata: {\"type\":\"message_start\"}\n\n" +
            "event: content_block_delta\ndata: {\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"Hi\"}}\n\n" +
            "event: message_stop\ndata: {\"type\":\"message_stop\"}\n\n"))
        val p = AnthropicProvider("key", "claude-haiku-5-5", server.url("/").toString())
        assertEquals(listOf("Hi"), p.chat(msgs).toList())
        val req = server.takeRequest()
        assertEquals("/v1/messages", req.path)
        assertEquals("key", req.getHeader("x-api-key"))
        val body = req.body.readUtf8()
        assertTrue(body.contains("\"system\":\"sys\""))
        assertFalse(body.contains("\"role\":\"system\""))
    }

    private class Fake(val out: List<String>, val failAfter: Int = -1) : LlmProvider {
        override val id = "fake"; override val isLocal = false
        override fun chat(messages: List<ChatMessage>, params: GenParams): Flow<String> = flow {
            out.forEachIndexed { i, s -> if (i == failAfter) throw LlmException("boom"); emit(s) }
            if (failAfter == out.size) throw LlmException("boom")
        }
    }

    @Test fun router_fallsBack_whenPreferredFailsBeforeOutput() = runBlocking {
        val r = LlmRouter(local = { Fake(listOf("x"), failAfter = 0) }, cloud = { Fake(listOf("cloud")) })
        assertEquals(listOf("cloud"), r.chat(msgs, RoutePolicy.LOCAL_FIRST).toList())
    }

    @Test fun router_usesLocal_whenCloudMissing() = runBlocking {
        val r = LlmRouter(local = { Fake(listOf("local")) }, cloud = { null })
        assertEquals(listOf("local"), r.chat(msgs, RoutePolicy.CLOUD_FIRST).toList())
    }

    @Test fun router_noFallback_afterPartialOutput() = runBlocking {
        val r = LlmRouter(local = { Fake(listOf("a", "b"), failAfter = 1) }, cloud = { Fake(listOf("cloud")) })
        assertTrue(runCatching { r.chat(msgs, RoutePolicy.LOCAL_FIRST).toList() }.isFailure)
    }
}
