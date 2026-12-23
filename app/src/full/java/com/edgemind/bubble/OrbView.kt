package com.edgemind.bubble

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.*
import android.view.View

/**
 * The floating EdgeMind orb: a frosted disc with a crimson glow, hairline rim and the
 * four-point sparkle mark. Drawn by hand so it stays crisp at any density.
 */
@SuppressLint("ViewConstructor")
class OrbView(context: Context, private val sizePx: Int, private val glowPx: Int) : View(context) {
    private val dark get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    private val accent get() = if (dark) 0xFFFF2E4D.toInt() else 0xFFD0142C.toInt()

    private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
    private val disc = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sparkle = Path()

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null) // needed for the blur mask glow
        contentDescription = "EdgeMind: rewrite this text"
        isClickable = true
    }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(sizePx + glowPx * 2, sizePx + glowPx * 2)

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f; val cy = height / 2f; val r = sizePx / 2f
        // Neon glow
        glow.color = accent
        glow.alpha = if (dark) 120 else 70
        glow.maskFilter = BlurMaskFilter(glowPx.toFloat(), BlurMaskFilter.Blur.NORMAL)
        canvas.drawCircle(cx, cy + glowPx * 0.15f, r * 0.92f, glow)
        // Frosted disc: translucent with a soft top highlight
        disc.shader = LinearGradient(
            0f, cy - r, 0f, cy + r,
            if (dark) intArrayOf(0xF2302F35.toInt(), 0xF216161A.toInt()) else intArrayOf(0xFAFFFFFF.toInt(), 0xF2F1F1F5.toInt()),
            null, Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, r, disc)
        rim.strokeWidth = r * 0.04f
        rim.color = if (dark) 0x33FFFFFF else 0x1F000000
        canvas.drawCircle(cx, cy, r - rim.strokeWidth / 2, rim)
        // Sparkle (same geometry as EMIcons.Sparkle): glyph spans x 2.5..21.2, y 2.5..20.4 on a 24 grid.
        // Scale it to ~56% of the disc diameter and centre its bounding box.
        val s = (2f * r * 0.56f) / (21.2f - 2.5f)
        val ox = cx - (2.5f + 21.2f) / 2f * s; val oy = cy - (2.5f + 20.4f) / 2f * s
        fun x(v: Float) = ox + v * s
        fun y(v: Float) = oy + v * s
        sparkle.reset()
        sparkle.moveTo(x(10f), y(2.5f))
        sparkle.cubicTo(x(10.7f), y(7.6f), x(12.4f), y(9.3f), x(17.5f), y(10f))
        sparkle.cubicTo(x(12.4f), y(10.7f), x(10.7f), y(12.4f), x(10f), y(17.5f))
        sparkle.cubicTo(x(9.3f), y(12.4f), x(7.6f), y(10.7f), x(2.5f), y(10f))
        sparkle.cubicTo(x(7.6f), y(9.3f), x(9.3f), y(7.6f), x(10f), y(2.5f))
        sparkle.close()
        sparkle.moveTo(x(18f), y(14f))
        sparkle.cubicTo(x(18.3f), y(16.2f), x(19f), y(16.9f), x(21.2f), y(17.2f))
        sparkle.cubicTo(x(19f), y(17.5f), x(18.3f), y(18.2f), x(18f), y(20.4f))
        sparkle.cubicTo(x(17.7f), y(18.2f), x(17f), y(17.5f), x(14.8f), y(17.2f))
        sparkle.cubicTo(x(17f), y(16.9f), x(17.7f), y(16.2f), x(18f), y(14f))
        sparkle.close()
        mark.shader = LinearGradient(x(3f), y(3f), x(21f), y(21f),
            intArrayOf(lighten(accent), accent), null, Shader.TileMode.CLAMP)
        canvas.drawPath(sparkle, mark)
    }

    private fun lighten(c: Int): Int {
        val r = Color.red(c); val g = Color.green(c); val b = Color.blue(c)
        return Color.rgb(r + (255 - r) / 3, g + (255 - g) / 3, b + (255 - b) / 3)
    }
}
