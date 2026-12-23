package com.edgemind.bubble

/** Pure decisions for the floating button (unit-tested). */
object BubbleRules {
    /** Only real, non-secret input fields in other apps. */
    fun eligible(editable: Boolean, password: Boolean, pkg: String?, ownPkg: String): Boolean =
        editable && !password && pkg != null && pkg != ownPkg && pkg != "com.android.systemui"

    /** Sits just above the field (or below it if the field is at the top), clamped to the screen. */
    fun bubbleY(fieldTop: Int, fieldBottom: Int, size: Int, screenH: Int): Int {
        val above = fieldTop - size - size / 4
        val y = if (above >= size) above else fieldBottom + size / 4
        return y.coerceIn(0, (screenH - size).coerceAtLeast(0))
    }

    /** Left or right edge, whichever the orb's centre is closer to. */
    fun snapX(x: Int, width: Int, screenW: Int, margin: Int): Int =
        if (x + width / 2 < screenW / 2) margin else screenW - width - margin
}
