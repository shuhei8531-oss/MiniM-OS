package org.minim.bar

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.hypot

/**
 * Which drawing to show for a Bluetooth device: earbuds, headphones, speaker or watch.
 * Decided by the device's Bluetooth class, with a few name hints.
 */
object EarDevices {
    class Dev(val title: String, val asset: String, val headphone: Boolean)

    fun find(d: android.bluetooth.BluetoothDevice, name: String?): Dev? {
        val title = name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val n = title.lowercase()
        val cls = try { d.bluetoothClass } catch (e: Exception) { null }
        val dev = cls?.deviceClass ?: 0
        val major = cls?.majorDeviceClass ?: 0
        val C = android.bluetooth.BluetoothClass.Device::class.java
        fun k(f: String) = try { C.getField(f).getInt(null) } catch (e: Exception) { -1 }
        val asset = when {
            // name hints first (e.g. "Nothing Ear (3)", "... Headphone (1) Pro", "... Watch")
            n.contains("headphone") || n.contains("headset pro") -> "headphones"
            n.contains("watch") -> "watch"
            n.contains("speaker") || n.contains("soundbar") -> "speaker"
            n.contains("ear") || n.contains("buds") || n.contains("pods") -> "earbuds"
            dev == k("AUDIO_VIDEO_HEADPHONES") -> "headphones"
            dev == k("AUDIO_VIDEO_WEARABLE_HEADSET") || dev == k("AUDIO_VIDEO_HANDSFREE") -> "earbuds"
            dev == k("AUDIO_VIDEO_LOUDSPEAKER") || dev == k("AUDIO_VIDEO_PORTABLE_AUDIO") ||
                dev == k("AUDIO_VIDEO_HIFI_AUDIO") || dev == k("AUDIO_VIDEO_CAR_AUDIO") -> "speaker"
            major == android.bluetooth.BluetoothClass.Device.Major.WEARABLE -> "watch"
            else -> return null // phones, PCs, keyboards, etc.: no effect
        }
        return Dev(title, asset, asset != "earbuds")
    }

    private fun meta(d: android.bluetooth.BluetoothDevice, key: Int): Int? = try {
        val b = d.javaClass.getMethod("getMetadata", Int::class.javaPrimitiveType).invoke(d, key) as ByteArray?
        b?.let { String(it).trim().toIntOrNull() }?.takeIf { it in 0..100 }
    } catch (e: Throwable) {
        null
    }

    private fun level(d: android.bluetooth.BluetoothDevice): Int? = try {
        (d.javaClass.getMethod("getBatteryLevel").invoke(d) as Int).takeIf { it in 0..100 }
    } catch (e: Throwable) {
        null
    }

    /** "L80% C60% R80%" for earbuds that report each side, otherwise "80%"; "" while unknown. */
    fun battery(d: android.bluetooth.BluetoothDevice, dev: Dev): String {
        if (!dev.headphone) {
            // BluetoothDevice.METADATA_UNTETHERED_LEFT/RIGHT/CASE_BATTERY = 10/11/12
            val l = meta(d, 10); val r = meta(d, 11); val c = meta(d, 12)
            if (l != null || r != null || c != null) {
                fun f(v: Int?) = v?.let { "$it%" } ?: "--"
                return "L${f(l)} C${f(c)} R${f(r)}"
            }
        }
        return level(d)?.let { "$it%" } ?: ""
    }
}

