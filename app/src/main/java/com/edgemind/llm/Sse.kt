package com.edgemind.llm

import okhttp3.Response
import java.io.IOException

/** Reads a Server-Sent Events body, invoking [onData] with each `data:` payload. */
internal inline fun Response.forEachSseData(onData: (String) -> Unit) {
    val source = body?.source() ?: throw IOException("Empty response body")
    while (true) {
        val line = source.readUtf8Line() ?: break
        if (line.startsWith("data:")) onData(line.removePrefix("data:").trim())
    }
}

internal fun Response.errorText(): String =
    "HTTP $code: ${body?.string()?.take(500).orEmpty()}"
