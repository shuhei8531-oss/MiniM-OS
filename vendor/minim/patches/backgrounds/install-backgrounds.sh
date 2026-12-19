#!/bin/bash
# MiniM OS: add 4 black x gold wallpapers to the wallpaper list
set -e
B=~/android/lineage/packages/apps/Backgrounds
HERE="$(cd "$(dirname "$0")" && pwd)/files"
A=$B/res/values/arrays.xml
[ -f "$A" ] || { echo "!! 見つからない: $A"; exit 1; }
[ -f "$A.orig" ] || cp "$A" "$A.orig"
cp "$HERE"/*.jpg "$B/res/drawable-nodpi/"
for n in minim_gold_coil minim_gold_ribbon minim_gold_rings minim_gold_orbit; do
  grep -q "<item>$n</item>" "$A" || sed -i "s|<array name=\"partner_wallpapers\" translatable=\"false\">|&\n        <item>$n</item>|" "$A"
done
P=~/android/lineage/vendor/minim/patches/backgrounds
mkdir -p "$P"; cp -r "$HERE" "$P/"; cp "$0" "$P/install-backgrounds.sh" 2>/dev/null || true
echo "== 確認 =="
grep -n "minim_gold" "$A"
ls "$B/res/drawable-nodpi/" | grep minim_gold
echo "== 準備OK =="
