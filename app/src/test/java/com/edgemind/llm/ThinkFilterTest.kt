package com.edgemind.llm

import org.junit.Assert.assertEquals
import org.junit.Test

class ThinkFilterTest {
    private fun run(vararg chunks: String) = ThinkFilter().let { f -> chunks.joinToString("") { f.push(it) } }

    @Test fun stripsThinkBlock_acrossChunks() = assertEquals("Hello", run("<th", "ink>\nplan", "</thi", "nk>\n\nHel", "lo"))
    @Test fun passesNormalText() = assertEquals("Hi there", run("Hi", " there"))
    @Test fun passesTextStartingWithAngle() = assertEquals("<b>x", run("<b", ">x"))
}

class ModelFileCheckTest {
    @org.junit.Test fun rejectsNonGguf_acceptsGguf() {
        val bad = java.io.File.createTempFile("model", ".gguf").apply { writeText("nope") }
        val good = java.io.File.createTempFile("model", ".gguf").apply { writeBytes("GGUF".toByteArray() + ByteArray(8)) }
        val missing = java.io.File(bad.parentFile, "does-not-exist.gguf")
        org.junit.Assert.assertTrue(runCatching { checkModelFile(bad) }.exceptionOrNull()!!.message!!.contains("not a valid GGUF"))
        org.junit.Assert.assertTrue(runCatching { checkModelFile(missing) }.exceptionOrNull()!!.message!!.contains("missing"))
        checkModelFile(good)
        bad.delete(); good.delete()
    }
}