/** Glass card: gold edge glow -> line art drawn top-down -> gold wipe to photo -> battery. */
@SuppressLint("ViewConstructor")
class EarEffectView(
    c: Context,
    private val title: String,
    private val line: Bitmap,
    private val photo: Bitmap,
    var battery: String,
    private val onClose: () -> Unit,
) : View(c) {
    private val d = c.resources.displayMetrics.density
    private fun dp(v: Float) = v * d

    val cardW = minOf(c.resources.displayMetrics.widthPixels - dp(48f), dp(340f))
    private val imgH = cardW * 602f / 760f
    private val titleH = dp(56f)
    private val batH = dp(48f)
    val cardH = titleH + imgH + batH
    private val btnR = dp(22f)
    val totalH = cardH + dp(16f) + btnR * 2 + dp(4f)

    private val card = RectF(dp(1f), dp(1f), cardW - dp(1f), cardH - dp(1f))
    private val img = RectF(dp(12f), titleH, cardW - dp(12f), titleH + imgH)
    private val radius = dp(24f)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ui.GLASS }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = dp(1f); color = Ui.GOLD; alpha = 120
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = Ui.GOLD; strokeCap = Paint.Cap.ROUND
    }
    private val screen = Paint(Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) }
    private val bmp = Paint(Paint.FILTER_BITMAP_FLAG)
    private val goldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ui.GOLD; strokeCap = Paint.Cap.ROUND }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Ui.WHITE; textSize = dp(17f); typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    private val batPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Ui.GOLD; textSize = dp(18f); textAlign = Paint.Align.CENTER; letterSpacing = 0.06f
    }
    private val btnFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF141212.toInt() }
    private val btnEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = dp(1.5f); color = Ui.GOLD
    }
    private val xPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Ui.WHITE; strokeWidth = dp(2.5f); strokeCap = Paint.Cap.ROUND
    }

    private val path = Path().apply { addRoundRect(card, radius, radius, Path.Direction.CW) }
    private val pm = PathMeasure(path, true)
    private val seg = Path()

    private var t = 0f // milliseconds
    private var closing = false
    private val anim = ValueAnimator.ofFloat(0f, 3600f).apply {
        duration = 3600
        interpolator = LinearInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
    }

    fun start() = anim.start()

    private fun ease(x: Float): Float { val v = x.coerceIn(0f, 1f); return v * v * (3 - 2 * v) }

    override fun onDraw(cv: Canvas) {
        val a = ease(t / 400f)
        val s = 0.92f + 0.08f * a
        cv.save()
        cv.scale(s, s, cardW / 2f, cardH / 2f)
        val alpha = (255 * a).toInt()

        fill.alpha = (0xCC * a).toInt()
        cv.drawRoundRect(card, radius, radius, fill)
        edge.alpha = (120 * a).toInt()
        cv.drawRoundRect(card, radius, radius, edge)

        // Gold glow running once around the edge.
        val g = (t - 200f) / 1000f
        if (g in 0f..1f) {
            val len = pm.length
            val head = len * ease(g)
            seg.reset()
            pm.getSegment((head - len * 0.22f).coerceAtLeast(0f), head, seg, true)
            val fade = if (g > 0.8f) (1f - g) / 0.2f else 1f
            glow.strokeWidth = dp(6f); glow.alpha = (60 * fade).toInt(); cv.drawPath(seg, glow)
            glow.strokeWidth = dp(2f); glow.alpha = (255 * fade).toInt(); cv.drawPath(seg, glow)
        }

        // Title
        titlePaint.alpha = alpha
        cv.drawText(title, cardW / 2f, titleH * 0.66f, titlePaint)

        // Line art: drawn top -> bottom with a gold scanline.
        val r = ease((t - 500f) / 1100f)
        if (r > 0f) {
            val yb = img.top + img.height() * r
            cv.save(); cv.clipRect(img.left, img.top, img.right, yb)
            cv.drawBitmap(line, null, img, screen)
            cv.restore()
            if (r < 1f) {
                goldLine.strokeWidth = dp(6f); goldLine.alpha = 60
                cv.drawLine(img.left + dp(20f), yb, img.right - dp(20f), yb, goldLine)
                goldLine.strokeWidth = dp(1.5f); goldLine.alpha = 255
                cv.drawLine(img.left + dp(20f), yb, img.right - dp(20f), yb, goldLine)
            }
        }

        // Gold vertical wipe: line art -> photo.
        val w = ease((t - 1700f) / 1100f)
        if (w > 0f) {
            val xb = img.left + img.width() * w
            cv.save(); cv.clipRect(img.left, img.top, xb, img.bottom)
            bmp.alpha = 255
            cv.drawBitmap(photo, null, img, bmp)
            cv.restore()
            if (w < 1f) {
                goldLine.strokeWidth = dp(8f); goldLine.alpha = 60
                cv.drawLine(xb, img.top, xb, img.bottom, goldLine)
                goldLine.strokeWidth = dp(2f); goldLine.alpha = 255
                cv.drawLine(xb, img.top, xb, img.bottom, goldLine)
            }
        }

        // Battery
        val ba = ease((t - 2900f) / 500f)
        if (ba > 0f && battery.isNotEmpty()) {
            batPaint.alpha = (255 * ba).toInt()
            cv.drawText(battery, cardW / 2f, titleH + imgH + batH * 0.62f, batPaint)
        }
        cv.restore()

        // × button under the card
        val bx = cardW / 2f
        val by = cardH + dp(16f) + btnR
        btnFill.alpha = alpha; btnEdge.alpha = alpha; xPaint.alpha = alpha
        cv.drawCircle(bx, by, btnR, btnFill)
        cv.drawCircle(bx, by, btnR, btnEdge)
        val k = btnR * 0.36f
        cv.drawLine(bx - k, by - k, bx + k, by + k, xPaint)
        cv.drawLine(bx - k, by + k, bx + k, by - k, xPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val by = cardH + dp(16f) + btnR
        if (e.action == MotionEvent.ACTION_UP && hypot(e.x - cardW / 2f, e.y - by) < btnR * 1.5f) {
            close(); return true
        }
        return e.action == MotionEvent.ACTION_DOWN && hypot(e.x - cardW / 2f, e.y - by) < btnR * 1.5f
    }

    fun close() {
        if (closing) return
        closing = true
        anim.cancel()
        animate().alpha(0f).scaleX(0.96f).scaleY(0.96f).setDuration(220).withEndAction(onClose).start()
    }

    companion object {
        fun load(c: Context, asset: String, kind: String): Bitmap? {
            val id = c.resources.getIdentifier("minim_bt_${asset}_$kind", "drawable", c.packageName)
            return if (id == 0) null else BitmapFactory.decodeResource(c.resources, id)
        }
    }
}
