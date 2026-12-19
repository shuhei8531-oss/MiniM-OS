#!/usr/bin/env python3
# MiniM 1.3.1 release notes
import os
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
p = f"{L}/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo/actions/DeviceInfoActionButtons.kt"
s = open(p).read()
if "インカメラのまわり" in s:
    print("notes already 1.3.1"); raise SystemExit
s = s.replace('private const val NOTES_VERSION = "1.3.0"', 'private const val NOTES_VERSION = "1.3.1"')
a = s.index("private val NOTES = listOf(") + len("private val NOTES = listOf(\n")
s = s[:a] + '''    "インカメラのまわりをダブルタップすると、どのアプリからでもMiniM Barを開けるようになりました",
    "アプリの上でMiniM Barを開くと、そのアプリでゲームメニューを使うかどうかを選べるようになりました",
''' + s[a:]
open(p, "w").write(s)
print("notes -> 1.3.1")
