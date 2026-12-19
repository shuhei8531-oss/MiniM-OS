/*
 * SPDX-FileCopyrightText: MiniM OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.aperture.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import org.lineageos.aperture.R
import org.lineageos.aperture.models.Rotation
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * MiniM: zoom dial. A ruler of 0.1x ticks that slides under a fixed gold
 * center line. Drag left/right (on the dial, or forwarded from the lens
 * buttons) to zoom.
 */
class ZoomDialView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val gold = 0xFFE8C93A.toInt()

    private val zenDots: Typeface = try {
        context.resources.getFont(R.font.minim_zendots)
    } catch (e: Exception) {
        Typeface.DEFAULT_BOLD
    }

    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        strokeCap = Paint.Cap.ROUND
    }
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        typeface = zenDots
        textAlign = Paint.Align.CENTER
        textSize = dp(13f)
    }
    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = gold
        strokeWidth = dp(2f)
        strokeCap = Paint.Cap.ROUND
    }
    private val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xE6000000.toInt() }
    private val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = gold
        style = Paint.Style.STROKE
        strokeWidth = dp(1.2f)
    }
    private val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = gold
        typeface = zenDots
        textAlign = Paint.Align.CENTER
        textSize = dp(14f)
    }
    private val shadePaint = Paint()

    /** Pixels between two 0.1x ticks. */
    private val stepPx = dp(9f)

    private var minRatio = 1f
    private var maxRatio = 10f

    /** Ratio currently under the center line (continuous while dragging). */
    private var ratio = 1f

    private var lastReported = -1
    private var lastX = 0f
    private var dragging = false

    var onRatioChangedByUser: ((ratio: Float) -> Unit)? = null

    /** Called when a user drag starts / ends (to keep the dial visible). */
    var onUserDragStateChanged: ((dragging: Boolean) -> Unit)? = null

    // Kept for API compatibility with the old slider.
    var screenRotation = Rotation.ROTATION_0

    val isUserDragging get() = dragging

    fun setZoomState(zoomRatio: Float, min: Float, max: Float) {
        minRatio = maxOf(1f, min)
        maxRatio = maxOf(minRatio + 0.1f, max)
        if (!dragging) {
            ratio = zoomRatio.coerceIn(minRatio, maxRatio)
            lastReported = (ratio * 10).roundToInt()
        }
        invalidate()
    }

    // --- Drag API (also used by the lens buttons) ---

    fun beginDrag() {
        dragging = true
        onUserDragStateChanged?.invoke(true)
    }

    fun dragBy(dx: Float) {
        // Finger moves left -> larger numbers slide to the center -> zoom in.
        ratio = (ratio - dx / stepPx * 0.1f).coerceIn(minRatio, maxRatio)
        val tenth = (ratio * 10).roundToInt()
        if (tenth != lastReported) {
            lastReported = tenth
            onRatioChangedByUser?.invoke(tenth / 10f)
            if (tenth % 10 == 0) {
                performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
        invalidate()
    }

    fun endDrag() {
        dragging = false
        ratio = lastReported / 10f
        onUserDragStateChanged?.invoke(false)
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                parent?.requestDisallowInterceptTouchEvent(true)
                beginDrag()
            }
            MotionEvent.ACTION_MOVE -> {
                dragBy(event.x - lastX)
                lastX = event.x
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> endDrag()
        }
        return true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        shadePaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0x00000000, 0x99000000.toInt(), 0xE6000000.toInt()),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f

        // Darken from the bottom so the ticks stay readable on bright scenes.
        canvas.drawRect(0f, 0f, w, h, shadePaint)

        val baseY = h - dp(30f)          // bottom of the ticks
        val numberY = h - dp(10f)

        val minTenth = (minRatio * 10).roundToInt()
        val maxTenth = (maxRatio * 10).roundToInt()
        for (t in minTenth..maxTenth) {
            val x = cx + (t / 10f - ratio) * 10f * stepPx
            if (x < -stepPx || x > w + stepPx) continue
            // Fade out towards the edges.
            val edge = (minOf(x, w - x) / dp(48f)).coerceIn(0f, 1f)
            val whole = t % 10 == 0
            val labeled = whole && (t / 10 in LABELS)
            val half = t % 5 == 0
            val len = when {
                labeled -> dp(20f)
                whole -> dp(14f)
                half -> dp(10f)
                else -> dp(7f)
            }
            tickPaint.strokeWidth = if (labeled) dp(2f) else dp(1f)
            tickPaint.alpha = ((if (labeled || whole) 255 else 170) * edge).toInt()
            canvas.drawLine(x, baseY - len, x, baseY, tickPaint)
            if (labeled) {
                numberPaint.alpha = (255 * edge).toInt()
                canvas.drawText((t / 10).toString(), x, numberY, numberPaint)
            }
        }

        // Gold center line.
        canvas.drawLine(cx, baseY - dp(34f), cx, baseY + dp(2f), centerPaint)

        // Badge "3.1x" above the line.
        val label = "%.1f×".format(lastReported.coerceAtLeast(minTenth) / 10f)
        val tw = badgeText.measureText(label)
        val bh = dp(28f)
        val bw = tw + dp(24f)
        val top = baseY - dp(34f) - dp(8f) - bh
        val rect = RectF(cx - bw / 2f, top, cx + bw / 2f, top + bh)
        canvas.drawRoundRect(rect, bh / 2f, bh / 2f, badgeFill)
        canvas.drawRoundRect(rect, bh / 2f, bh / 2f, badgeStroke)
        val fm = badgeText.fontMetrics
        canvas.drawText(label, cx, rect.centerY() - (fm.ascent + fm.descent) / 2f, badgeText)
    }

    companion object {
        private val LABELS = setOf(1, 2, 3, 4, 5, 10)
    }
}
