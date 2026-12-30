package com.example.buddy

import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/**
 * Lightweight animated View displaying the crisp pixel-art full-body buddy sprite.
 * Supports drag callbacks, tap-to-wave/open, optional shadow/close chip, and live suit switching.
 */
class BuddyOverlayView(
    context: Context,
    var buddyStyle: BuddyStyle = BuddyStyle.EXO_MECH,
    var buddySuit: BuddySuit = BuddySuit.CRIMSON_GOLD,
    var showCloseChip: Boolean = false,
    var showShadow: Boolean = true,
    private val animate: Boolean = true,
    private val interactive: Boolean = false,
    private val onTapBuddy: (() -> Unit)? = null,
    private val onCloseTapped: (() -> Unit)? = null,
    private val onDragBy: ((dx: Float, dy: Float) -> Unit)? = null
) : View(context) {

    private val renderer = PixelArmorRenderer()
    private val startMs = SystemClock.elapsedRealtime()
    private var waveUntilMs = 0L

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var moved = false

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (isAttachedToWindow && visibility == VISIBLE && animate) {
                invalidate()
                postDelayed(this, 66L) // ~15fps crisp pixel-art animation, ultra low battery
            }
        }
    }

    fun triggerWave() {
        waveUntilMs = SystemClock.elapsedRealtime() + 1400L
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        removeCallbacks(frameRunnable)
        if (animate) post(frameRunnable)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frameRunnable)
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = SystemClock.elapsedRealtime()
        val timeSec = if (animate) (now - startMs) / 1000f else 0f
        val waveBoost = if (now < waveUntilMs) {
            ((waveUntilMs - now) / 1400f).coerceIn(0f, 1f)
        } else {
            0f
        }
        renderer.draw(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            style = buddyStyle,
            suit = buddySuit,
            timeSec = timeSec,
            waveBoost = waveBoost,
            showCloseChip = showCloseChip,
            showShadow = showShadow
        )
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!interactive) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                moved = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - lastRawX
                val dy = event.rawY - lastRawY
                if (abs(event.rawX - downRawX) > 12f || abs(event.rawY - downRawY) > 12f) {
                    moved = true
                }
                if (moved) {
                    onDragBy?.invoke(dx, dy)
                }
                lastRawX = event.rawX
                lastRawY = event.rawY
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    if (showCloseChip && event.x > width * 0.72f && event.y < height * 0.22f) {
                        onCloseTapped?.invoke()
                    } else {
                        triggerWave()
                        onTapBuddy?.invoke()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
