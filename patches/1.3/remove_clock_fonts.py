#!/usr/bin/env python3
# MiniM 1.3: drop clock fonts that can't be redistributed (Pixel, Magnum, Charlie).
import os, glob
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
CK = f"{L}/frameworks/base/packages/SystemUI/customization"
p = f"{CK}/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt"
s = open(p).read()
for line in ['            "MINIM_PIXEL" to ("MiniM Pixel" to R.font.minim_clock_pixelcomputer),\n',
             '            "MINIM_MAGNUM" to ("MiniM Magnum" to R.font.minim_clock_magnum_ragnok),\n',
             '            "MINIM_CHARLIE" to ("MiniM Charlie" to R.font.minim_clock_charlie_kirk),\n']:
    s = s.replace(line, "")
open(p, "w").write(s)
for f in ("minim_clock_pixelcomputer.ttf", "minim_clock_magnum_ragnok.otf", "minim_clock_charlie_kirk.otf"):
    fp = f"{CK}/res/font/{f}"
    if os.path.exists(fp):
        os.remove(fp); print("removed", f)
left = [l.strip() for l in s.splitlines() if '"MINIM_' in l and " to (" in l]
print("clock faces left:", left)
assert not any(x in s for x in ("pixelcomputer", "magnum_ragnok", "charlie_kirk")), "reference left"
