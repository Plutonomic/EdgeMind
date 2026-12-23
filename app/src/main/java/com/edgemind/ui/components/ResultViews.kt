package com.edgemind.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.edgemind.tasks.CheckIssue
import com.edgemind.tasks.IssueKind
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EMShapes

/** Tinted icon tile used in lists and result rows. */
@Composable
fun IconTile(icon: ImageVector, tint: Color, size: Int = 28) {
    Box(Modifier.size(size.dp).clip(EMShapes.control).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size((size * 0.57f).dp), tint = tint)
    }
}

@Composable
fun issueStyle(kind: IssueKind): Pair<ImageVector, Color> {
    val c = EM.colors
    return when (kind) {
        IssueKind.SECRET -> EMIcons.Lock to c.gold
        IssueKind.TONE -> EMIcons.Warning to c.warn
        IssueKind.SPELLING -> EMIcons.Write to c.info
        IssueKind.CLARITY -> EMIcons.Sparkle to c.label2
        IssueKind.OK -> EMIcons.Check to c.ok
    }
}

/** Check results as icon rows: lock = secret, triangle = tone, pencil = spelling, check = fine. */
@Composable
fun CheckList(issues: List<CheckIssue>, modifier: Modifier = Modifier) {
    val c = EM.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        issues.forEach { i ->
            val (icon, tint) = issueStyle(i.kind)
            Row(verticalAlignment = Alignment.Top) {
                IconTile(icon, tint)
                Spacer(Modifier.width(12.dp))
                Text(i.text, style = EM.type.callout, color = c.label, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun ErrorView(
    message: String,
    // The setup hint only helps when no engine could run, not when a model answered badly.
    hint: String? = if (message.contains("repeated its example")) null else "Pick a model in Models, or set a cloud endpoint in Settings.",
) {
    val c = EM.colors
    Row(verticalAlignment = Alignment.Top) {
        IconTile(EMIcons.Warning, c.warn)
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Couldn't get a result", style = EM.type.headline, color = c.label)
            Text(message, style = EM.type.footnote, color = c.label2, modifier = Modifier.padding(top = 2.dp))
            if (hint != null) Text(hint, style = EM.type.footnote, color = c.label2, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

/** "Label ........ value" row with an inline text field, like iOS Settings forms. */
@Composable
fun EMFieldRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    secure: Boolean = false,
    divider: Boolean = true,
    keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
) {
    val c = EM.colors
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = EM.type.body, color = c.label, modifier = Modifier.width(96.dp))
            androidx.compose.foundation.text.BasicTextField(
                value, onChange, Modifier.weight(1f).padding(vertical = 14.dp),
                textStyle = EM.type.body.copy(color = c.label2, textAlign = androidx.compose.ui.text.style.TextAlign.End),
                singleLine = true, keyboardOptions = keyboard,
                cursorBrush = androidx.compose.ui.graphics.SolidColor(c.accent),
                visualTransformation = if (secure) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterEnd) {
                        if (value.isEmpty()) Text(placeholder, style = EM.type.body, color = c.label3)
                        inner()
                    }
                },
            )
        }
        if (divider) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = c.separator)
    }
}

/** "2m ago", "3h ago", "Yesterday". */
fun relativeTime(t: Long, now: Long = System.currentTimeMillis()): String {
    val m = (now - t) / 60_000
    return when {
        m < 1 -> "Now"
        m < 60 -> "${m}m ago"
        m < 24 * 60 -> "${m / 60}h ago"
        m < 48 * 60 -> "Yesterday"
        else -> "${m / (24 * 60)}d ago"
    }
}

/** Calm, centered empty state: tinted icon tile, a short title and one line of help. */
@Composable
fun EmptyState(icon: ImageVector, tint: Color, title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    val c = EM.colors
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(icon, tint, size = 52)
        androidx.compose.foundation.layout.Spacer(Modifier.size(14.dp))
        androidx.compose.material3.Text(title, style = EM.type.headline, color = c.label, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        androidx.compose.foundation.layout.Spacer(Modifier.size(4.dp))
        androidx.compose.material3.Text(body, style = EM.type.subhead, color = c.label2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (action != null) { androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp)); action() }
    }
}
