package com.edgemind.settings

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.edgemind.llm.AnthropicProvider
import com.edgemind.llm.LlmProvider
import com.edgemind.llm.OpenAICompatProvider
import com.edgemind.llm.RoutePolicy

enum class CloudKind { OPENAI_COMPAT, ANTHROPIC }

data class CloudConfig(
    val kind: CloudKind = CloudKind.OPENAI_COMPAT,
    val baseUrl: String = "", // no cloud until the user sets one up
    val apiKey: String = "",
    val model: String = "",
) {
    fun toProvider(): LlmProvider? = when (kind) {
        CloudKind.OPENAI_COMPAT ->
            if (baseUrl.isBlank() || model.isBlank()) null
            else OpenAICompatProvider(baseUrl, apiKey, model)
        CloudKind.ANTHROPIC ->
            if (apiKey.isBlank()) null
            else AnthropicProvider(apiKey, model.ifBlank { "claude-haiku-5-5" })
    }
}

/** Cloud endpoint settings; API keys are stored encrypted with an Android Keystore key. */
class SettingsStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "edgemind_secure",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun load(): CloudConfig {
        val d = CloudConfig()
        return CloudConfig(
            kind = runCatching { CloudKind.valueOf(prefs.getString("kind", d.kind.name)!!) }.getOrDefault(d.kind),
            baseUrl = prefs.getString("baseUrl", d.baseUrl)!!,
            apiKey = prefs.getString("apiKey", d.apiKey)!!,
            model = prefs.getString("model", d.model)!!,
        )
    }

    fun save(c: CloudConfig) = prefs.edit()
        .putString("kind", c.kind.name)
        .putString("baseUrl", c.baseUrl.trim())
        .putString("apiKey", c.apiKey.trim())
        .putString("model", c.model.trim())
        .apply()

    var activeModelPath: String?
        get() = prefs.getString("activeModel", null)
        set(v) = prefs.edit().putString("activeModel", v).apply()

    var routePolicy: RoutePolicy
        get() = runCatching { RoutePolicy.valueOf(prefs.getString("policy", null)!!) }.getOrDefault(RoutePolicy.LOCAL_FIRST)
        set(v) = prefs.edit().putString("policy", v.name).apply()

    // --- Assistant (Phase 4) ---
    var alertsEnabled: Boolean
        get() = prefs.getBoolean("alerts", true)
        set(v) = prefs.edit().putBoolean("alerts", v).apply()

    /** Extra words that make a notification important, e.g. a boss's name or a project. */
    var alertKeywords: List<String>
        get() = prefs.getString("keywords", "").orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
        set(v) = prefs.edit().putString("keywords", v.joinToString(",")).apply()

    /** Hour of day for the summary, or -1 when off. */
    var digestHour: Int
        get() = prefs.getInt("digestHour", 20)
        set(v) = prefs.edit().putInt("digestHour", v).apply()

    var digestAllowCloud: Boolean
        get() = prefs.getBoolean("digestCloud", false)
        set(v) = prefs.edit().putBoolean("digestCloud", v).apply()

    var lastDigest: String?
        get() = prefs.getString("lastDigest", null)
        set(v) = prefs.edit().putString("lastDigest", v).apply()

    var lastDigestTime: Long
        get() = prefs.getLong("lastDigestTime", 0)
        set(v) = prefs.edit().putLong("lastDigestTime", v).apply()

    // --- Floating button (Phase 5, `full` flavor) ---
    /** Last custom rephrase instruction, so it's ready next time. */
    var customInstruction: String
        get() = prefs.getString("customInstruction", "")!!
        set(v) = prefs.edit().putString("customInstruction", v).apply()

    var bubbleEnabled: Boolean
        get() = prefs.getBoolean("bubble", true)
        set(v) = prefs.edit().putBoolean("bubble", v).apply()
}
