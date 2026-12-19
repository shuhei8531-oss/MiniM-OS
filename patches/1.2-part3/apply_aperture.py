#!/usr/bin/env python3
# MiniM 1.2 part3: Aperture redesign (black/white + gold #E8C93A, zoom dial)
import os, re, shutil
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
HERE = os.path.dirname(os.path.abspath(__file__))
A = f"{L}/packages/apps/Aperture/app/src/main"
J = f"{A}/java/org/lineageos/aperture"

def patch(path, pairs, mark):
    s = open(path).read()
    if mark in s:
        print("skip (done):", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, f"{os.path.basename(path)}: not found: {old[:70]!r}"
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))

# --- files ---
shutil.copy(f"{HERE}/aperture/ZoomDialView.kt", f"{J}/ui/views/ZoomDialView.kt")
os.makedirs(f"{A}/res/font", exist_ok=True)
shutil.copy(f"{HERE}/clock/font/minim_clock_zendots.ttf", f"{A}/res/font/minim_zendots.ttf")
for sub in ("drawable", "color"):
    for f in os.listdir(f"{HERE}/aperture/res/{sub}"):
        shutil.copy(f"{HERE}/aperture/res/{sub}/{f}", f"{A}/res/{sub}/{f}")

# --- colors ---
patch(f"{A}/res/values/colors.xml",
      [('<color name="yellow">#E9B650</color>', '<color name="yellow">#E8C93A</color>\n    <!-- MiniM gold -->\n    <color name="minim_gold">#FFE8C93A</color>')],
      "minim_gold")

# --- lens button ---
patch(f"{A}/res/layout/lens_selector_button.xml",
      [('    android:backgroundTint="@color/lens_selector_button_background"\n', ''),
       ('android:textColor="@android:color/white"', 'android:textColor="@color/minim_lens_text"\n    android:fontFamily="@font/minim_zendots"'),
       ('android:textSize="10dp"', 'android:textSize="11dp"')],
      "minim_lens_text")

# --- layout: slider -> dial ---
lay = f"{A}/res/layout/activity_camera.xml"
s = open(lay).read()
if "ZoomDialView" not in s:
    m = re.search(r'    <org\.lineageos\.aperture\.ui\.views\.HorizontalSlider\n        android:id="@\+id/zoomLevel".*?/>\n', s, re.S)
    assert m, "zoomLevel slider not found"
    s = s[:m.start()] + '''    <org.lineageos.aperture.ui.views.ZoomDialView
        android:id="@+id/zoomLevel"
        android:layout_width="0dp"
        android:layout_height="110dp"
        android:visibility="gone"
        app:layout_constraintBottom_toBottomOf="@+id/viewFinder"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent" />
''' + s[m.end():]
    open(lay, "w").write(s); print("patched: activity_camera.xml")

# --- LensSelectorLayout: swipe on the buttons drives the dial ---
patch(f"{J}/ui/views/LensSelectorLayout.kt", [
    ("import android.view.LayoutInflater\n",
     "import android.view.LayoutInflater\nimport android.view.MotionEvent\nimport android.view.ViewConfiguration\n"),
    ("    var onResetZoomRatioCallback: () -> Unit = {}\n",
     """    var onResetZoomRatioCallback: () -> Unit = {}

    /** MiniM: horizontal swipe on the buttons -> zoom dial. phase 0=start 1=move 2=end */
    var onDialDrag: ((phase: Int, dx: Float) -> Unit)? = null
    private val minimTouchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var minimDownX = 0f
    private var minimLastX = 0f
    private var minimDialDragging = false

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                minimDownX = ev.rawX
                minimLastX = ev.rawX
                minimDialDragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                val cb = onDialDrag
                if (!minimDialDragging && cb != null &&
                    kotlin.math.abs(ev.rawX - minimDownX) > minimTouchSlop
                ) {
                    minimDialDragging = true
                    minimLastX = ev.rawX
                    parent?.requestDisallowInterceptTouchEvent(true)
                    cb(0, 0f)
                }
            }
        }
        return minimDialDragging
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!minimDialDragging) return super.onTouchEvent(ev)
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                onDialDrag?.invoke(1, ev.rawX - minimLastX)
                minimLastX = ev.rawX
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                onDialDrag?.invoke(2, 0f)
                minimDialDragging = false
            }
        }
        return true
    }
"""),
    ("LayoutParams(32.px, 32.px)", "LayoutParams(40.px, 40.px)"),
], "onDialDrag")

# --- CameraActivity ---
patch(f"{J}/CameraActivity.kt", [
    ("import android.graphics.Color\n",
     "import android.content.res.ColorStateList\nimport android.graphics.Color\n"),
    ("import org.lineageos.aperture.ui.views.HorizontalSlider\n",
     "import org.lineageos.aperture.ui.views.HorizontalSlider\nimport org.lineageos.aperture.ui.views.ZoomDialView\n"),
    ("findViewById<HorizontalSlider>(R.id.zoomLevel)", "findViewById<ZoomDialView>(R.id.zoomLevel)"),
    ("""                MSG_HIDE_ZOOM_SLIDER -> {
                    zoomLevel.isVisible = false
                }""",
     """                MSG_HIDE_ZOOM_SLIDER -> {
                    if (!zoomLevel.isUserDragging) {
                        zoomLevel.isVisible = false
                    }
                }"""),
    ("""        zoomLevel.onProgressChangedByUser = {
            viewModel.cameraController.setLinearZoom(it)
        }
        zoomLevel.textFormatter = {
            "%.1fx".format(viewModel.zoomState.value?.zoomRatio)
        }""",
     """        // MiniM zoom dial
        zoomLevel.onRatioChangedByUser = {
            viewModel.cameraController.setZoomRatio(it)
        }
        zoomLevel.onUserDragStateChanged = { dragging ->
            handler.removeMessages(MSG_HIDE_ZOOM_SLIDER)
            if (dragging) {
                zoomLevel.isVisible = true
            } else {
                handler.sendMessageDelayed(handler.obtainMessage(MSG_HIDE_ZOOM_SLIDER), 1500)
            }
        }
        lensSelectorLayout.onDialDrag = { phase, dx ->
            when (phase) {
                0 -> {
                    zoomLevel.isVisible = true
                    zoomLevel.beginDrag()
                }
                1 -> zoomLevel.dragBy(dx)
                else -> zoomLevel.endDrag()
            }
        }"""),
    ("                    zoomLevel.progress = it.linearZoom\n",
     "                    zoomLevel.setZoomState(it.zoomRatio, it.minZoomRatio, it.maxZoomRatio)\n"),
    ("""                        FlashMode.SCREEN -> R.drawable.ic_flash_screen
                    }
                )""",
     """                        FlashMode.SCREEN -> R.drawable.ic_flash_screen
                    }
                )
                // MiniM: gold when the flash is on
                flashButton.imageTintList = if (flashMode == FlashMode.OFF) {
                    getColorStateList(R.color.secondary_bar_button_icon)
                } else {
                    ColorStateList.valueOf(getColor(R.color.minim_gold))
                }"""),
    ("""                effectButton.setText(
                    when (photoEffect) {""",
     """                // MiniM: gold when an effect (e.g. HDR) is on
                effectButton.compoundDrawableTintList = if (photoEffect == ExtensionMode.NONE) {
                    getColorStateList(R.color.secondary_bar_button_icon)
                } else {
                    ColorStateList.valueOf(getColor(R.color.minim_gold))
                }
                effectButton.setText(
                    when (photoEffect) {"""),
], "MiniM zoom dial")
print("done")
