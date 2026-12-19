#!/usr/bin/env python3
# MiniM 1.2 part3: add MiniM font clock faces to the lock-screen clock picker.
import os
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
p = f"{L}/frameworks/base/packages/SystemUI/customization/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt"
s = open(p).read()
if "MINIM_CLOCKS" in s:
    print("already patched"); raise SystemExit
def rep(old, new):
    global s
    assert s.count(old) == 1, "not found: " + old[:60]
    s = s.replace(old, new)

rep("""            ClockMetadata(FLEX_CLOCK_ID, isDeprecated = true, replacementTarget = DEFAULT_CLOCK_ID),
        )
    }""", """            ClockMetadata(FLEX_CLOCK_ID, isDeprecated = true, replacementTarget = DEFAULT_CLOCK_ID),
        ) + MINIM_CLOCKS.keys.map { ClockMetadata(it) }
    }""")

rep("""        val typefaceCache =
            TypefaceCache<Unit>(buffers.infraMessageBuffer, NUM_CLOCK_FONT_ANIMATION_STEPS) {
                FLEX_TYPEFACE
            }""", """        val minimTypeface = minimTypeface(settings.clockId)
        val typefaceCache =
            TypefaceCache<Unit>(buffers.infraMessageBuffer, NUM_CLOCK_FONT_ANIMATION_STEPS) {
                minimTypeface ?: FLEX_TYPEFACE
            }""")

rep("""        val fontAxes = getDefaultAxes(settings).merge(settings.axes)
        return ClockPickerConfig(""", """        val fontAxes = getDefaultAxes(settings).merge(settings.axes)
        MINIM_CLOCKS[settings.clockId]?.let { (name, _) ->
            // MiniM font clocks: fixed fonts, so no axis presets.
            return ClockPickerConfig(
                settings.clockId!!,
                name,
                name,
                resources.getDrawable(R.drawable.clock_default_thumbnail, null),
                isReactiveToTone = true,
            )
        }
        return ClockPickerConfig(""")

rep("""    companion object {
        // 750ms""", """    private fun minimTypeface(clockId: String?): Typeface? {
        val res = MINIM_CLOCKS[clockId]?.second ?: return null
        return try {
            resources.getFont(res)
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        /** MiniM: extra lock-screen clock faces (id -> name, font). */
        val MINIM_CLOCKS: Map<String, Pair<String, Int>> = linkedMapOf(
            "MINIM_ZENDOTS" to ("MiniM Zen Dots" to R.font.minim_clock_zendots),
            "MINIM_VIDAE_FAWN" to ("MiniM Vidae" to R.font.minim_clock_vidae_fawn),
        )

        // 750ms""")
open(p, "w").write(s)
print("DefaultClockProvider.kt patched")
