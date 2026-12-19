package org.minim.bar

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import kotlin.math.hypot

/**
 * Always-running MiniM service:
 *  - on the home screen only: a thin handle on the upper right edge;
 *    swipe left on it to open MiniM Bar
 *  - clipboard history for MiniM Bar
 *  - earbud connection effect for the four Nothing devices
 *  - dark/light switch animation
 *  - game menu: while a game is in front, swipe right from the upper left edge
 *  - double-tap around the front camera (any app) to open/close MiniM Bar
 */
class BarService : Service() {
    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var handle: View? = null
    private var panelWindow: View? = null
    private var earWindow: EarEffectView? = null
    private var lastNight = 0
    private val lastEffect = HashMap<String, Long>()

    private fun dp(v: Float) = Ui.dp(this, v)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        lastNight = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        listenClipboard()
        val f = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        registerReceiver(btReceiver, f, Context.RECEIVER_EXPORTED)
        // The launcher tells us when the home screen is showing.
        registerReceiver(homeReceiver, IntentFilter(ACTION_HOME), Context.RECEIVER_EXPORTED)
        if (homeIsShowing()) setHomeVisible(true)
        game = GameState(this)
        handler.post(gamePoll)
        // SystemUI sends this when the status bar is double-tapped around the camera.
        registerReceiver(toggleReceiver, IntentFilter(ACTION_TOGGLE), Context.RECEIVER_EXPORTED)
        updateLandscapeTap()
    }

    /** In landscape the camera hole is on the side (no status bar there): use our own tap area. */
    private fun updateLandscapeTap() {
        val land = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (land) {
            if (cutoutView == null) addCutoutTap() else moveCutoutTap()
        } else {
            cutoutView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
            cutoutView = null
        }
    }

    private var lastToggle = 0L

    private val toggleReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val km = getSystemService(android.app.KeyguardManager::class.java)
            if (km.isKeyguardLocked) return // never over the lock screen
            // SystemUI may report the same double-tap twice: ignore repeats within 600ms
            val now = android.os.SystemClock.uptimeMillis()
            if (now - lastToggle < 600) return
            lastToggle = now
            if (panelWindow != null) closePanel() else openPanel()
        }
    }

    // ---------------- double-tap the front camera ----------------
    private var cutoutView: View? = null

    /** Area around the front camera hole (top center if the cutout is unknown). */
    private fun cutoutRect(): android.graphics.Rect {
        val pad = dp(14f)
        val r = try {
            wm.currentWindowMetrics.windowInsets.displayCutout?.boundingRects?.firstOrNull()
        } catch (e: Exception) { null }
        val dm = resources.displayMetrics
        val base = r ?: android.graphics.Rect(dm.widthPixels / 2 - dp(24f), 0, dm.widthPixels / 2 + dp(24f), dp(36f))
        return android.graphics.Rect(base.left - pad, maxOf(0, base.top - pad), base.right + pad, base.bottom + pad)
    }

    private fun cutoutParams(type: Int): WindowManager.LayoutParams {
        val r = cutoutRect()
        return WindowManager.LayoutParams(
            r.width(), r.height(), type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = r.left; y = r.top
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addCutoutTap() {
        val v = View(this)
        val detector = android.view.GestureDetector(this, object : android.view.GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onDoubleTap(e: MotionEvent): Boolean {
                // never over the lock screen (clipboard history is private)
                val km = getSystemService(android.app.KeyguardManager::class.java)
                if (km.isKeyguardLocked) return true
                if (panelWindow != null) closePanel() else openPanel()
                v.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                return true
            }
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                // a swipe down from the camera still opens the notification shade
                if (e1 != null && e2.rawY - e1.rawY > dp(20f)) {
                    try {
                        val sb = getSystemService("statusbar")
                        sb.javaClass.getMethod("expandNotificationsPanel").invoke(sb)
                    } catch (t: Throwable) {}
                }
                return true
            }
        })
        v.setOnTouchListener { _, e -> detector.onTouchEvent(e) }
        // TYPE_SECURE_SYSTEM_OVERLAY (2015) sits above the status bar; fall back to a normal overlay.
        for (type in intArrayOf(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)) {
            try {
                wm.addView(v, cutoutParams(type)); cutoutView = v; cutoutType = type; return
            } catch (e: Exception) {}
        }
    }

    private var cutoutType = 0

    private fun moveCutoutTap() {
        val v = cutoutView ?: return
        try { wm.updateViewLayout(v, cutoutParams(cutoutType)) } catch (e: Exception) {}
    }

    // ---------------- game mode ----------------
    private lateinit var game: GameState
    private var inGame = false
    private var gameHandle: View? = null
    private var gameWindow: View? = null

    private fun topPackage(): String? = try {
        @Suppress("DEPRECATION")
        getSystemService(android.app.ActivityManager::class.java)
            .getRunningTasks(1).firstOrNull()?.topActivity?.packageName
    } catch (e: Exception) {
        null
    }

    private val gamePoll = object : Runnable {
        override fun run() {
            val pm = getSystemService(android.os.PowerManager::class.java)
            if (pm.isInteractive) {
                val top = topPackage()
                val g = GameState.isGame(this@BarService, top)
                if (g && !inGame) {
                    inGame = true
                    game.enterGame()
                    addGameHandle()
                } else if (!g && inGame && top != null) {
                    inGame = false
                    game.leaveGame()
                    gameHandle?.let { try { wm.removeView(it) } catch (e: Exception) {} }
                    gameHandle = null
                    closeGameMenu()
                }
            }
            handler.postDelayed(this, 1500)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addGameHandle() {
        if (gameHandle != null) return
        val v = object : View(this) {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ui.GOLD; alpha = 110 }
            override fun onDraw(c: Canvas) {
                val w = dp(3f).toFloat()
                c.drawRoundRect(dp(2f).toFloat(), dp(10f).toFloat(), dp(2f) + w,
                    height - dp(10f).toFloat(), w, w, p)
            }
        }
        var downX = 0f
        var fired = false
        v.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; fired = false }
                MotionEvent.ACTION_MOVE -> if (!fired && e.rawX - downX > dp(24f)) {
                    fired = true; openGameMenu()
                }
            }
            true
        }
        val lp = overlayParams(dp(16f), dp(120f), WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS).apply {
            gravity = Gravity.TOP or Gravity.START
            y = dp(24f)
        }
        try { wm.addView(v, lp); gameHandle = v } catch (e: Exception) {}
    }

    private fun openGameMenu() {
        if (gameWindow != null) return
        val dm = resources.displayMetrics
        val root = FrameLayout(this)
        val maxH = (dm.heightPixels * 0.92f).toInt()
        val content = object : FrameLayout(this) {
            override fun onMeasure(w: Int, h: Int) {
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST))
            }
        }
        content.addView(GameMenu(this, game) { closeGameMenu() }.build())
        val width = minOf(dp(380f), (dm.widthPixels * 0.92f).toInt())
        root.addView(content, FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            marginStart = dp(12f)
        })
        root.setOnClickListener { closeGameMenu() }
        content.isClickable = true
        val lp = overlayParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.FLAG_DIM_BEHIND or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        ).apply { dimAmount = 0.3f }
        try { wm.addView(root, lp) } catch (e: Exception) { return }
        gameWindow = root
        content.translationX = -width.toFloat()
        content.animate().translationX(0f).setDuration(260).setInterpolator(DecelerateInterpolator(2f)).start()
    }

    private fun closeGameMenu() {
        val w = gameWindow ?: return
        gameWindow = null
        val content = (w as FrameLayout).getChildAt(0)
        content.animate().translationX(-content.width.toFloat()).setDuration(200).withEndAction {
            try { wm.removeView(w) } catch (e: Exception) {}
        }.start()
    }

    companion object {
        const val ACTION_HOME = "org.minim.bar.HOME"
        const val ACTION_TOGGLE = "org.minim.bar.TOGGLE"
    }

    private val homeReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            setHomeVisible(i.getBooleanExtra("visible", false))
        }
    }

    /** MiniM Bar only works on the home screen: show the edge handle there only. */
    private fun setHomeVisible(visible: Boolean) {
        handler.removeCallbacksAndMessages(HANDLE_TOKEN)
        if (visible) {
            if (handle == null) addHandle()
        } else {
            handle?.let { try { wm.removeView(it) } catch (e: Exception) {} }
            handle = null
            closePanel()
        }
    }

    private val HANDLE_TOKEN = Any()

    /** At start-up: is the default home app in front? */
    private fun homeIsShowing(): Boolean = try {
        val home = packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
        @Suppress("DEPRECATION")
        val top = getSystemService(android.app.ActivityManager::class.java)
            .getRunningTasks(1).firstOrNull()?.topActivity?.packageName
        home != null && home == top
    } catch (e: Exception) {
        false
    }

    override fun onDestroy() {
        try { unregisterReceiver(btReceiver) } catch (e: Exception) {}
        try { unregisterReceiver(homeReceiver) } catch (e: Exception) {}
        try { unregisterReceiver(toggleReceiver) } catch (e: Exception) {}
        handler.removeCallbacks(gamePoll)
        cutoutView?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        if (::game.isInitialized) game.leaveGame()
        handle?.let { try { wm.removeView(it) } catch (e: Exception) {} }
        super.onDestroy()
    }

    private fun overlayParams(w: Int, h: Int, extraFlags: Int = 0) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or extraFlags,
        PixelFormat.TRANSLUCENT,
    )

    // ---------------- edge handle ----------------
    @SuppressLint("ClickableViewAccessibility")
    private fun addHandle() {
        val v = object : View(this) {
            private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Ui.GOLD; alpha = 90 }
            override fun onDraw(c: Canvas) {
                val w = dp(3f).toFloat()
                c.drawRoundRect(width - w - dp(2f), dp(10f).toFloat(), width - dp(2f).toFloat(),
                    height - dp(10f).toFloat(), w, w, p)
            }
        }
        var downX = 0f
        var fired = false
        v.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; fired = false }
                MotionEvent.ACTION_MOVE -> if (!fired && downX - e.rawX > dp(24f)) {
                    fired = true; openPanel()
                }
            }
            true
        }
        val lp = overlayParams(dp(16f), dp(200f)).apply {
            gravity = Gravity.TOP or Gravity.END
            y = (resources.displayMetrics.heightPixels * 0.16f).toInt()
        }
        try {
            wm.addView(v, lp); handle = v
        } catch (e: Exception) {
            // overlay not allowed yet: retry a bit later (cancelled if we leave home)
            handler.postDelayed({ if (handle == null) addHandle() }, HANDLE_TOKEN, 5000)
        }
    }

    // ---------------- MiniM Bar ----------------
    private fun openPanel() {
        if (panelWindow != null) return
        val root = FrameLayout(this)
        // which app is in front (null on the home screen / for ourselves)
        val home = try {
            packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
                ?.activityInfo?.packageName
        } catch (e: Exception) { null }
        val top = topPackage()?.takeIf { it != home && it != packageName && it != "com.android.systemui" }
        val panel = BarPanel(this, top) { closePanel() }
        val maxH = (resources.displayMetrics.heightPixels * 0.78f).toInt()
        val content = object : FrameLayout(this) {
            override fun onMeasure(w: Int, h: Int) {
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST))
            }
        }
        content.addView(panel.build())
        root.addView(content, FrameLayout.LayoutParams(dp(300f), FrameLayout.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            marginEnd = dp(10f)
        })
        root.setOnClickListener { closePanel() }
        content.isClickable = true // taps inside don't close
        val lp = overlayParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.FLAG_DIM_BEHIND or WindowManager.LayoutParams.FLAG_BLUR_BEHIND,
        ).apply {
            dimAmount = 0.25f
            blurBehindRadius = dp(18f)
        }
        try {
            wm.addView(root, lp)
        } catch (e: Exception) {
            return
        }
        panelWindow = root
        content.translationX = dp(320f).toFloat()
        content.animate().translationX(0f).setDuration(280).setInterpolator(DecelerateInterpolator(2f)).start()
        // swipe right on the panel closes it
        var downX = 0f
        content.setOnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> downX = e.rawX
                MotionEvent.ACTION_MOVE -> if (e.rawX - downX > dp(60f)) closePanel()
            }
            false
        }
    }

    private fun closePanel() {
        val w = panelWindow ?: return
        panelWindow = null
        val content = (w as FrameLayout).getChildAt(0)
        content.animate().translationX(dp(320f).toFloat()).setDuration(220).withEndAction {
            try { wm.removeView(w) } catch (e: Exception) {}
        }.start()
    }

    // ---------------- clipboard history ----------------
    private fun listenClipboard() {
        val cm = getSystemService(ClipboardManager::class.java) ?: return
        cm.addPrimaryClipChangedListener {
            try {
                val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
                    ?.coerceToText(this)?.toString()?.trim()
                if (!t.isNullOrEmpty()) {
                    BarPanel.clipHistory.remove(t)
                    BarPanel.clipHistory.add(0, t)
                    while (BarPanel.clipHistory.size > 20) BarPanel.clipHistory.removeAt(BarPanel.clipHistory.size - 1)
                }
            } catch (e: Exception) {
            }
        }
    }

    // ---------------- earbud effect ----------------
    private val btReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            @Suppress("DEPRECATION")
            val dev = i.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
            val name = try { dev.name } catch (e: SecurityException) { null }
            val info = EarDevices.find(dev, name) ?: return
            val now = System.currentTimeMillis()
            if (now - (lastEffect[dev.address] ?: 0L) < 15000) return
            lastEffect[dev.address] = now
            showEar(dev, info)
        }
    }

    private fun showEar(dev: BluetoothDevice, info: EarDevices.Dev) {
        earWindow?.close()
        val line = EarEffectView.load(this, info.asset, "line") ?: return
        val photo = EarEffectView.load(this, info.asset, "photo") ?: return
        var view: EarEffectView? = null
        val v = EarEffectView(this, info.title, line, photo, EarDevices.battery(dev, info)) {
            view?.let { try { wm.removeView(it) } catch (e: Exception) {} }
            if (earWindow === view) earWindow = null
        }
        view = v
        val lp = overlayParams(v.cardW.toInt(), v.totalH.toInt()).apply { gravity = Gravity.CENTER }
        try { wm.addView(v, lp) } catch (e: Exception) { return }
        earWindow = v
        v.start()
        // battery values often arrive a moment after connecting
        for (k in 1..8) handler.postDelayed({
            val b = EarDevices.battery(dev, info)
            if (b.isNotEmpty() && b != v.battery) { v.battery = b; v.invalidate() }
        }, k * 1000L)
        handler.postDelayed({ v.close() }, 12000)
    }

    // ---------------- dark/light switch animation ----------------
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handler.postDelayed({ updateLandscapeTap() }, 300) // rotation moves the camera hole
        val night = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (night != lastNight) {
            val wasDark = lastNight == Configuration.UI_MODE_NIGHT_YES
            lastNight = night
            playModeSwitch(if (wasDark) 0xFF121214.toInt() else 0xFFE6E6E8.toInt())
        }
    }

    /** Old background color shrinks away through an expanding gold ring. */
    private fun playModeSwitch(oldColor: Int) {
        val dm = resources.displayMetrics
        val maxR = hypot(dm.widthPixels.toFloat(), dm.heightPixels.toFloat()) / 2f + dp(40f)
        var r = 0f
        val v = object : View(this) {
            private val bg = Paint().apply { color = oldColor }
            private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; color = Ui.GOLD; strokeWidth = dp(3f).toFloat()
            }
            private val p = Path()
            override fun onDraw(c: Canvas) {
                val cx = width / 2f; val cy = height / 2f
                p.reset()
                p.fillType = Path.FillType.EVEN_ODD
                p.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
                p.addCircle(cx, cy, r, Path.Direction.CW)
                c.drawPath(p, bg)
                ring.alpha = (255 * (1f - r / maxR)).toInt().coerceIn(0, 255)
                c.drawCircle(cx, cy, r, ring)
            }
        }
        val lp = overlayParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        )
        try { wm.addView(v, lp) } catch (e: Exception) { return }
        ValueAnimator.ofFloat(0f, maxR).apply {
            duration = 650
            interpolator = DecelerateInterpolator(1.6f)
            addUpdateListener { r = it.animatedValue as Float; v.invalidate() }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: android.animation.Animator) {
                    try { wm.removeView(v) } catch (e: Exception) {}
                }
            })
            start()
        }
    }
}
