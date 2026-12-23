package com.edgemind.entry

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.edgemind.AppGraph
import com.edgemind.tasks.*
import com.edgemind.ui.components.*
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EMMotion
import com.edgemind.ui.theme.EMShapes
import com.edgemind.ui.theme.EdgeMindTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Opened from the text-selection menu of any app (ACTION_PROCESS_TEXT) or from the floating button.
 * Each menu entry is an <activity-alias> whose name picks the starting task.
 */
class ProcessTextActivity : ComponentActivity() {
    private var job: Job? = null
    private var fromBubble = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val input = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
        fromBubble = intent.getBooleanExtra(ReplaceBridge.EXTRA_FROM_BUBBLE, false)
        val readOnly = intent.getBooleanExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, false)
        if (input.isBlank()) { finish(); return }
        val startTask = taskFor(intent.component?.className.orEmpty())
        setContent { EdgeMindTheme { Popup(input, readOnly, startTask) } }
    }

    @Composable
    private fun Popup(input: String, readOnly: Boolean, startTask: Task) {
        val c = EM.colors
        val haptics = LocalHapticFeedback.current
        var task by remember { mutableStateOf(startTask) }
        var tone by remember { mutableStateOf(Tone.NATURAL) }
        var output by remember { mutableStateOf("") }
        var running by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        var copied by remember { mutableStateOf(false) }
        val router = remember { AppGraph.router(this) }
        val policy = remember { AppGraph.store(this).routePolicy }
        val store = remember { AppGraph.store(this) }
        var custom by remember { mutableStateOf(store.customInstruction) }

        // Entrance / exit and swipe-to-dismiss.
        val shown = remember { MutableTransitionState(false).apply { targetState = true } }
        val drag = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val dismissPx = with(LocalDensity.current) { 110.dp.toPx() }
        fun dismiss(after: () -> Unit = { finish() }) {
            shown.targetState = false
            scope.launch { delay(220); after() }
        }
        BackHandler { dismiss() }

        fun run() {
            job?.cancel()
            output = ""; error = null; running = true; copied = false
            job = lifecycleScope.launch {
                try {
                    router.chat(TaskEngine.messages(task, input, tone, custom = custom), policy, TaskEngine.params(task, input))
                        .collect { output += it }
                    if (TaskEngine.echoedExample(task, output.trim(), input)) { // tiny model copied its example: retry once without it
                        output = ""
                        router.chat(TaskEngine.messages(task, input, tone, withExample = false, custom = custom), policy, TaskEngine.params(task, input))
                            .collect { output += it }
                    }
                    output = TaskEngine.clean(task, output, input)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = e.message ?: e.toString()
                } finally {
                    running = false
                }
            }
        }
        fun applyCustom() { if (custom.isNotBlank()) { store.customInstruction = custom.trim(); run() } }
        // Custom waits for an instruction; everything else runs as soon as it's picked.
        LaunchedEffect(task, tone) {
            if (task == Task.REPHRASE && tone == Tone.CUSTOM && custom.isBlank()) { job?.cancel(); output = ""; error = null; running = false }
            else run()
        }

        val scrimAlpha by animateFloatAsState(if (shown.targetState) 1f else 0f, label = "scrim")
        Box(
            Modifier.fillMaxSize().background(c.scrim.copy(alpha = c.scrim.alpha * scrimAlpha))
                .clickable(remember { MutableInteractionSource() }, null) { dismiss() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                shown,
                enter = slideInVertically(EMMotion.spring()) { it / 2 } + fadeIn(EMMotion.gentle()) + scaleIn(EMMotion.spring(), 0.96f),
                exit = slideOutVertically(EMMotion.gentle()) { it / 2 } + fadeOut(),
            ) {
                Column(
                    Modifier
                        .navigationBarsPadding().imePadding()
                        .padding(12.dp)
                        .graphicsLayer { translationY = drag.value.coerceAtLeast(0f) }
                        .shadow(if (c.isDark) 0.dp else 24.dp, EMShapes.sheet, ambientColor = Color.Black.copy(alpha = 0.2f))
                        .clip(EMShapes.sheet)
                        .background(c.surface.copy(alpha = if (c.isDark) 0.94f else 0.97f))
                        .border(0.5.dp, if (c.isDark) Color.White.copy(alpha = 0.12f) else c.separator, EMShapes.sheet)
                        .clickable(remember { MutableInteractionSource() }, null) {} // swallow taps
                        .draggable(
                            rememberDraggableState { d -> scope.launch { drag.snapTo(drag.value + d) } },
                            Orientation.Vertical,
                            onDragStopped = { v ->
                                if (drag.value > dismissPx || v > 2400f) dismiss()
                                else drag.animateTo(0f, EMMotion.spring())
                            },
                        )
                        // animateContentSize clips to its bounds: keep it outside the padding so the
                        // Replace button's glow can spill into the card's padding.
                        .animateContentSize(EMMotion.spring())
                        .padding(horizontal = 20.dp)
                        .padding(top = 8.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Grab handle
                    Box(Modifier.align(Alignment.CenterHorizontally).size(36.dp, 5.dp).clip(EMShapes.pill).background(c.label3))

                    // Header: mark + original text preview
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(EMIcons.Sparkle, c.accent)
                        Spacer(Modifier.width(10.dp))
                        Text(input.replace('\n', ' '), style = EM.type.subhead, color = c.label2,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }

                    EMSegmented(listOf("Rephrase", "Fix", "Check"), task.ordinal, { task = Task.entries[it] })

                    AnimatedVisibility(task == Task.REPHRASE, enter = expandVertically(EMMotion.spring()) + fadeIn(), exit = shrinkVertically(EMMotion.spring()) + fadeOut()) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tone.entries.forEach { t -> EMChip(t.label, tone == t, { tone = t }) }
                        }
                    }

                    // Custom: the user's own instruction, sent along with the message.
                    AnimatedVisibility(task == Task.REPHRASE && tone == Tone.CUSTOM, enter = expandVertically(EMMotion.spring()) + fadeIn(), exit = shrinkVertically(EMMotion.spring()) + fadeOut()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EMTextField(custom, { custom = it }, "e.g. make it more professional", Modifier.weight(1f),
                                keyboard = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                onDone = { applyCustom() })
                            Spacer(Modifier.width(10.dp))
                            EMIconButton(EMIcons.Sparkle, "Apply instruction", { applyCustom() }, enabled = custom.isNotBlank())
                        }
                    }

                    // Result
                    Box(Modifier.fillMaxWidth().heightIn(min = 72.dp, max = 340.dp).verticalScroll(rememberScrollState())) {
                        when {
                            error != null -> ErrorView(error!!)
                            output.isEmpty() && running -> ThinkingLines(Modifier.padding(top = 6.dp))
                            task == Task.CHECK && !running -> CheckList(CheckIssues.parse(output))
                            else -> SelectionContainer {
                                Text(output, style = EM.type.body.copy(fontSize = EM.type.body.fontSize * 1.06f), color = c.label)
                            }
                        }
                    }

                    // Footer
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EMIconButton(if (copied) EMIcons.Check else EMIcons.Copy, "Copy", {
                            copy(output); copied = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }, enabled = !running && output.isNotBlank())
                        EMIconButton(EMIcons.Retry, "Retry", { run() }, enabled = !running)
                        Spacer(Modifier.weight(1f))
                        if (!readOnly && task != Task.CHECK) {
                            EMButton("Replace", {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val text = output
                                dismiss { replace(text) }
                            }, enabled = !running && output.isNotBlank(), icon = EMIcons.Check)
                        } else {
                            EMButton("Done", { dismiss() }, kind = ButtonKind.Secondary)
                        }
                    }
                }
            }
        }
    }

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("EdgeMind", text))
    }

    /** Hands the new text back: via PROCESS_TEXT result, or via the floating button's bridge. */
    private fun replace(text: String) {
        if (fromBubble) {
            finish() // close first so the target app's window is back on top before we write into it
            val writer = ReplaceBridge.writer
            val app = applicationContext
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                if (writer?.invoke(text) != true) { // field gone or read-only: fall back to clipboard
                    app.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("EdgeMind", text))
                    Toast.makeText(app, "Couldn't edit that field — copied instead", Toast.LENGTH_SHORT).show()
                }
            }, 250)
            return
        }
        setResult(RESULT_OK, Intent().putExtra(Intent.EXTRA_PROCESS_TEXT, text))
        finish()
    }

    override fun onDestroy() {
        job?.cancel()
        super.onDestroy()
    }

    companion object {
        fun taskFor(className: String): Task = when {
            className.endsWith("Spell") -> Task.SPELL
            className.endsWith("Check") -> Task.CHECK
            else -> Task.REPHRASE
        }
    }
}
