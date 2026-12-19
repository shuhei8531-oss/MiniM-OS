package org.minim.bar

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/** Music card shared by MiniM Bar and the game menu. */
object MusicCard {
    fun activeController(c: Context): MediaController? = try {
        val msm = c.getSystemService(MediaSessionManager::class.java)
        msm.getActiveSessions(null as ComponentName?).firstOrNull {
            val s = it.playbackState?.state
            it.metadata != null && (s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_PAUSED ||
                s == PlaybackState.STATE_BUFFERING)
        }
    } catch (e: Exception) {
        null
    }

    /** Returns null when nothing is playing (same as Android hiding its media controls). */
    fun build(c: Context, refresh: () -> Unit): View? {
        fun dp(v: Float) = Ui.dp(c, v)
        val mc = activeController(c) ?: return null
        val md = mc.metadata ?: return null
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.card(c)
            setPadding(dp(10f), dp(10f), dp(10f), dp(8f))
        }
        val top = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val art: Bitmap? = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
        if (art != null) {
            top.addView(ImageView(c).apply {
                setImageBitmap(art)
                scaleType = ImageView.ScaleType.CENTER_CROP
                clipToOutline = true
                background = GradientDrawable().apply { cornerRadius = dp(8f).toFloat() }
            }, LinearLayout.LayoutParams(dp(44f), dp(44f)).apply { rightMargin = dp(10f) })
        }
        val texts = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(Ui.label(c, md.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "", 14f, Ui.WHITE).apply {
            maxLines = 1
        })
        texts.addView(Ui.label(c, md.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "", 12f, Ui.GRAY).apply {
            maxLines = 1
        })
        top.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(top)

        val dur = md.getLong(MediaMetadata.METADATA_KEY_DURATION)
        if (dur > 0) {
            box.addView(SeekBar(c).apply {
                max = dur.toInt()
                progress = (mc.playbackState?.position ?: 0L).toInt()
                progressTintList = android.content.res.ColorStateList.valueOf(Ui.GOLD)
                thumbTintList = android.content.res.ColorStateList.valueOf(Ui.GOLD)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar, p: Int, user: Boolean) {
                        if (user) mc.transportControls.seekTo(p.toLong())
                    }
                    override fun onStartTrackingTouch(s: SeekBar) {}
                    override fun onStopTrackingTouch(s: SeekBar) {}
                })
            })
        }

        val playing = mc.playbackState?.state == PlaybackState.STATE_PLAYING
        val buttons = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        fun btn(kind: Int, desc: String, color: Int, action: () -> Unit) = MediaIcon(c, kind, color).apply {
            contentDescription = desc
            setOnClickListener { action(); postDelayed({ refresh() }, 300) }
        }
        val lp = { LinearLayout.LayoutParams(dp(48f), dp(40f)).apply { leftMargin = dp(6f); rightMargin = dp(6f) } }
        buttons.addView(btn(MediaIcon.PREV, "前の曲", Ui.WHITE) { mc.transportControls.skipToPrevious() }, lp())
        buttons.addView(btn(if (playing) MediaIcon.PAUSE else MediaIcon.PLAY, if (playing) "一時停止" else "再生", Ui.GOLD) {
            if (playing) mc.transportControls.pause() else mc.transportControls.play()
        }, lp())
        buttons.addView(btn(MediaIcon.NEXT, "次の曲", Ui.WHITE) { mc.transportControls.skipToNext() }, lp())
        box.addView(buttons)
        return box
    }

}

/** Play / pause / previous / next drawn as clean shapes (no emoji). */
class MediaIcon(c: Context, private val kind: Int, private val color: Int) : View(c) {
    companion object { const val PLAY = 0; const val PAUSE = 1; const val PREV = 2; const val NEXT = 3 }
    private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { this.color = this@MediaIcon.color }
    private val path = android.graphics.Path()
    override fun onDraw(cv: android.graphics.Canvas) {
        val s = minOf(width, height) * 0.42f      // icon size
        val cx = width / 2f; val cy = height / 2f
        val r = s * 0.12f
        path.reset()
        when (kind) {
            PLAY -> {
                path.moveTo(cx - s * 0.38f, cy - s / 2); path.lineTo(cx + s * 0.5f, cy); path.lineTo(cx - s * 0.38f, cy + s / 2); path.close()
                cv.drawPath(path, p)
            }
            PAUSE -> {
                val w = s * 0.28f; val gap = s * 0.16f
                cv.drawRoundRect(cx - gap - w, cy - s / 2, cx - gap, cy + s / 2, r, r, p)
                cv.drawRoundRect(cx + gap, cy - s / 2, cx + gap + w, cy + s / 2, r, r, p)
            }
            PREV, NEXT -> {
                cv.save()
                if (kind == NEXT) cv.scale(-1f, 1f, cx, cy)
                val bar = s * 0.14f
                cv.drawRoundRect(cx - s / 2, cy - s / 2, cx - s / 2 + bar, cy + s / 2, r, r, p)
                path.moveTo(cx - s / 2 + bar, cy); path.lineTo(cx + s * 0.02f, cy - s / 2); path.lineTo(cx + s * 0.02f, cy + s / 2); path.close()
                path.moveTo(cx, cy); path.lineTo(cx + s / 2, cy - s / 2); path.lineTo(cx + s / 2, cy + s / 2); path.close()
                cv.drawPath(path, p)
                cv.restore()
            }
        }
    }
}
