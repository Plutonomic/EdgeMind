package com.edgemind.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EMMotion
import com.edgemind.ui.theme.EMShapes

/** Scales content down slightly while pressed — the tactile "give" of Apple controls. */
fun Modifier.pressScale(source: MutableInteractionSource, pressed: Float = 0.96f): Modifier = composed {
    val isPressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (isPressed) pressed else 1f, EMMotion.spring(), label = "press")
    graphicsLayer { scaleX = s; scaleY = s }
}

/** Click with press-scale and an optional light haptic tick. */
fun Modifier.tappable(enabled: Boolean = true, haptic: Boolean = true, role: Role = Role.Button, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val h = LocalHapticFeedback.current
    pressScale(source).clickable(source, indication = null, enabled = enabled, role = role) {
        if (haptic) h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
}

enum class ButtonKind { Primary, Secondary, Plain }

@Composable
fun EMButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    fill: Boolean = false,
) {
    val c = EM.colors
    val bg = when (kind) { ButtonKind.Primary -> c.accentFill; ButtonKind.Secondary -> c.accent.copy(alpha = if (c.isDark) 0.16f else 0.10f); ButtonKind.Plain -> Color.Transparent }
    val fg = when (kind) { ButtonKind.Primary -> c.onAccent; else -> c.accentInk }
    Row(
        modifier
            .then(if (fill) Modifier.fillMaxWidth() else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .then(if (kind == ButtonKind.Primary && enabled)
                Modifier.shadow(if (c.isDark) 12.dp else 6.dp, EMShapes.pill, ambientColor = c.accentGlow, spotColor = c.accent)
            else Modifier)
            .clip(EMShapes.pill)
            .background(bg)
            .tappable(enabled) { onClick() }
            .heightIn(min = 50.dp)
            .padding(horizontal = if (kind == ButtonKind.Plain) 8.dp else 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp), tint = fg); Spacer(Modifier.width(8.dp)) }
        Text(text, style = EM.type.headline, color = fg)
    }
}

/** Round icon-only button (Copy, Retry, Close). 44dp touch target. */
@Composable
fun EMIconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = EM.colors
    Box(
        modifier.size(44.dp).alpha(if (enabled) 1f else 0.35f).clip(CircleShape).background(c.field)
            .tappable(enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, Modifier.size(20.dp), tint = c.label) }
}

/** iOS-style segmented control with a sliding thumb. */
@Composable
fun EMSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = EM.colors
    // Grows with the user's font size so labels never clip; 40dp keeps a comfortable touch height.
    val h = (40f * androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceIn(1f, 1.6f)).dp
    BoxWithConstraints(
        modifier.fillMaxWidth().height(h).clip(EMShapes.control).background(c.fill).padding(2.dp),
    ) {
        val segW = maxWidth / options.size
        val x by animateDpAsState(segW * selected, EMMotion.spring(), label = "seg")
        Box(
            Modifier.offset(x = x).width(segW).fillMaxHeight()
                .shadow(3.dp, RoundedCorners8, clip = false)
                .clip(RoundedCorners8)
                .background(if (c.isDark) Color(0xFF3A3A3F) else Color.White),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().tappable(role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = EM.type.subhead.copy(fontWeight = if (i == selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Medium),
                        color = if (i == selected) c.label else c.label2, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp))
                }
            }
        }
    }
}
private val RoundedCorners8 = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)

@Composable
fun EMChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = EM.colors
    val bg by animateColorAsState(if (selected) c.ember else c.fill, EMMotion.gentle(), label = "chipbg")
    val fg by animateColorAsState(if (selected) c.accentInk else c.label2, EMMotion.gentle(), label = "chipfg")
    Box(
        modifier.clip(EMShapes.pill).background(bg)
            .then(if (selected) Modifier.border(1.dp, c.accent.copy(alpha = 0.5f), EMShapes.pill) else Modifier)
            .tappable { onClick() }.heightIn(min = 36.dp).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = EM.type.subhead.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = fg) }
}

/** iOS-proportioned switch (51x31) with a spring thumb. */
@Composable
fun EMToggle(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = EM.colors
    val off = if (c.isDark) Color(0xFF39393D) else Color(0xFFE3E3E8)
    val track by animateColorAsState(if (checked) c.accent else off, EMMotion.gentle(), label = "track")
    val x by animateDpAsState(if (checked) 22.dp else 2.dp, EMMotion.spring(), label = "thumb")
    Box(
        modifier.size(51.dp, 31.dp).clip(EMShapes.pill).background(track)
            .tappable(role = Role.Switch) { onChange(!checked) },
    ) {
        Box(Modifier.padding(vertical = 2.dp).offset(x = x).size(27.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape))
    }
}

/** Plain text field styled as an inset well; [minHeight] makes it a text area. */
@Composable
fun EMTextField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = 48.dp,
    singleLine: Boolean = true,
    secure: Boolean = false,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    onDone: (() -> Unit)? = null,
) {
    val c = EM.colors
    BasicTextField(
        value, onChange,
        modifier.fillMaxWidth().heightIn(min = minHeight).clip(EMShapes.row).background(c.field)
            .then(if (!c.isDark) Modifier.border(0.5.dp, c.separator, EMShapes.row) else Modifier)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        textStyle = EM.type.body.copy(color = c.label),
        cursorBrush = SolidColor(c.accent),
        singleLine = singleLine,
        keyboardOptions = keyboard,
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone?.invoke() }),
        visualTransformation = if (secure) androidx.compose.ui.text.input.PasswordVisualTransformation() else VisualTransformation.None,
        decorationBox = { inner ->
            Box { if (value.isEmpty()) Text(placeholder, style = EM.type.body, color = c.label3); inner() }
        },
    )
}

/** Small status pill, e.g. "On" / "Needs access". */
@Composable
fun StatusBadge(text: String, ok: Boolean, modifier: Modifier = Modifier) {
    val c = EM.colors
    val color = if (ok) c.ok else c.warn
    Row(
        modifier.clip(EMShapes.pill).background(color.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(text, style = EM.type.caption, color = color, textAlign = TextAlign.Center)
    }
}
