package com.edgemind.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edgemind.ui.theme.EM
import com.edgemind.ui.theme.EMShapes

/** Grouped-list section: small caps header, rounded card of rows, optional footnote. */
@Composable
fun EMSection(
    header: String? = null,
    footer: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = EM.colors
    Column(modifier.fillMaxWidth()) {
        if (header != null) Text(header.uppercase(), style = EM.type.sectionHeader, color = c.label2,
            modifier = Modifier.padding(start = 16.dp, bottom = 7.dp))
        Column(
            Modifier.fillMaxWidth().clip(EMShapes.card).background(c.surface)
                .then(if (c.isDark) Modifier.border(0.5.dp, c.separator, EMShapes.card) else Modifier),
            content = content,
        )
        if (footer != null) Text(footer, style = EM.type.footnote, color = c.label2,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp))
    }
}

/** A list row: tinted icon tile, title/subtitle, trailing accessory, inset hairline. */
@Composable
fun EMRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = EM.colors.accent,
    divider: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    val c = EM.colors
    Column(modifier.then(if (onClick != null) Modifier.tappable(haptic = false) { onClick() } else Modifier)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(Modifier.size(30.dp).clip(EMShapes.control).background(iconTint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(18.dp), tint = iconTint)
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = EM.type.body, color = c.label, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if (subtitle != null) Text(subtitle, style = EM.type.footnote, color = c.label2, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            if (trailing != null) { Spacer(Modifier.width(10.dp)); trailing() }
            else if (onClick != null) Icon(EMIcons.ChevronRight, null, Modifier.size(18.dp), tint = c.label3)
        }
        if (divider) HorizontalDivider(Modifier.padding(start = if (icon != null) 58.dp else 16.dp), thickness = 0.5.dp, color = c.separator)
    }
}

@Composable
fun EMCard(modifier: Modifier = Modifier, padding: Dp = 18.dp, content: @Composable ColumnScope.() -> Unit) {
    val c = EM.colors
    Column(
        modifier.fillMaxWidth().clip(EMShapes.card).background(c.surface)
            .then(if (c.isDark) Modifier.border(0.5.dp, c.separator, EMShapes.card) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Feature card with a soft radial glow of [tint] in the top corner — the neon signature. */
@Composable
fun EMHeroCard(tint: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = EM.colors
    Column(
        modifier.fillMaxWidth().clip(EMShapes.card).background(c.surface)
            .drawBehind {
                drawRect(Brush.radialGradient(
                    listOf(tint.copy(alpha = if (c.isDark) 0.32f else 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.9f, 0f), radius = size.maxDimension * 0.85f,
                ))
            }
            .border(0.5.dp, tint.copy(alpha = if (c.isDark) 0.35f else 0.2f), EMShapes.card)
            .padding(20.dp),
        content = content,
    )
}

/** Circular determinate progress (App Store style). null = indeterminate spin. */
@Composable
fun EMProgressRing(progress: Float?, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val c = EM.colors
    val spin = if (progress == null) rememberInfiniteTransition(label = "ring")
        .animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "spin").value else 0f
    val p by animateFloatAsState(progress ?: 0.28f, label = "p")
    Canvas(modifier.size(size).graphicsLayer { rotationZ = spin }) {
        val w = 3.dp.toPx()
        drawCircle(c.separator, style = Stroke(w))
        drawArc(c.accent, -90f, 360f * p, false, style = Stroke(w, cap = StrokeCap.Round))
    }
}

/** Soft moving highlight used while the model is thinking. */
fun Modifier.shimmer(color: Color): Modifier = composedShimmer(color)

@Composable
private fun shimmerBrush(color: Color): Brush {
    val t by rememberInfiniteTransition(label = "sh").animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing)), label = "x")
    return Brush.linearGradient(
        listOf(color.copy(alpha = 0.08f), color.copy(alpha = 0.32f), color.copy(alpha = 0.08f)),
        start = Offset(t * 600f, 0f), end = Offset(t * 600f + 400f, 80f),
    )
}

private fun Modifier.composedShimmer(color: Color) = composed {
    val b = shimmerBrush(color)
    drawBehind { drawRect(b) }
}

/** Placeholder lines that shimmer while text streams in. */
@Composable
fun ThinkingLines(modifier: Modifier = Modifier, lines: Int = 3) {
    val c = EM.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(lines) { i ->
            Box(Modifier.fillMaxWidth(if (i == lines - 1) 0.55f else 1f).height(14.dp).clip(EMShapes.pill).shimmer(c.accent))
        }
    }
}

/**
 * Screen with an Apple-style large title that scrolls away while a compact title fades in on a
 * translucent bar. [bottomInset] leaves room for the floating tab bar.
 */
@Composable
fun LargeTitleScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    bottomInset: Dp = 110.dp,
    scroll: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = EM.colors
    val threshold = with(LocalDensity.current) { 44.dp.toPx() }
    val compact = (scroll.value / threshold).coerceIn(0f, 1f)
    Box(modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll).statusBarsPadding()
                .padding(horizontal = 16.dp).padding(top = 52.dp, bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Column(Modifier.graphicsLayer { alpha = 1f - compact }) {
                Text(title, style = EM.type.largeTitle, color = c.label)
                if (subtitle != null) Text(subtitle, style = EM.type.subhead, color = c.label2, modifier = Modifier.padding(top = 2.dp))
            }
            content()
        }
        // Compact bar
        Box(
            Modifier.fillMaxWidth().background(c.bg.copy(alpha = 0.985f * compact)).statusBarsPadding().height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(title, style = EM.type.headline, color = c.label, modifier = Modifier.graphicsLayer { alpha = compact })
            HorizontalDivider(Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = compact }, thickness = 0.5.dp, color = c.separator)
        }
    }
}

/** Small dot used for connection/state indicators. */
@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) = Box(modifier.size(8.dp).background(color, CircleShape))
