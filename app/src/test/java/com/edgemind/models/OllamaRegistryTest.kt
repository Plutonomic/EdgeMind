package com.edgemind.models

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class OllamaRegistryTest {
    @Test fun parse_names() {
        assertEquals("library/qwen3" to "0.6b", OllamaRegistry.parse("qwen3:0.6b"))
        assertEquals("library/gemma3" to "latest", OllamaRegistry.parse("ollama:gemma3"))
        assertEquals("me/custom" to "q4", OllamaRegistry.parse("me/custom:q4"))
        assertEquals("ollama-qwen3-0.6b.gguf", OllamaRegistry.fileNameFor("qwen3:0.6b"))
    }

    @Test fun resolve_picksModelLayer() = runBlocking {
        val server = MockWebServer().apply { start() }
        server.enqueue(MockResponse().setBody("""{"layers":[
            {"mediaType":"application/vnd.ollama.image.template","digest":"sha256:t","size":10},
            {"mediaType":"application/vnd.ollama.image.model","digest":"sha256:abc","size":12345}]}"""))
        val base = server.url("").toString().trimEnd('/')
        val blob = OllamaRegistry(OkHttpClient(), base).resolve("qwen3:0.6b")
        assertEquals("$base/v2/library/qwen3/blobs/sha256:abc", blob.url)
        assertEquals(12345L, blob.sizeBytes)
        assertEquals("/v2/library/qwen3/manifests/0.6b", server.takeRequest().path)
        server.shutdown()
    }

    @Test fun resolve_notFound_throws() = runBlocking {
        val server = MockWebServer().apply { start() }
        server.enqueue(MockResponse().setResponseCode(404))
        val r = runCatching { OllamaRegistry(OkHttpClient(), server.url("").toString().trimEnd('/')).resolve("nope") }
        assertTrue(r.exceptionOrNull()!!.message!!.contains("not found"))
        server.shutdown()
    }
}
