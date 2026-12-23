package com.edgemind.llama

/** Raw JNI surface of libedgemind_llama.so. Use [LlamaEngine] instead. */
internal object LlamaNative {
    init {
        System.loadLibrary("edgemind_llama")
        backendInit()
    }

    fun interface ByteCallback { fun onBytes(bytes: ByteArray): Boolean }

    external fun backendInit()
    external fun load(path: String, nCtx: Int, nThreads: Int): Long
    external fun free(handle: Long)
    external fun generate(
        handle: Long, roles: Array<String>, contents: Array<String>,
        maxTokens: Int, temperature: Float, callback: ByteCallback,
    ): Int
    external fun systemInfo(): String
}
