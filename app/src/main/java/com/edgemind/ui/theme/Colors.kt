package com.edgemind.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * EdgeMind palette: Apple-style neutral system grays with a late-night neon accent
 * (crimson glow on deep black, warm gold highlights).
 */
@Immutable
data class EMColors(
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    /** Solid fill behind onAccent text (primary buttons): deep enough for 4.5:1 with white. */
    val accentFill: Color,
    /** Accent used as text/icons on tinted accent backgrounds (pills, chips, tabs): 4.5:1+. */
    val accentInk: Color,
    val accentGlow: Color,
    val ember: Color,
    val gold: Color,
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    /** Translucent gray for controls on any background (segmented track, chips). */
    val fill: Color,
    /** Background of inputs and icon buttons: white cards in light, raised gray in dark. */
    val field: Color,
    val label: Color,
    val label2: Color,
    val label3: Color,
    val separator: Color,
    val warn: Color,
    val info: Color,
    val ok: Color,
    val scrim: Color,
)

val DarkColors = EMColors(
    isDark = true,
    accent = Color(0xFFFF2E4D),
    onAccent = Color.White,
    accentFill = Color(0xFFE01E3C),
    accentInk = Color(0xFFFF5A72),
    accentGlow = Color(0x59FF2E4D),
    ember = Color(0xFF3A0A12),
    gold = Color(0xFFF2B544),
    bg = Color(0xFF0A0A0C),
    surface = Color(0xFF161618),
    surface2 = Color(0xFF222226),
    fill = Color(0x3D767680),
    field = Color(0xFF222226),
    label = Color.White,
    label2 = Color(0x9EFFFFFF),
    label3 = Color(0x80FFFFFF),
    separator = Color(0x1AFFFFFF),
    warn = Color(0xFFFF9F0A),
    info = Color(0xFF64D2FF),
    ok = Color(0xFF30D158),
    scrim = Color(0x99000000),
)

val LightColors = EMColors(
    isDark = false,
    accent = Color(0xFFD0142C),
    onAccent = Color.White,
    accentFill = Color(0xFFD0142C),
    accentInk = Color(0xFFC0122A),
    accentGlow = Color(0x2ED0142C),
    ember = Color(0xFFFBE3E6),
    gold = Color(0xFF8F5B10),
    bg = Color(0xFFF2F2F7),
    surface = Color.White,
    surface2 = Color(0xFFF2F2F5),
    fill = Color(0x1F767680),
    field = Color.White,
    label = Color(0xFF0A0A0C),
    label2 = Color(0x94000000),
    label3 = Color(0x70000000),
    separator = Color(0x17000000),
    warn = Color(0xFF9A5200),
    info = Color(0xFF0A6CD6),
    ok = Color(0xFF17773A),
    scrim = Color(0x52000000),
)

val LocalEMColors = staticCompositionLocalOf { DarkColors }
