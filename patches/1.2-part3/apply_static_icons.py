#!/usr/bin/env python3
# MiniM 1.2 part3: let MiniM icons replace the live clock / calendar icons.
import os, sys
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
ip = f"{L}/frameworks/libs/systemui/iconloaderlib/src/com/android/launcher3/icons/IconProvider.java"
kt = f"{L}/packages/apps/Launcher3/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt"

s = open(ip).read()
if "minimSkipDynamicIcon" not in s:
    old = "        if (mCalendar != null && mCalendar.getPackageName().equals(packageName)) {\n            icon = loadCalendarDrawable(iconDpi, td);"
    new = "        if (minimSkipDynamicIcon(packageName)) {\n            // MiniM: static MiniM icon replaces the live clock/calendar icon\n        } else if (mCalendar != null && mCalendar.getPackageName().equals(packageName)) {\n            icon = loadCalendarDrawable(iconDpi, td);"
    assert s.count(old) == 1, "IconProvider: target not found"
    s = s.replace(old, new)
    anchor = "    private Drawable getIcon(PackageItemInfo info, ApplicationInfo appInfo, int iconDpi) {"
    assert s.count(anchor) == 1
    s = s.replace(anchor, "    /** MiniM: return true to skip the live clock/calendar icon for this package. */\n    protected boolean minimSkipDynamicIcon(String packageName) {\n        return false;\n    }\n\n" + anchor)
    open(ip, "w").write(s)
    print("IconProvider.java patched")

k = open(kt).read()
if "minimSkipDynamicIcon" not in k:
    anchor = "    private fun minimIcon("
    assert k.count(anchor) == 1, "run part2 apply_icons.py first"
    k = k.replace(anchor, "    override fun minimSkipDynamicIcon(packageName: String?): Boolean =\n        packageName != null && MINIM_ICONS.containsKey(packageName)\n\n" + anchor)
    open(kt, "w").write(k)
    print("LauncherIconProviderImpl.kt patched")
# new icon images -> new cache key so the launcher redraws them
k = open(kt).read()
if '"minim1-$night"' in k:
    open(kt, "w").write(k.replace('"minim1-$night"', '"minim2-$night"'))
    print("icon cache key -> minim2")
print("done")
