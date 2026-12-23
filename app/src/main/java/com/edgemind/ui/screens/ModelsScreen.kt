package com.edgemind.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edgemind.AppGraph
import com.edgemind.llm.Engines
import com.edgemind.models.ModelCatalog
import com.edgemind.models.ModelManager
import com.edgemind.ui.components.*
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EMShapes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen() {
    val ctx = LocalContext.current
    val c = EM.colors
    val store = remember { AppGraph.store(ctx) }
    val models = remember { ModelManager(ctx) }
    val scope = rememberCoroutineScope()
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    var tick by remember { mutableIntStateOf(0) }
    var active by remember { mutableStateOf(store.activeModelPath) }
    var custom by remember { mutableStateOf("") }
    var customMsg by remember { mutableStateOf("") }
    val ram = remember { models.deviceRamGb() }
    LaunchedEffect(Unit) { while (true) { delay(1000); tick++ } } // poll DownloadManager
    val installed = remember(tick) { models.installed() }
    val downloads = remember(tick) { models.activeDownloads() }

    var pendingDelete by remember { mutableStateOf<File?>(null) }
    fun delete(f: File) {
        if (active == f.absolutePath) { active = null; store.activeModelPath = null; scope.launch { Engines.llama.unload() } }
        haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        models.delete(f); tick++
    }
    fun select(f: File?) { active = f?.absolutePath; store.activeModelPath = active }
    fun pretty(f: File) = ModelCatalog.byFileName(f.name)?.name ?: f.nameWithoutExtension

    LargeTitleScaffold("Models", subtitle = "%.1f GB RAM on this phone".format(ram)) {
        // Active model hero
        val activeFile = active?.let { File(it) }?.takeIf { it.exists() }
        EMHeroCard(c.gold) {
            Text("ACTIVE MODEL", style = EM.type.sectionHeader, color = c.gold)
            Spacer(Modifier.height(6.dp))
            if (activeFile != null) {
                Text(pretty(activeFile), style = EM.type.title, color = c.label)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    StatusBadge("On device", ok = true)
                    Spacer(Modifier.width(8.dp))
                    Text("${activeFile.length() / 1_000_000} MB · works offline", style = EM.type.footnote, color = c.label2)
                }
            } else {
                Text("No model yet", style = EM.type.title, color = c.label)
                Text("Download one below to rewrite text privately, without internet.", style = EM.type.subhead, color = c.label2,
                    modifier = Modifier.padding(top = 4.dp))
            }
        }

        if (installed.isNotEmpty()) EMSection(header = "On this phone", footer = "Tap to use · tap the bin or swipe left to delete") {
            installed.forEachIndexed { i, f ->
                val expected = ModelCatalog.byFileName(f.name)?.sizeBytes ?: 0L
                val broken = expected > 0 && f.length() != expected
                val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = {
                    // Swipe asks for confirmation too; the row springs back until confirmed.
                    if (it == SwipeToDismissBoxValue.EndToStart) pendingDelete = f
                    false
                })
                SwipeToDismissBox(dismiss, enableDismissFromStartToEnd = false, backgroundContent = {
                    Box(Modifier.fillMaxSize().background(c.accentFill).padding(end = 20.dp), contentAlignment = Alignment.CenterEnd) {
                        Text("Delete", style = EM.type.headline, color = c.onAccent)
                    }
                }) {
                    Box(Modifier.background(c.surface)) {
                        EMRow(
                            pretty(f),
                            subtitle = if (broken) "Incomplete — delete and download again" else "${f.length() / 1_000_000} MB",
                            icon = EMIcons.Cube, iconTint = if (broken) c.warn else c.info,
                            divider = i < installed.lastIndex,
                            onClick = { if (!broken) select(f) },
                        ) {
                            if (active == f.absolutePath) Icon(EMIcons.Check, "Active", Modifier.size(22.dp), tint = c.accent)
                            Box(
                                Modifier.size(44.dp).clip(EMShapes.pill).tappable { pendingDelete = f },
                                contentAlignment = Alignment.Center,
                            ) { Icon(EMIcons.Trash, "Delete ${pretty(f)}", Modifier.size(21.dp), tint = c.accentInk) }
                        }
                    }
                }
            }
        }

        pendingDelete?.let { f ->
            val isActive = active == f.absolutePath
            AlertDialog(
                onDismissRequest = { pendingDelete = null },
                title = { Text("Delete ${pretty(f)}?", style = EM.type.headline) },
                text = { Text(
                    "Frees ${f.length() / 1_000_000} MB. You can download it again any time." +
                        if (isActive) "\n\nThis is your active model, so on-device rewriting stops until you pick another." else "",
                    style = EM.type.subhead,
                ) },
                confirmButton = { TextButton({ delete(f); pendingDelete = null }) { Text("Delete", color = c.accentInk) } },
                dismissButton = { TextButton({ pendingDelete = null }) { Text("Cancel") } },
            )
        }

        if (downloads.isNotEmpty()) EMSection(header = "Downloading") {
            downloads.forEachIndexed { i, d ->
                val name = ModelCatalog.byFileName(d.fileName)?.name ?: d.fileName
                EMRow(name, subtitle = when {
                    d.failed -> "Failed — try again"
                    d.total > 0 -> "%d of %d MB".format(d.downloaded / 1_000_000, d.total / 1_000_000)
                    else -> "Starting…"
                }, divider = i < downloads.lastIndex) {
                    if (!d.failed) EMProgressRing(if (d.total > 0) d.downloaded.toFloat() / d.total else null)
                }
            }
        }

        EMSection(header = "Get more models", footer = "Q4 quantised GGUF files from Hugging Face. Larger models write better but need more memory.") {
            ModelCatalog.entries.forEachIndexed { i, e ->
                val have = installed.any { it.name == e.fileName }
                val busy = downloads.any { it.fileName == e.fileName && !it.failed }
                val tight = ram < e.minRamGb
                EMRow(
                    e.name,
                    subtitle = "${sizeLabel(e.sizeMb)} · ${e.note}" + if (tight) "\nNeeds about ${e.minRamGb} GB RAM" else "",
                    divider = i < ModelCatalog.entries.lastIndex,
                ) {
                    when {
                        have -> Icon(EMIcons.Check, "Downloaded", Modifier.size(22.dp), tint = c.ok)
                        busy -> EMProgressRing(null, size = 24.dp)
                        else -> GetPill { models.download(e); tick++ }
                    }
                }
            }
        }

        EMSection(header = "Any model", footer = customMsg.ifEmpty { "An Ollama name such as qwen3:1.7b or gemma3:1b, or a direct link to a .gguf file." }) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                EMTextField(custom, { custom = it; customMsg = "" }, "qwen3:1.7b", Modifier.weight(1f))
                Spacer(Modifier.width(10.dp))
                GetPill(enabled = custom.isNotBlank()) {
                    customMsg = "Looking it up…"
                    scope.launch {
                        customMsg = try { models.downloadCustom(custom); tick++; custom = ""; "Download started." }
                        catch (e: Exception) { e.message ?: "Couldn't start the download." }
                    }
                }
            }
        }
    }
}

/** App Store-style small "Get" pill. */
@Composable
private fun GetPill(enabled: Boolean = true, onClick: () -> Unit) {
    val c = EM.colors
    Box(
        Modifier.clip(EMShapes.pill).background(c.accent.copy(alpha = if (c.isDark) 0.18f else 0.10f))
            .tappable(enabled) { onClick() }.padding(horizontal = 18.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) { Text("GET", style = EM.type.subhead.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = c.accentInk.copy(alpha = if (enabled) 1f else 0.4f)) }
}

private fun sizeLabel(mb: Int) = if (mb >= 1000) "%.1f GB".format(mb / 1000f) else "$mb MB"
