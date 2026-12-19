#!/bin/bash
# MiniM OS 1.1.0: Updater design (Zen Dots + gold M + droid) + version bump
set -e
L=~/android/lineage
U=$L/packages/apps/Updater/app/src/main
DI=$U/java/org/lineageos/updater/deviceinfo
HERE="$(cd "$(dirname "$0")" && pwd)/files"

for f in "$DI/UpdaterCard.kt" "$DI/DeviceInfoBanner.kt" "$U/res/values/config.xml" "$L/vendor/minim/minim.mk"; do
  [ -f "$f" ] || { echo "!! 見つからない: $f"; exit 1; }
done

# 1) 元のファイルをバックアップ（初回だけ）
for f in "$DI/UpdaterCard.kt" "$DI/DeviceInfoBanner.kt" "$U/res/values/config.xml"; do
  [ -f "$f.orig" ] || cp "$f" "$f.orig"
done

# 2) MiniM版に差し替え
cp "$HERE/UpdaterCard.kt" "$HERE/DeviceInfoBanner.kt" "$DI/"
cp "$HERE/minim_mark.xml" "$HERE/minim_android_head.xml" "$U/res/drawable/"
mkdir -p "$U/res/font"
cp "$HERE/zen_dots.ttf" "$U/res/font/zen_dots.ttf"
sed -i 's|<color name="brand_primary">#[0-9A-Fa-f]*</color>|<color name="brand_primary">#000000</color>|' "$U/res/values/config.xml"
sed -i 's|<color name="on_brand_surface">#[0-9A-Fa-f]*</color>|<color name="on_brand_surface">#FFFFFF</color>|' "$U/res/values/config.xml"

# 3) repo sync で消えても戻せるように vendor/minim に保管（フォントのライセンスも一緒に）
P=$L/vendor/minim/patches/updater
mkdir -p "$P"
cp "$HERE"/* "$P/"
cp "$0" "$P/install-updater.sh" 2>/dev/null || true

# 4) バージョンを 1.1.0 に
sed -i 's/ro\.minim\.version=[0-9.]*/ro.minim.version=1.1.0/' "$L/vendor/minim/minim.mk"
for s in ~/minim-sign.sh /mnt/c/Users/shuhe/Downloads/minim-sign.sh; do
  [ -f "$s" ] && sed -i 's/1\.0\.1/1.1.0/g' "$s"
done

echo "== 確認 =="
grep -n "ro.minim.version" "$L/vendor/minim/minim.mk"
grep -n "brand_primary\|on_brand_surface" "$U/res/values/config.xml"
ls "$U/res/drawable/" | grep minim
ls -la "$U/res/font/zen_dots.ttf"
grep -c "minimVersion" "$DI/DeviceInfoBanner.kt"
grep -c "zen_dots" "$DI/UpdaterCard.kt"
grep -o "MiniM-OS-[0-9.]*-Tetris-signed.zip" ~/minim-sign.sh | head -1
ls "$L/vendor/minim/overlay/frameworks/base/core/res/res/" | tr '\n' ' '; echo
echo "== 準備OK =="
