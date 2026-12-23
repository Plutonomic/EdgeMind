package com.edgemind.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

/** Corner radii (Compose's rounded corners are close enough to Apple's continuous curves at these sizes). */
object EMShapes {
    val row = RoundedCornerShape(12.dp)
    val control = RoundedCornerShape(10.dp)
    val card = RoundedCornerShape(20.dp)
    val sheet = RoundedCornerShape(28.dp)
    val pill = RoundedCornerShape(50)
}

/** Spring motion used everywhere: quick, slightly soft, no overshoot wobble. */
object EMMotion {
    fun <T> spring() = spring<T>(dampingRatio = 0.82f, stiffness = 420f)
    fun <T> gentle() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
}

object EM {
    val colors: EMColors @Composable @ReadOnlyComposable get() = LocalEMColors.current
    val type: EMType @Composable @ReadOnlyComposable get() = LocalEMType.current
}

@Composable
fun EdgeMindTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val t = EMType()
    // Material components that remain (dialogs, text fields) are mapped onto the same palette.
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.ember,
        background = c.bg, surface = c.surface, surfaceVariant = c.surface2,
        surfaceContainerHigh = c.surface, surfaceContainerHighest = c.surface2,
        onBackground = c.label, onSurface = c.label, onSurfaceVariant = c.label2,
        outline = c.separator, outlineVariant = c.separator, error = c.accent,
    )
    val typography = Typography(
        bodyLarge = t.body, bodyMedium = t.subhead, bodySmall = t.footnote,
        titleLarge = t.title, titleMedium = t.headline, titleSmall = t.subhead,
        labelLarge = t.headline.copy(fontSize = t.subhead.fontSize), labelMedium = t.footnote, labelSmall = t.caption,
        headlineMedium = t.largeTitle,
    )
    CompositionLocalProvider(LocalEMColors provides c, LocalEMType provides t) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
