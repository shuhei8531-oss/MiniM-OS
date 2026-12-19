package org.minim.bar

import android.app.NotificationManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.provider.Settings
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Game mode settings. They only apply while a game is in front, and
 * everything is put back when the game is left.
 */
class GameState(private val c: Context) {
    private val prefs = c.getSharedPreferences("minim_game", Context.MODE_PRIVATE)
    var performance: Boolean
        get() = prefs.getBoolean("perf", false)
        set(v) { prefs.edit().putBoolean("perf", v).apply(); if (active) applyPerformance() }
    var quietNotifications: Boolean
        get() = prefs.getBoolean("quiet", true)
        set(v) { prefs.edit().putBoolean("quiet", v).apply(); if (active) applyQuiet() }
    var rejectCalls: Boolean
        get() = prefs.getBoolean("calls", false)
        set(v) { prefs.edit().putBoolean("calls", v).apply(); if (active) applyCalls() }
    var lockBrightness: Boolean
        get() = prefs.getBoolean("bright", false)
        set(v) { prefs.edit().putBoolean("bright", v).apply(); if (active) applyBrightness() }

    var active = false
        private set

    private var savedMinRate: Float? = null
    private var savedFilter: Int? = null
    private var savedBrightMode: Int? = null

    fun enterGame() {
        if (active) return
        active = true
        applyPerformance(); applyQuiet(); applyCalls(); applyBrightness()
    }

    fun leaveGame() {
        if (!active) return
        active = false
        restorePerformance(); restoreQuiet(); stopCallBlock(); restoreBrightness()
    }

    // --- performance: keep the screen at 120Hz ---
    private fun applyPerformance() {
        if (performance) {
            if (savedMinRate == null) savedMinRate = Settings.System.getFloat(c.contentResolver, "min_refresh_rate", 0f)
            putSystemFloat("min_refresh_rate", 120f)
        } else restorePerformance()
    }
    private fun restorePerformance() {
        savedMinRate?.let { putSystemFloat("min_refresh_rate", it) }
        savedMinRate = null
    }
    private fun putSystemFloat(k: String, v: Float) {
        try { Settings.System.putFloat(c.contentResolver, k, v) } catch (e: Exception) {}
    }

    // --- notifications: priority only ---
    private val nm get() = c.getSystemService(NotificationManager::class.java)
    private fun ensurePolicyAccess() {
        try {
            if (!nm.isNotificationPolicyAccessGranted) {
                nm.javaClass.getMethod("setNotificationPolicyAccessGranted", String::class.java,
                    Boolean::class.javaPrimitiveType).invoke(nm, c.packageName, true)
            }
        } catch (e: Throwable) {}
    }
    private fun applyQuiet() {
        if (!quietNotifications) { restoreQuiet(); return }
        try {
            ensurePolicyAccess()
            if (savedFilter == null) savedFilter = nm.currentInterruptionFilter
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        } catch (e: Exception) {}
    }
    private fun restoreQuiet() {
        try { savedFilter?.let { nm.setInterruptionFilter(it) } } catch (e: Exception) {}
        savedFilter = null
    }

