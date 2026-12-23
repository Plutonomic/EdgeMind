package com.edgemind.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Custom line icons (24dp grid, 1.8 stroke) drawn for EdgeMind. Tint them with Icon(tint = ...). */
object EMIcons {
    private fun icon(name: String, filled: Boolean = false, block: PathBuilder.() -> Unit) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            if (filled) path(fill = SolidColor(Color.Black), pathBuilder = block)
            else path(
                stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, pathBuilder = block,
            )
        }.build()

    /** Four-point sparkle with a small companion star: the EdgeMind mark. */
    val Sparkle = icon("sparkle", filled = true) {
        moveTo(10f, 2.5f)
        curveTo(10.7f, 7.6f, 12.4f, 9.3f, 17.5f, 10f)
        curveTo(12.4f, 10.7f, 10.7f, 12.4f, 10f, 17.5f)
        curveTo(9.3f, 12.4f, 7.6f, 10.7f, 2.5f, 10f)
        curveTo(7.6f, 9.3f, 9.3f, 7.6f, 10f, 2.5f)
        close()
        moveTo(18f, 14f)
        curveTo(18.3f, 16.2f, 19f, 16.9f, 21.2f, 17.2f)
        curveTo(19f, 17.5f, 18.3f, 18.2f, 18f, 20.4f)
        curveTo(17.7f, 18.2f, 17f, 17.5f, 14.8f, 17.2f)
        curveTo(17f, 16.9f, 17.7f, 16.2f, 18f, 14f)
        close()
    }
    val Write = icon("write") {
        moveTo(4f, 20f); lineTo(8f, 19f); lineTo(18.5f, 8.5f); lineTo(15.5f, 5.5f); lineTo(5f, 16f); close()
        moveTo(13.5f, 7.5f); lineTo(16.5f, 10.5f)
        moveTo(12f, 20f); lineTo(20f, 20f)
    }
    val Bell = icon("bell") {
        moveTo(6f, 16.5f); lineTo(6f, 11f)
        curveTo(6f, 7.7f, 8.7f, 5f, 12f, 5f); curveTo(15.3f, 5f, 18f, 7.7f, 18f, 11f)
        lineTo(18f, 16.5f); lineTo(19.5f, 18f); lineTo(4.5f, 18f); close()
        moveTo(10f, 20.5f); curveTo(10.5f, 21.3f, 11.2f, 21.6f, 12f, 21.6f); curveTo(12.8f, 21.6f, 13.5f, 21.3f, 14f, 20.5f)
        moveTo(12f, 3f); lineTo(12f, 5f)
    }
    val Cube = icon("cube") {
        moveTo(12f, 3f); lineTo(20f, 7.5f); lineTo(20f, 16.5f); lineTo(12f, 21f); lineTo(4f, 16.5f); lineTo(4f, 7.5f); close()
        moveTo(4f, 7.5f); lineTo(12f, 12f); lineTo(20f, 7.5f)
        moveTo(12f, 12f); lineTo(12f, 21f)
    }
    val Sliders = icon("sliders") {
        moveTo(4f, 7f); lineTo(20f, 7f); moveTo(4f, 12f); lineTo(20f, 12f); moveTo(4f, 17f); lineTo(20f, 17f)
        moveTo(9f, 5f); lineTo(9f, 9f); moveTo(15f, 10f); lineTo(15f, 14f); moveTo(7f, 15f); lineTo(7f, 19f)
    }
    val ChevronRight = icon("chevron") { moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f) }
    val Check = icon("check") { moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f) }
    val Copy = icon("copy") {
        moveTo(9f, 9f); lineTo(19f, 9f); lineTo(19f, 19f); lineTo(9f, 19f); close()
        moveTo(15f, 9f); lineTo(15f, 5f); lineTo(5f, 5f); lineTo(5f, 15f); lineTo(9f, 15f)
    }
    val Retry = icon("retry") {
        moveTo(19f, 12f); curveTo(19f, 15.9f, 15.9f, 19f, 12f, 19f); curveTo(8.1f, 19f, 5f, 15.9f, 5f, 12f)
        curveTo(5f, 8.1f, 8.1f, 5f, 12f, 5f); curveTo(14.3f, 5f, 16.3f, 6.1f, 17.6f, 7.8f)
        moveTo(18f, 3.5f); lineTo(18f, 8f); lineTo(13.5f, 8f)
    }
    val Lock = icon("lock") {
        moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 20f); lineTo(6f, 20f); close()
        moveTo(8.5f, 11f); lineTo(8.5f, 8f); curveTo(8.5f, 6f, 10f, 4.5f, 12f, 4.5f); curveTo(14f, 4.5f, 15.5f, 6f, 15.5f, 8f); lineTo(15.5f, 11f)
    }
    val Warning = icon("warning") {
        moveTo(12f, 4f); lineTo(21f, 19.5f); lineTo(3f, 19.5f); close()
        moveTo(12f, 10f); lineTo(12f, 14f); moveTo(12f, 16.8f); lineTo(12f, 17f)
    }
    val Trash = icon("trash") {
        moveTo(4.5f, 6.5f); lineTo(19.5f, 6.5f)
        moveTo(9.5f, 6.5f); lineTo(9.5f, 4.5f); lineTo(14.5f, 4.5f); lineTo(14.5f, 6.5f)
        moveTo(6.5f, 6.5f); lineTo(7.5f, 19.5f); lineTo(16.5f, 19.5f); lineTo(17.5f, 6.5f)
        moveTo(10.2f, 10.5f); lineTo(10.5f, 16f); moveTo(13.8f, 10.5f); lineTo(13.5f, 16f)
    }
    val Close = icon("close") { moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f) }
}
