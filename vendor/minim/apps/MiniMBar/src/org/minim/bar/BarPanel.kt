package org.minim.bar

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

/**
 * Contents of MiniM Bar: music (only while Android shows media controls),
 * clipboard history, mini calculator, voice memo. The pencil button lets the
 * user choose which tools to show and their order.
 */
class BarPanel(
    private val c: Context,
    /** App in front when the bar was opened (null on the home screen). */
    private val appPkg: String? = null,
    private val onClose: () -> Unit,
) {

    companion object {
        const val MUSIC = "music"
        const val CLIP = "clip"
        const val CALC = "calc"
        const val MEMO = "memo"
        val ALL = listOf(MUSIC, CLIP, CALC, MEMO)
        val NAMES = mapOf(MUSIC to "音楽", CLIP to "コピー履歴", CALC to "電卓", MEMO to "ボイスメモ")
        private const val PREFS = "minim_bar"
        private const val KEY_ORDER = "order"
        private const val KEY_HIDDEN = "hidden"

        /** Calculator opened/closed (kept while the phone is on). */
        var calcOpen = false

        /** Clipboard history kept by the service (newest first). */
        val clipHistory = ArrayList<String>()
    }

    private val prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun dp(v: Float) = Ui.dp(c, v)

    private fun order(): MutableList<String> {
        val saved = prefs.getString(KEY_ORDER, null)?.split(",")?.filter { it in ALL } ?: emptyList()
        return (saved + ALL.filter { it !in saved }).toMutableList()
    }

    private fun hidden(): MutableSet<String> =
        prefs.getString(KEY_HIDDEN, "")!!.split(",").filter { it in ALL }.toMutableSet()

    private fun save(order: List<String>, hidden: Set<String>) {
        prefs.edit().putString(KEY_ORDER, order.joinToString(","))
            .putString(KEY_HIDDEN, hidden.joinToString(",")).apply()
    }

    val root: FrameLayout = FrameLayout(c)
    private var editing = false

    fun build(): View {
        render()
        return root
    }

    private fun render() {
        root.removeAllViews()
        root.background = Ui.glass(c)
        root.setPadding(dp(14f), dp(14f), dp(14f), dp(14f))

        val scroll = ScrollView(c).apply { isVerticalScrollBarEnabled = false }
        val list = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(48f)
        })

        list.addView(Ui.label(c, if (editing) "MiniM Bar を編集" else "MiniM Bar", 13f).apply {
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(2f), 0, 0, dp(8f))
        })

        if (editing) buildEditor(list) else {
            val h = hidden()
            for (id in order()) {
                if (id in h) continue
                val v = when (id) {
                    MUSIC -> MusicCard.build(c) { render() }
                    CLIP -> buildClip()
                    CALC -> buildCalc()
                    MEMO -> buildMemo()
                    else -> null
                } ?: continue
                list.addView(v, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(10f)
                })
            }
            appPkg?.let { list.addView(buildGameToggle(it)) }
        }

        // Pencil (edit) button, bottom right.
        val pencil = TextView(c).apply {
            text = if (editing) "✓" else "✎"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Ui.GOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF121214.toInt())
                setStroke(dp(1f), Ui.GOLD)
            }
            contentDescription = if (editing) "完了" else "編集"
            setOnClickListener {
                editing = !editing
                render()
            }
        }
        root.addView(pencil, FrameLayout.LayoutParams(dp(38f), dp(38f)).apply {
            gravity = Gravity.BOTTOM or Gravity.END
        })
    }

    // ---------- "use the game menu in this app" ----------
    private fun buildGameToggle(pkg: String): View {
        val name = try {
            c.packageManager.getApplicationLabel(c.packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) { pkg }
        val on = GameState.isGame(c, pkg)
        return LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Ui.card(c)
            setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
            addView(TextView(c).apply {
                text = if (on) "●" else "○"; textSize = 14f
                setTextColor(if (on) Ui.GOLD else Ui.GRAY)
            })
            addView(Ui.label(c, "「$name」でゲームメニューを使う", 13f, if (on) Ui.WHITE else Ui.GRAY).apply {
                setPadding(dp(10f), 0, 0, 0)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            setOnClickListener {
                GameState.setManual(c, pkg, !on)
                Toast.makeText(c, if (!on) "ゲームメニューを使えるようにしました" else "ゲームメニューを使わないようにしました",
                    Toast.LENGTH_SHORT).show()
                render()
            }
        }
    }

    // ---------- editor ----------
    private fun buildEditor(list: LinearLayout) {
        val order = order()
        val hidden = hidden()
        list.addView(Ui.label(c, "表示するものと順番を選べます", 11f, Ui.GRAY).apply {
            setPadding(dp(2f), 0, 0, dp(8f))
        })
        order.forEachIndexed { i, id ->
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = Ui.card(c)
                setPadding(dp(10f), dp(8f), dp(6f), dp(8f))
            }
            val on = id !in hidden
            val check = TextView(c).apply {
                text = if (on) "●" else "○"
                textSize = 14f
                setTextColor(if (on) Ui.GOLD else Ui.GRAY)
            }
            val name = Ui.label(c, NAMES[id] ?: id, 14f, if (on) Ui.WHITE else Ui.GRAY).apply {
                setPadding(dp(10f), 0, 0, 0)
            }
            row.addView(check)
            row.addView(name, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.setOnClickListener {
                if (on) hidden.add(id) else hidden.remove(id)
                save(order, hidden); render()
            }
            fun arrow(t: String, enabled: Boolean, move: Int) = TextView(c).apply {
                text = t
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(if (enabled) Ui.WHITE else 0x33FFFFFF)
                setPadding(dp(8f), dp(2f), dp(8f), dp(2f))
                if (enabled) setOnClickListener {
                    val j = i + move
                    order[i] = order[j].also { order[j] = order[i] }
                    save(order, hidden); render()
                }
            }
            row.addView(arrow("▲", i > 0, -1))
            row.addView(arrow("▼", i < order.size - 1, 1))
            list.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6f)
            })
        }
        list.addView(Ui.label(c, "音楽は、曲を流しているときだけ表示されます", 11f, Ui.GRAY).apply {
            setPadding(dp(2f), dp(4f), 0, 0)
        })
    }

    // ---------- clipboard ----------
    private fun buildClip(): View {
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.card(c)
            setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
        }
        box.addView(Ui.label(c, "コピー履歴", 12f))
        if (clipHistory.isEmpty()) {
            box.addView(Ui.label(c, "まだありません", 12f, Ui.GRAY).apply { setPadding(0, dp(4f), 0, 0) })
        }
        for (t in clipHistory.take(5)) {
            box.addView(Ui.label(c, t.replace('\n', ' '), 13f, Ui.WHITE).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(6f), 0, dp(2f))
                setOnClickListener {
                    val cm = c.getSystemService(ClipboardManager::class.java)
                    cm.setPrimaryClip(ClipData.newPlainText("MiniM", t))
                    Toast.makeText(c, "コピーしました", Toast.LENGTH_SHORT).show()
                }
            })
        }
        return box
    }

    // ---------- calculator ----------
    private var calcExpr = ""

    private fun buildCalc(): View {
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.card(c)
            setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
        }
        val header = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener { calcOpen = !calcOpen; render() }
        }
        header.addView(Ui.label(c, "電卓", 12f), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(Ui.label(c, if (calcOpen) "閉じる" else (Calc.eval(calcExpr)?.let { "= " + Calc.format(it) } ?: "開く"), 12f, Ui.GRAY))
        box.addView(header, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(28f)))
        if (!calcOpen) return box
        val display = TextView(c).apply {
            textSize = 20f
            setTextColor(Ui.WHITE)
            gravity = Gravity.END
            maxLines = 1
            text = calcExpr.ifEmpty { "0" }
        }
        val result = Ui.label(c, "", 12f).apply { gravity = Gravity.END }
        box.addView(display, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        box.addView(result, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        fun update() {
            display.text = calcExpr.ifEmpty { "0" }
            result.text = Calc.eval(calcExpr)?.let { "= " + Calc.format(it) } ?: ""
        }
        update()
        val keys = listOf(
            listOf("C", "⌫", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "−"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "(", "="),
        )
        for (row in keys) {
            val r = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in row) {
                r.addView(TextView(c).apply {
                    text = k
                    textSize = 15f
                    gravity = Gravity.CENTER
                    setTextColor(if (k in setOf("÷", "×", "−", "+", "=")) Ui.GOLD else Ui.WHITE)
                    setPadding(0, dp(7f), 0, dp(7f))
                    setOnClickListener {
                        calcExpr = when (k) {
                            "C" -> ""
                            "⌫" -> calcExpr.dropLast(1)
                            "=" -> Calc.eval(calcExpr)?.let { Calc.format(it) } ?: calcExpr
                            "(" -> calcExpr + (if (calcExpr.count { it == '(' } > calcExpr.count { it == ')' } &&
                                calcExpr.lastOrNull()?.let { it.isDigit() || it == ')' } == true) ")" else "(")
                            else -> calcExpr + k
                        }
                        update()
                    }
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            box.addView(r)
        }
        return box
    }

    // ---------- voice memo ----------
    private fun buildMemo(): View {
        val box = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = Ui.card(c)
            setPadding(dp(10f), dp(10f), dp(10f), dp(10f))
        }
        box.addView(TextView(c).apply {
            text = "●"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Ui.GOLD)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(1f), Ui.GOLD)
            }
        }, LinearLayout.LayoutParams(dp(34f), dp(34f)))
        box.addView(Ui.label(c, "ボイスメモ", 14f, Ui.WHITE).apply { setPadding(dp(10f), 0, 0, 0) })
        box.setOnClickListener {
            try {
                c.startActivity(Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                onClose()
            } catch (e: Exception) {
                Toast.makeText(c, "録音アプリが見つかりません", Toast.LENGTH_SHORT).show()
            }
        }
        return box
    }
}

