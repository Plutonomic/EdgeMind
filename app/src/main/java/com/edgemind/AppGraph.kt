package com.edgemind

import android.content.Context
import com.edgemind.llm.Engines
import com.edgemind.llm.LlmRouter
import com.edgemind.llm.LocalLlamaProvider
import com.edgemind.settings.SettingsStore
import java.io.File

/** Process-wide wiring shared by the main screen and the text-selection popup. */
object AppGraph {
    @Volatile private var store: SettingsStore? = null

    fun store(context: Context): SettingsStore =
        store ?: synchronized(this) { store ?: SettingsStore(context.applicationContext).also { store = it } }

    /** Reads settings on every request, so changes apply without restarting. */
    fun router(context: Context): LlmRouter {
        val s = store(context)
        return LlmRouter(
            local = { s.activeModelPath?.takeIf { File(it).exists() }?.let { LocalLlamaProvider(Engines.llama, it) } },
            cloud = { s.load().toProvider() },
        )
    }
}
