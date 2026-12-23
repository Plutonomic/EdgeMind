package com.edgemind.llm

import com.edgemind.llama.LlamaEngine

/** Process-wide singletons so every entry point shares one loaded model. */
object Engines {
    val llama: LlamaEngine by lazy { LlamaEngine(nCtx = 2048) }
}
