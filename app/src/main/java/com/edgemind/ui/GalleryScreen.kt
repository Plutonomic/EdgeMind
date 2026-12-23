package com.edgemind.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edgemind.ui.components.*
import com.edgemind.ui.theme.EM

/** Debug-only catalogue of the design system, used to review components in light and dark. */
@Composable
fun GalleryScreen() {
    val c = EM.colors
    var seg by remember { mutableIntStateOf(0) }
    var chip by remember { mutableIntStateOf(1) }
    var on by remember { mutableStateOf(true) }
    var off by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }

    LargeTitleScaffold("Design", subtitle = "EdgeMind components") {
        EMHeroCard(c.accent) {
            Text("Hero card", style = EM.type.title, color = c.label)
            Text("Neon glow in dark mode, soft wash in light.", style = EM.type.subhead, color = c.label2)
            Spacer(Modifier.height(14.dp))
            EMButton("Primary action", {}, icon = EMIcons.Sparkle, fill = true)
        }
        EMHeroCard(c.gold) {
            Text("Gold highlight", style = EM.type.headline, color = c.gold)
            Text("Used for the daily summary and the active model.", style = EM.type.subhead, color = c.label2)
        }
        EMSegmented(listOf("Rephrase", "Fix", "Check"), seg, { seg = it })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Natural", "Friendly", "Formal", "Concise").forEachIndexed { i, s -> EMChip(s, chip == i, { chip = i }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EMButton("Secondary", {}, kind = ButtonKind.Secondary)
            EMButton("Plain", {}, kind = ButtonKind.Plain)
            EMIconButton(EMIcons.Copy, "Copy", {})
            EMIconButton(EMIcons.Retry, "Retry", {})
        }
        EMSection(header = "Settings", footer = "Footnotes explain a setting in one calm sentence.") {
            EMRow("Read notifications", icon = EMIcons.Bell, trailing = { StatusBadge("On", ok = true) })
            EMRow("Floating button", subtitle = "Needs accessibility access", icon = EMIcons.Sparkle, trailing = { StatusBadge("Off", ok = false) })
            EMRow("Alerts", icon = EMIcons.Warning, iconTint = c.warn, trailing = { EMToggle(on, { on = it }) })
            EMRow("Cloud summary", icon = EMIcons.Lock, iconTint = c.gold, trailing = { EMToggle(off, { off = it }) })
            EMRow("Models", subtitle = "Qwen3 1.7B · 1.1 GB", icon = EMIcons.Cube, iconTint = c.info, divider = false, onClick = {})
        }
        EMSection(header = "Downloads") {
            EMRow("Gemma 3 1B", subtitle = "806 MB", trailing = { EMProgressRing(0.62f) })
            EMRow("Llama 3.2 1B", subtitle = "Waiting", divider = false, trailing = { EMProgressRing(null) })
        }
        EMTextField(text, { text = it }, "Type or paste a message…", minHeight = 110.dp, singleLine = false)
        EMCard { ThinkingLines() }
    }
}
