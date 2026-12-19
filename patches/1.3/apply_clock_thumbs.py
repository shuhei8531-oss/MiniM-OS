#!/usr/bin/env python3
# MiniM 1.3: clock picker thumbnails drawn in each MiniM font ("09/30").
import os
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
p = f"{L}/frameworks/base/packages/SystemUI/customization/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt"
s = open(p).read()
assert "MINIM_CLOCKS" in s, "part3 clock patch missing"
if "minimThumbnail" in s:
    print("already patched"); raise SystemExit
old = "                resources.getDrawable(R.drawable.clock_default_thumbnail, null),\n                isReactiveToTone = true,\n            )\n        }"
assert s.count(old) == 1, "thumbnail line not found"
s = s.replace(old, "                minimThumbnail(settings.clockId),\n                isReactiveToTone = true,\n            )\n        }")
anchor = "    private fun minimTypeface(clockId: String?): Typeface? {"
s = s.replace(anchor, '''    /** MiniM: picker thumbnail showing "09 / 30" in the clock's own font. */
    private fun minimThumbnail(clockId: String?): android.graphics.drawable.Drawable {
        val tf = minimTypeface(clockId) ?: return resources.getDrawable(R.drawable.clock_default_thumbnail, null)
        return object : android.graphics.drawable.Drawable() {
            private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                typeface = tf
                color = android.graphics.Color.WHITE
                textAlign = android.graphics.Paint.Align.CENTER
            }
            override fun draw(canvas: android.graphics.Canvas) {
                val b = bounds
                paint.textSize = b.height() * 0.36f
                val fm = paint.fontMetrics
                val lineH = fm.descent - fm.ascent
                val top = b.exactCenterY() - lineH
                canvas.drawText("09", b.exactCenterX(), top - fm.ascent, paint)
                canvas.drawText("30", b.exactCenterX(), top + lineH - fm.ascent, paint)
            }
            override fun setAlpha(alpha: Int) { paint.alpha = alpha }
            override fun setColorFilter(cf: android.graphics.ColorFilter?) { paint.colorFilter = cf }
            @Deprecated("Deprecated in Java")
            override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
            override fun getIntrinsicWidth() = (resources.displayMetrics.density * 120).toInt()
            override fun getIntrinsicHeight() = (resources.displayMetrics.density * 120).toInt()
        }
    }

''' + anchor, 1)
open(p, "w").write(s)
print("clock thumbnails patched")