    // --- calls: reject incoming calls while playing ---
    @Suppress("DEPRECATION")
    private var callListener: PhoneStateListener? = null
    @Suppress("DEPRECATION")
    private fun applyCalls() {
        if (!rejectCalls) { stopCallBlock(); return }
        if (callListener != null) return
        try {
            val tm = c.getSystemService(TelephonyManager::class.java)
            val l = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onCallStateChanged(state: Int, number: String?) {
                    if (state == TelephonyManager.CALL_STATE_RINGING) {
                        try { c.getSystemService(TelecomManager::class.java).endCall() } catch (e: Exception) {}
                    }
                }
            }
            tm.listen(l, PhoneStateListener.LISTEN_CALL_STATE)
            callListener = l
        } catch (e: Exception) {}
    }
    @Suppress("DEPRECATION")
    private fun stopCallBlock() {
        callListener?.let {
            try { c.getSystemService(TelephonyManager::class.java).listen(it, PhoneStateListener.LISTEN_NONE) } catch (e: Exception) {}
        }
        callListener = null
    }

    // --- brightness: turn off auto brightness while playing ---
    private fun applyBrightness() {
        if (!lockBrightness) { restoreBrightness(); return }
        try {
            if (savedBrightMode == null) savedBrightMode = Settings.System.getInt(c.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            Settings.System.putInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        } catch (e: Exception) {}
    }
    private fun restoreBrightness() {
        try { savedBrightMode?.let { Settings.System.putInt(c.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, it) } } catch (e: Exception) {}
        savedBrightMode = null
    }

    companion object {
        private const val KEY_ADDED = "games_added"
        private const val KEY_REMOVED = "games_removed"
        private fun set(c: Context, k: String): MutableSet<String> =
            HashSet(c.getSharedPreferences("minim_game", Context.MODE_PRIVATE).getStringSet(k, emptySet())!!)

        /** Manual choice from MiniM Bar: use / don't use the game menu in this app. */
        fun setManual(c: Context, pkg: String, game: Boolean) {
            val added = set(c, KEY_ADDED); val removed = set(c, KEY_REMOVED)
            if (game) { added.add(pkg); removed.remove(pkg) } else { removed.add(pkg); added.remove(pkg) }
            c.getSharedPreferences("minim_game", Context.MODE_PRIVATE).edit()
                .putStringSet(KEY_ADDED, added).putStringSet(KEY_REMOVED, removed).apply()
        }

        @Suppress("DEPRECATION")
        fun isGame(c: Context, pkg: String?): Boolean {
            if (pkg == null) return false
            if (pkg in set(c, KEY_ADDED)) return true
            if (pkg in set(c, KEY_REMOVED)) return false
            return try {
                val ai = c.packageManager.getApplicationInfo(pkg, 0)
                ai.category == ApplicationInfo.CATEGORY_GAME || (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
            } catch (e: Exception) {
                false
            }
        }
    }
}

/** The game menu panel (black glass, gold accents), like Nothing's game mode. */
class GameMenu(private val c: Context, private val state: GameState, private val onClose: () -> Unit) {
    private fun dp(v: Float) = Ui.dp(c, v)
    val root = FrameLayout(c)

    fun build(): View { render(); return root }

    private fun render() {
        root.removeAllViews()
        root.background = Ui.glass(c, 28f)
        root.setPadding(dp(16f), dp(14f), dp(16f), dp(14f))
        val scroll = ScrollView(c).apply { isVerticalScrollBarEnabled = false }
        val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(col)
        root.addView(scroll)

        col.addView(Ui.label(c, "ゲームモード", 18f, Ui.WHITE).apply {
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(4f), 0, 0, dp(10f))
        })

        // Performance mode (big switch)
        col.addView(bigSwitch("パフォーマンスモード", "画面を120Hzに固定して、なめらかさを優先", state.performance) {
            state.performance = !state.performance; render()
        }, full())

        // 2 x 2 tiles
        val tiles = listOf(
            Tile("着信", if (state.rejectCalls) "拒否する" else "通常", state.rejectCalls) {
                state.rejectCalls = !state.rejectCalls; render()
            },
            Tile("通知", if (state.quietNotifications) "最小限" else "すべて", state.quietNotifications) {
                state.quietNotifications = !state.quietNotifications; render()
            },
            Tile("明るさ", if (state.lockBrightness) "固定" else "自動", state.lockBrightness) {
                state.lockBrightness = !state.lockBrightness; render()
            },
            Tile("画面録画", "クイック設定から", false) {
                openQuickSettings(); onClose()
            },
        )
        for (row in tiles.chunked(2)) {
            val r = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEachIndexed { i, t ->
                r.addView(tile(t), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (i == 0) rightMargin = dp(8f)
                })
            }
            col.addView(r, full())
        }

        // Music (only while something is playing)
        MusicCard.build(c) { render() }?.let { col.addView(it, full()) }
    }

    private class Tile(val title: String, val value: String, val on: Boolean, val click: () -> Unit)

    private fun full() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8f) }

    private fun bg(on: Boolean) = GradientDrawable().apply {
        setColor(if (on) 0x33E8C93A else Ui.CARD)
        cornerRadius = dp(18f).toFloat()
        if (on) setStroke(dp(1f), Ui.GOLD)
    }

    private fun bigSwitch(title: String, sub: String, on: Boolean, click: () -> Unit): View {
        val row = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg(on)
            setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
            setOnClickListener { click() }
        }
        // pill switch
        val pill = FrameLayout(c).apply {
            background = GradientDrawable().apply {
                setColor(if (on) Ui.GOLD else 0xFF2A2A2E.toInt()); cornerRadius = dp(18f).toFloat()
            }
        }
        pill.addView(TextView(c).apply {
            text = "⚡"; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(if (on) 0xFF121214.toInt() else Ui.WHITE)
            background = GradientDrawable().apply {
                setColor(if (on) 0xFFFFFFFF.toInt() else 0xFF44444A.toInt()); cornerRadius = dp(15f).toFloat()
            }
        }, FrameLayout.LayoutParams(dp(30f), dp(30f)).apply {
            gravity = (if (on) Gravity.END else Gravity.START) or Gravity.CENTER_VERTICAL
            setMargins(dp(3f), dp(3f), dp(3f), dp(3f))
        })
        row.addView(pill, LinearLayout.LayoutParams(dp(64f), dp(36f)))
        val texts = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12f), 0, 0, 0) }
        texts.addView(Ui.label(c, title, 15f, Ui.WHITE).apply { typeface = Typeface.DEFAULT_BOLD })
        texts.addView(Ui.label(c, sub, 12f, Ui.GRAY))
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun tile(t: Tile): View = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        background = bg(t.on)
        setPadding(dp(14f), dp(10f), dp(14f), dp(10f))
        addView(Ui.label(c, t.title, 15f, Ui.WHITE).apply { typeface = Typeface.DEFAULT_BOLD })
        addView(Ui.label(c, t.value, 12f, if (t.on) Ui.GOLD else Ui.GRAY))
        setOnClickListener { t.click() }
    }

    private fun openQuickSettings() {
        try {
            val sb = c.getSystemService("statusbar")
            sb.javaClass.getMethod("expandSettingsPanel").invoke(sb)
        } catch (e: Throwable) {}
    }
}