/** Tiny calculator: + − × ÷ % and parentheses. */
object Calc {
    fun eval(src: String): Double? {
        if (src.isBlank()) return null
        val s = src.replace('×', '*').replace('÷', '/').replace('−', '-')
        var i = 0
        fun peek() = if (i < s.length) s[i] else '\u0000'
        lateinit var expr: () -> Double
        fun factor(): Double {
            if (peek() == '-') { i++; return -factor() }
            if (peek() == '(') {
                i++; val v = expr()
                if (peek() == ')') i++
                return v
            }
            val st = i
            while (peek().isDigit() || peek() == '.') i++
            if (st == i) throw IllegalArgumentException()
            var v = s.substring(st, i).toDouble()
            if (peek() == '%') { i++; v /= 100 }
            return v
        }
        fun term(): Double {
            var v = factor()
            while (peek() == '*' || peek() == '/') {
                val op = s[i++]; val r = factor()
                v = if (op == '*') v * r else v / r
            }
            return v
        }
        expr = {
            var v = term()
            while (peek() == '+' || peek() == '-') {
                val op = s[i++]; val r = term()
                v = if (op == '+') v + r else v - r
            }
            v
        }
        return try {
            val v = expr()
            if (i != s.length || v.isNaN() || v.isInfinite()) null else v
        } catch (e: Exception) {
            null
        }
    }

    fun format(v: Double): String =
        if (v == Math.floor(v) && Math.abs(v) < 1e15) v.toLong().toString()
        else String.format("%.8f", v).trimEnd('0').trimEnd('.')
}
