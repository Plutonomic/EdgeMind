package com.edgemind.llama

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CodingErrorAction

/**
 * Thread-safe wrapper over one loaded GGUF model. Only one generation runs at a time.
 * Loading is lazy and the model is swapped when a different path is requested.
 */
class LlamaEngine(private val nCtx: Int = 2048, private val nThreads: Int = 0) {
    private val mutex = Mutex()
    private var handle = 0L
    private var loadedPath: String? = null

    val systemInfo: String get() = LlamaNative.systemInfo()

    suspend fun ensureLoaded(path: String) = mutex.withLock { loadLocked(path) }

    private suspend fun loadLocked(path: String) = withContext(Dispatchers.IO) {
        if (loadedPath == path && handle != 0L) return@withContext
        unloadLocked()
        handle = LlamaNative.load(path, nCtx, nThreads)
        loadedPath = path
    }

    suspend fun unload() = mutex.withLock { unloadLocked() }

    private fun unloadLocked() {
        if (handle != 0L) LlamaNative.free(handle)
        handle = 0L
        loadedPath = null
    }

    /** Streams decoded text. Cancelling the collector stops generation at the next token. */
    fun generate(
        modelPath: String,
        messages: List<Pair<String, String>>, // role to content
        maxTokens: Int,
        temperature: Float,
    ): Flow<String> = callbackFlow {
        mutex.withLock {
            loadLocked(modelPath)
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE)
            var pending = ByteArray(0)
            LlamaNative.generate(
                handle,
                messages.map { it.first }.toTypedArray(),
                messages.map { it.second }.toTypedArray(),
                maxTokens, temperature,
            ) { bytes ->
                // A token can end mid-character; carry incomplete bytes over to the next one.
                val buf = ByteBuffer.wrap(pending + bytes)
                val out = CharBuffer.allocate(buf.remaining() + 1)
                decoder.decode(buf, out, false)
                pending = ByteArray(buf.remaining()).also { buf.get(it) }
                out.flip()
                if (out.isNotEmpty()) trySendBlocking(out.toString())
                isActive
            }
        }
        close()
        awaitClose()
    }.buffer(64).flowOn(Dispatchers.IO)
}
