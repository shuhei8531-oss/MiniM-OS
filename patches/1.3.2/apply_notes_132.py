#!/usr/bin/env python3
# MiniM 1.3.2 release notes
import os
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
p = f"{L}/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo/actions/DeviceInfoActionButtons.kt"
s = open(p).read()
if "横向きの画面" in s:
    print("notes already 1.3.2"); raise SystemExit
import re
s = re.sub(r'private const val NOTES_VERSION = "[0-9.]+"', 'private const val NOTES_VERSION = "1.3.2"', s)
a = s.index("private val NOTES = listOf(") + len("private val NOTES = listOf(\n")
s = s[:a] + '''    "横向きの画面でも、インカメラのまわりをダブルタップするとMiniM Barを開けるようになりました",
    "MiniM Barの電卓は、ふだんはたたんでおき、タップすると開くようになりました",
    "音楽の再生・一時停止などのボタンを、MiniMのデザインに合わせました",
''' + s[a:]
open(p, "w").write(s)
print("notes -> 1.3.2")
