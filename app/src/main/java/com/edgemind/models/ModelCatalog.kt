package com.edgemind.models

/** A downloadable GGUF model. [source] is an https URL or an Ollama name like "ollama:qwen3:0.6b". */
data class ModelEntry(
    val id: String,
    val name: String,
    val source: String,
    val sizeMb: Int,
    val minRamGb: Int,
    val note: String,
    /** Exact size from the server, used to detect incomplete files. */
    val sizeBytes: Long = 0,
) {
    val fileName: String get() = "$id.gguf"
}

object ModelCatalog {
    private const val HF = "https://huggingface.co"
    fun byFileName(name: String) = entries.firstOrNull { it.fileName == name }

    val entries = listOf(
        ModelEntry("qwen3-0.6b-q4km", "Qwen3 0.6B", "$HF/unsloth/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q4_K_M.gguf",
            397, 4, "Fastest. Spelling and short rephrasing.", sizeBytes = 396705472L),
        ModelEntry("gemma3-1b-q4km", "Gemma 3 1B", "$HF/unsloth/gemma-3-1b-it-GGUF/resolve/main/gemma-3-1b-it-Q4_K_M.gguf",
            806, 4, "Good multilingual rephrasing.", sizeBytes = 806058272L),
        ModelEntry("llama3.2-1b-q4km", "Llama 3.2 1B", "$HF/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            808, 4, "Solid general-purpose small model.", sizeBytes = 807694464L),
        ModelEntry("qwen3-1.7b-q4km", "Qwen3 1.7B", "$HF/unsloth/Qwen3-1.7B-GGUF/resolve/main/Qwen3-1.7B-Q4_K_M.gguf",
            1107, 6, "Recommended balance for message checking.", sizeBytes = 1107409472L),
        ModelEntry("qwen3-4b-2507-q4km", "Qwen3 4B Instruct", "$HF/unsloth/Qwen3-4B-Instruct-2507-GGUF/resolve/main/Qwen3-4B-Instruct-2507-Q4_K_M.gguf",
            2497, 8, "Best quality; flagship phones only.", sizeBytes = 2497281120L),
    )
}
