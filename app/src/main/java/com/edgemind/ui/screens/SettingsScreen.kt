package com.edgemind.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edgemind.AppGraph
import com.edgemind.BuildConfig
import com.edgemind.llm.ChatMessage
import com.edgemind.llm.GenParams
import com.edgemind.llm.Role
import com.edgemind.llm.RoutePolicy
import com.edgemind.settings.CloudKind
import com.edgemind.ui.components.*
import com.edgemind.ui.theme.EM
import kotlinx.coroutines.launch

private data class Preset(val name: String, val url: String, val model: String)

private val presets = listOf(
    Preset("Ollama (Wi-Fi)", "http://192.168.1.10:11434/v1", "qwen3:1.7b"),
    Preset("NVIDIA NIM", "https://integrate.api.nvidia.com/v1", "meta/llama-3.1-8b-instruct"),
    Preset("Gemini", "https://generativelanguage.googleapis.com/v1beta/openai", "gemini-2.5-flash"),
    Preset("OpenRouter", "https://openrouter.ai/api/v1", ""),
)

@Composable
fun SettingsScreen(onOpenGallery: () -> Unit) {
    val ctx = LocalContext.current
    val c = EM.colors
    val store = remember { AppGraph.store(ctx) }
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(store.load()) }
    var policy by remember { mutableStateOf(store.routePolicy) }
    var test by remember { mutableStateOf<Pair<Boolean?, String>>(null to "") }

    // iOS-style: every change saves immediately.
    fun update(new: com.edgemind.settings.CloudConfig) { cfg = new; store.save(new); test = null to "" }

    LargeTitleScaffold("Settings") {
        // iOS-style single-choice list: readable at any font size, each option explains itself.
        EMSection(header = "Where text is processed") {
            listOf(
                RoutePolicy.LOCAL_ONLY to ("On device only" to "Nothing leaves this phone"),
                RoutePolicy.LOCAL_FIRST to ("Device first" to "Cloud only if no model is ready"),
                RoutePolicy.CLOUD_FIRST to ("Cloud first" to "On-device model when offline"),
                RoutePolicy.CLOUD_ONLY to ("Cloud only" to "Always your cloud endpoint"),
            ).forEachIndexed { i, (p, t) ->
                EMRow(t.first, subtitle = t.second, divider = i < 3, onClick = { policy = p; store.routePolicy = p }) {
                    if (policy == p) androidx.compose.material3.Icon(EMIcons.Check, "Selected", Modifier.size(22.dp), tint = c.accent)
                }
            }
        }

        EMSection(header = "Cloud provider") {
            Box(Modifier.padding(12.dp)) {
                EMSegmented(listOf("OpenAI API", "Claude"), cfg.kind.ordinal, { update(cfg.copy(kind = CloudKind.entries[it])) })
            }
            androidx.compose.material3.HorizontalDivider(thickness = 0.5.dp, color = c.separator)
            if (cfg.kind == CloudKind.OPENAI_COMPAT) {
                EMFieldRow("Endpoint", cfg.baseUrl, { update(cfg.copy(baseUrl = it)) }, "https://…/v1",
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri))
            }
            EMFieldRow("API key", cfg.apiKey, { update(cfg.copy(apiKey = it)) },
                if (cfg.kind == CloudKind.ANTHROPIC) "Required" else "Optional", secure = true)
            EMFieldRow("Model", cfg.model, { update(cfg.copy(model = it)) },
                if (cfg.kind == CloudKind.ANTHROPIC) "claude-haiku-5-5" else "model name", divider = true)
            EMRow("Test connection", divider = false, onClick = {
                test = null to "Testing…"
                scope.launch {
                    test = try {
                        val p = cfg.toProvider() ?: error("Fill in the endpoint and model first")
                        var reply = ""
                        p.chat(listOf(ChatMessage(Role.USER, "Reply with just: OK")), GenParams(maxTokens = 10)).collect { reply += it }
                        true to "Connected"
                    } catch (e: Exception) { false to (e.message ?: "Failed").take(80) }
                }
            }) {
                val (ok, msg) = test
                if (msg.isNotEmpty()) {
                    StatusDot(when (ok) { true -> c.ok; false -> c.accent; null -> c.label3 })
                    Spacer(Modifier.width(8.dp))
                    Text(msg, style = EM.type.footnote, color = c.label2, maxLines = 2, modifier = Modifier.widthIn(max = 180.dp))
                }
            }
        }

        if (cfg.kind == CloudKind.OPENAI_COMPAT) Column {
            Text("QUICK SETUP", style = EM.type.sectionHeader, color = c.label2, modifier = Modifier.padding(start = 16.dp, bottom = 7.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { p ->
                    EMChip(p.name, cfg.baseUrl == p.url, { update(cfg.copy(baseUrl = p.url, model = p.model.ifBlank { cfg.model })) })
                }
            }
            Text("For Ollama on your computer, run it with OLLAMA_HOST=0.0.0.0 and use its Wi-Fi address.",
                style = EM.type.footnote, color = c.label2, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp))
        }

        var crash by remember { mutableStateOf(com.edgemind.CrashLog.read(ctx)) }
        crash?.let { log ->
            EMSection(header = "Last crash", footer = "Saved only on this phone. Copy it to report the problem.") {
                Text(log.lineSequence().take(6).joinToString("\n"), style = EM.type.footnote, color = c.label2,
                    modifier = Modifier.padding(16.dp))
                Row(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EMButton("Copy report", {
                        ctx.getSystemService(android.content.ClipboardManager::class.java)
                            .setPrimaryClip(android.content.ClipData.newPlainText("EdgeMind crash", log))
                    }, kind = ButtonKind.Secondary)
                    EMButton("Dismiss", { com.edgemind.CrashLog.clear(ctx); crash = null }, kind = ButtonKind.Plain)
                }
            }
        }

        EMSection(header = "About") {
            EMRow("Version", divider = BuildConfig.DEBUG, trailing = {
                Text(BuildConfig.VERSION_NAME, style = EM.type.body, color = c.label2)
            })
            if (BuildConfig.DEBUG) EMRow("Design gallery", icon = EMIcons.Sparkle, divider = false, onClick = onOpenGallery)
        }
    }
}
