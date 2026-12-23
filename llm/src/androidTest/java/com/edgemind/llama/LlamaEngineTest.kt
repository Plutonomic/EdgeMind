package com.edgemind.llama

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.net.URL

/** End-to-end: download a tiny GGUF, load it with llama.cpp, and generate. Needs network once. */
@RunWith(AndroidJUnit4::class)
class LlamaEngineTest {
    private val url = "https://huggingface.co/unsloth/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf"

    private fun model(): File {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val f = File(ctx.getExternalFilesDir(null), "test-qwen3-0.6b.gguf")
        if (f.length() < 300_000_000) {
            val tmp = File(f.path + ".part")
            URL(url).openStream().use { i -> tmp.outputStream().use { i.copyTo(it, 1 shl 20) } }
            tmp.renameTo(f)
        }
        return f
    }

    @Test fun generatesText() = runBlocking {
        val path = model().absolutePath
        val engine = LlamaEngine(nCtx = 1024)
        Log.i("LlamaEngineTest", engine.systemInfo)
        val t0 = System.nanoTime()
        val chunks = engine.generate(
            path,
            listOf("system" to "Fix spelling. Output only the corrected text.",
                   "user" to "teh cat sat on teh mat"),
            maxTokens = 48, temperature = 0f,
        ).toList()
        val secs = (System.nanoTime() - t0) / 1e9
        val text = chunks.joinToString("")
        Log.i("LlamaEngineTest", "OUTPUT[%d chunks, %.1fs]: %s".format(chunks.size, secs, text))
        assertTrue("empty output", text.isNotBlank())
        assertTrue("expected 'the' in: $text", text.contains("the", ignoreCase = true))
        engine.unload()
    }
}
