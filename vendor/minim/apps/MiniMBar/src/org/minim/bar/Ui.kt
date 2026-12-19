package org.minim.bar

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.TextView

/** MiniM colors and small UI helpers. */
object Ui {
    const val GOLD = 0xFFE8C93A.toInt()
    const val GLASS = 0xCC121214.toInt()
    const val CARD = 0x14FFFFFF
    const val WHITE = 0xFFFFFFFF.toInt()
    const val GRAY = 0xFF9A9A9E.toInt()

    fun dp(c: Context, v: Float): Int = (v * c.resources.displayMetrics.density + 0.5f).toInt()

    fun glass(c: Context, radius: Float = 24f): GradientDrawable = GradientDrawable().apply {
        setColor(GLASS)
        cornerRadius = dp(c, radius).toFloat()
        setStroke(dp(c, 1f), GOLD)
    }

    fun card(c: Context): GradientDrawable = GradientDrawable().apply {
        setColor(CARD)
        cornerRadius = dp(c, 14f).toFloat()
    }

    fun label(c: Context, text: String, size: Float = 12f, color: Int = GOLD): TextView =
        TextView(c).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
}
