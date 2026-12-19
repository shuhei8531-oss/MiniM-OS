#!/bin/bash
# MiniM OS 1.1.0: home screen (bottom search bar, MiniM themed icons on by default)
set -e
L=~/android/lineage/packages/apps/Launcher3
HERE="$(cd "$(dirname "$0")" && pwd)/files"
LP=$L/src/com/android/launcher3/LauncherPrefs.kt
TP=$L/src/com/android/launcher3/graphics/theme/ThemePreference.kt
PX=$L/res/xml/launcher_preferences.xml
for f in "$LP" "$TP" "$PX"; do [ -f "$f" ] || { echo "!! 見つからない: $f"; exit 1; }; [ -f "$f.orig" ] || cp "$f" "$f.orig"; done

# 1) 検索バーを最初からドックの下（一番下）に
sed -i 's|SHOW_HOTSEAT_QSB = backedUpItem("pref_show_hotseat_qsb", false)|SHOW_HOTSEAT_QSB = backedUpItem("pref_show_hotseat_qsb", true)|' "$LP"
python3 - "$PX" <<'PY'
import sys,re
p=sys.argv[1]; s=open(p).read()
s=re.sub(r'(android:key="pref_show_hotseat_qsb"[^>]*?android:defaultValue=")false(")', r'\1true\2', s, flags=re.S)
open(p,'w').write(s)
PY

# 2) テーマアイコンを最初からオンに（自分でオフにしたらオフのまま）
sed -i 's|private val THEME_ID = backedUpItem(KEY_ICON_THEME, "")|private val THEME_ID = backedUpItem(KEY_ICON_THEME, "minim-default")|' "$TP"
grep -q 'MiniM OS: themed icons on by default' "$TP" || sed -i 's|        var currentValue = parsePrefValue(prefs.get(THEME_ID))|        // MiniM OS: themed icons on by default\n        val rawTheme = prefs.get(THEME_ID)\n        var currentValue = if (rawTheme == "minim-default") MONO_THEME_VALUE else parsePrefValue(rawTheme)|' "$TP"

# 3) テーマアイコンの色（ダーク＝黒×金、ライト＝白×茶、半透明）
mkdir -p "$L/res/values" "$L/res/values-night"
cp "$HERE/values/minim_icon_colors.xml" "$L/res/values/"
cp "$HERE/values-night/minim_icon_colors.xml" "$L/res/values-night/"

# 4) 保管
P=~/android/lineage/vendor/minim/patches/launcher
mkdir -p "$P"; cp -r "$HERE" "$P/"; cp "$0" "$P/install-launcher.sh" 2>/dev/null || true

echo "== 確認 =="
grep -n "pref_show_hotseat_qsb\", true" "$LP"
grep -n -A4 'pref_show_hotseat_qsb' "$PX" | grep defaultValue
grep -n "minim-default" "$TP"
ls "$L/res/values/minim_icon_colors.xml" "$L/res/values-night/minim_icon_colors.xml"
echo "== 準備OK =="
