package com.edgemind.bubble

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.Rect
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.view.HapticFeedbackConstants
import android.view.animation.OvershootInterpolator
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.edgemind.AppGraph
import com.edgemind.entry.ProcessTextActivity
import com.edgemind.entry.ReplaceBridge
import kotlin.math.abs

/**
 * Shows a floating ✨ button beside the focused text field in any app. Tapping it opens the
 * EdgeMind popup with the field's text; "Replace" writes the result back via ACTION_SET_TEXT.
 * Only reads the focused editable field, never password fields.
 */
class EdgeAccessibilityService : AccessibilityService() {
    private lateinit var wm: WindowManager
    private var bubble: View? = null
    private var params: WindowManager.LayoutParams? = null
    private var target: AccessibilityNodeInfo? = null

    override fun onServiceConnected() {
        wm = getSystemService(WindowManager::class.java)
        ReplaceBridge.writer = ::writeBack
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString()
        if (pkg == packageName) return // our own popup: keep the bubble state as is
        if (!AppGraph.store(this).bubbleEnabled) { hide(); return }

        val focused = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (focused != null && BubbleRules.eligible(
                editable = focused.isEditable, password = focused.isPassword,
                pkg = focused.packageName?.toString(), ownPkg = packageName,
            )) {
            target = focused
            val r = Rect().also { focused.getBoundsInScreen(it) }
            show(r)
        } else {
            target = null
            hide()
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        hide()
        if (ReplaceBridge.writer == ::writeBack) ReplaceBridge.writer = null
        super.onDestroy()
    }

    // ---- orb view ----------------------------------------------------------------------------

    private fun dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()
    private val orbSize get() = dp(46)
    private val glow get() = dp(10)
    private var userPos: Pair<Int, Int>? = null // remembered after a drag, for this session

    private fun show(field: Rect) {
        val total = orbSize + glow * 2
        val screenW = resources.displayMetrics.widthPixels
        val (x, y) = userPos ?: (screenW - total - dp(2) to
            BubbleRules.bubbleY(field.top, field.bottom, orbSize, resources.displayMetrics.heightPixels) - glow)
        val existing = bubble
        if (existing != null) {
            params?.let { p -> if (p.x != x || p.y != y) { p.x = x; p.y = y; wm.updateViewLayout(existing, p) } }
            return
        }
        val v = OrbView(this, orbSize, glow)
        val p = WindowManager.LayoutParams(
            total, total,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; this.x = x; this.y = y }
        v.setOnTouchListener(OrbTouch(p))
        // Appear with a small spring pop.
        v.scaleX = 0.6f; v.scaleY = 0.6f; v.alpha = 0f
        wm.addView(v, p)
        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260).setInterpolator(OvershootInterpolator(1.4f)).start()
        bubble = v; params = p
    }

    private fun hide() {
        bubble?.let { v ->
            bubble = null; params = null
            v.animate().scaleX(0.6f).scaleY(0.6f).alpha(0f).setDuration(140)
                .withEndAction { runCatching { wm.removeView(v) } }.start()
        }
    }

    /** Press = shrink + haptic; drag moves freely and snaps to the nearest side; tap opens the popup. */
    private inner class OrbTouch(private val p: WindowManager.LayoutParams) : View.OnTouchListener {
        private var downX = 0f; private var downY = 0f; private var startX = 0; private var startY = 0; private var moved = false
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = p.x; startY = p.y; moved = false
                    v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(90).start()
                    v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (e.rawX - downX).toInt(); val dy = (e.rawY - downY).toInt()
                    if (abs(dx) > dp(6) || abs(dy) > dp(6)) moved = true
                    if (moved) { p.x = startX + dx; p.y = (startY + dy).coerceAtLeast(0); wm.updateViewLayout(v, p) }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(OvershootInterpolator(2f)).start()
                    if (moved) snapToEdge(v) else if (e.actionMasked == MotionEvent.ACTION_UP) { v.performClick(); openPopup() }
                }
            }
            return true
        }

        private fun snapToEdge(v: View) {
            val screenW = resources.displayMetrics.widthPixels
            val target = BubbleRules.snapX(p.x, v.width, screenW, dp(2))
            ValueAnimator.ofInt(p.x, target).apply {
                duration = 320
                interpolator = OvershootInterpolator(0.9f)
                addUpdateListener { if (bubble === v) { p.x = it.animatedValue as Int; wm.updateViewLayout(v, p) } }
                doOnEndCompat { userPos = target to p.y }
                start()
            }
        }
    }

    // ---- popup + write back --------------------------------------------------------------------

    private fun openPopup() {
        val node = target ?: return
        node.refresh()
        val text = if (node.isShowingHintText) "" else node.text?.toString().orEmpty()
        if (text.isBlank()) return
        startActivity(Intent(this, ProcessTextActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
            .putExtra(Intent.EXTRA_PROCESS_TEXT, text)
            .putExtra(ReplaceBridge.EXTRA_FROM_BUBBLE, true))
    }

    private fun writeBack(newText: String): Boolean {
        val node = target ?: return false
        if (!node.refresh() || !node.isEditable) return false
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText)
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }
}

private fun ValueAnimator.doOnEndCompat(block: () -> Unit) = addListener(object : AnimatorListenerAdapter() {
    override fun onAnimationEnd(animation: Animator) = block()
})
