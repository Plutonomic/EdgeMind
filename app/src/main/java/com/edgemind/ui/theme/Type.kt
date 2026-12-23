package com.edgemind.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.edgemind.R

/** Inter (SIL OFL) on an Apple-style text scale. Sizes are sp, so they follow the system font size. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double) = TextStyle(
    fontFamily = Inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.em,
)

@Immutable
data class EMType(
    val largeTitle: TextStyle = style(34, 41, FontWeight.Bold, -0.012),
    val title: TextStyle = style(22, 28, FontWeight.SemiBold, -0.01),
    val headline: TextStyle = style(17, 22, FontWeight.SemiBold, -0.006),
    val body: TextStyle = style(17, 24, FontWeight.Normal, -0.006),
    val callout: TextStyle = style(16, 21, FontWeight.Normal, -0.005),
    val subhead: TextStyle = style(15, 20, FontWeight.Normal, -0.004),
    val footnote: TextStyle = style(13, 18, FontWeight.Normal, 0.0),
    val caption: TextStyle = style(12, 16, FontWeight.Medium, 0.0),
    val sectionHeader: TextStyle = style(13, 18, FontWeight.SemiBold, 0.02),
)

val LocalEMType = staticCompositionLocalOf { EMType() }
