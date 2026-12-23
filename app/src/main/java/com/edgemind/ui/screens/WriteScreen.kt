package com.edgemind.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.edgemind.AppGraph
import com.edgemind.llm.RoutePolicy
import com.edgemind.tasks.*
import com.edgemind.ui.components.*
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EMMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun WriteScreen() {
    val ctx = LocalContext.current
    val c = EM.colors
    val haptics = LocalHapticFeedback.current
    val store = remember { AppGraph.store(ctx) }
    val scope = rememberCoroutineScope()

    var input by rememberSaveableString("")
    var task by remember { mutableStateOf(Task.REPHRASE) }
    var tone by remember { mutableStateOf(Tone.NATURAL) }
    var custom by remember { mutableStateOf(store.customInstruction) }
    var output by remember { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var stats by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun run() {
        job?.cancel()
        if (task == Task.REPHRASE && tone == Tone.CUSTOM) store.customInstruction = custom.trim()
        output = ""; error = null; stats = ""; running = true; copied = false
        job = scope.launch {
            val t0 = System.nanoTime(); var chunks = 0
            try {
                AppGraph.router(ctx).chat(TaskEngine.messages(task, input, tone, custom = custom), store.routePolicy, TaskEngine.params(task, input))
                    .collect { output += it; chunks++ }
                if (TaskEngine.echoedExample(task, output.trim(), input)) { // tiny model copied its example: retry once without it
                    output = ""
                    AppGraph.router(ctx).chat(TaskEngine.messages(task, input, tone, withExample = false, custom = custom), store.routePolicy, TaskEngine.params(task, input))
                        .collect { output += it; chunks++ }
                }
                output = TaskEngine.clean(task, output, input)
                val secs = (System.nanoTime() - t0) / 1e9
                stats = "%.1fs · %.0f tok/s".format(secs, chunks / secs)
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { error = e.message ?: e.toString()
            } finally { running = false }
        }
    }

    LargeTitleScaffold("Write", subtitle = engineLabel(store.activeModelPath, store.routePolicy, store.load().model)) {
        EMTextField(input, { input = it }, "Type or paste a message…", minHeight = 140.dp, singleLine = false)

        EMSegmented(listOf("Rephrase", "Fix", "Check"), task.ordinal, { task = Task.entries[it] })

        AnimatedVisibility(task == Task.REPHRASE, enter = expandVertically(EMMotion.spring()) + fadeIn(), exit = shrinkVertically(EMMotion.spring()) + fadeOut()) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tone.entries.forEach { t -> EMChip(t.label, tone == t, { tone = t }) }
            }
        }

        AnimatedVisibility(task == Task.REPHRASE && tone == Tone.CUSTOM, enter = expandVertically(EMMotion.spring()) + fadeIn(), exit = shrinkVertically(EMMotion.spring()) + fadeOut()) {
            EMTextField(custom, { custom = it }, "Your instruction, e.g. make it more professional",
                keyboard = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                onDone = { if (input.isNotBlank() && custom.isNotBlank()) run() })
        }

        if (running) EMButton("Stop", { job?.cancel(); running = false }, kind = ButtonKind.Secondary, fill = true)
        else EMButton(
            when (task) { Task.REPHRASE -> "Rephrase"; Task.SPELL -> "Fix spelling"; Task.CHECK -> "Check message" },
            { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove); run() },
            enabled = input.isNotBlank() && !(task == Task.REPHRASE && tone == Tone.CUSTOM && custom.isBlank()), icon = EMIcons.Sparkle, fill = true,
        )

        AnimatedVisibility(running || output.isNotEmpty() || error != null, enter = fadeIn() + expandVertically(EMMotion.spring()), exit = fadeOut() + shrinkVertically()) {
            EMCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("RESULT", style = EM.type.sectionHeader, color = c.label2, modifier = Modifier.weight(1f))
                    if (stats.isNotEmpty()) Text(stats, style = EM.type.caption, color = c.label2)
                }
                Spacer(Modifier.height(12.dp))
                when {
                    error != null -> ErrorView(error!!)
                    output.isEmpty() && running -> ThinkingLines()
                    task == Task.CHECK && !running -> CheckList(CheckIssues.parse(output))
                    else -> SelectionContainer { Text(output, style = EM.type.body, color = c.label) }
                }
                if (!running && output.isNotBlank() && error == null && task != Task.CHECK) {
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        EMIconButton(if (copied) EMIcons.Check else EMIcons.Copy, "Copy", {
                            ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("EdgeMind", output))
                            copied = true
                        })
                        EMIconButton(EMIcons.Retry, "Retry", { run() })
                        Spacer(Modifier.weight(1f))
                        EMButton("Use", { input = output; output = "" }, kind = ButtonKind.Secondary)
                    }
                }
            }
        }
        AnimatedVisibility(input.isBlank() && output.isEmpty() && error == null && !running, enter = fadeIn(), exit = fadeOut()) {
            EmptyState(EMIcons.Sparkle, c.accent, "Write it better",
                "Paste a message to rephrase it, fix spelling or check it before sending.\nTip: select text in any app and pick Rephrase from the menu.")
        }
    }
}

/** e.g. "On device · qwen3-0.6b" or "Cloud · gpt-oss" — tells the user where text goes. */
private fun engineLabel(modelPath: String?, policy: RoutePolicy, cloudModel: String): String {
    val local = modelPath?.let { File(it) }?.takeIf { it.exists() }?.nameWithoutExtension
    return when {
        policy == RoutePolicy.CLOUD_ONLY || (policy == RoutePolicy.CLOUD_FIRST && cloudModel.isNotBlank()) -> "Cloud · $cloudModel"
        local != null -> "On device · ${local.removeSuffix("-q4km")}"
        cloudModel.isNotBlank() && policy != RoutePolicy.LOCAL_ONLY -> "Cloud · $cloudModel"
        else -> "No model yet — choose one in Models"
    }
}

@Composable
private fun rememberSaveableString(initial: String) = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initial) }
