#!/bin/bash
# MiniM OS 1.2 part 2: icons, MiniM widget tab, bundled Google apps,
# shutter sound for MCC 441, release notes, version 1.2.0.
set -e
L=~/android/lineage
HERE="$(cd "$(dirname "$0")" && pwd)"
LA=$L/packages/apps/Launcher3
UI=$L/frameworks/libs/systemui/iconloaderlib/src/com/android/launcher3/icons/BaseIconFactory.kt
DI=$L/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo
MK=$L/vendor/minim/minim.mk
for f in "$LA/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt" "$UI" "$DI/actions/DeviceInfoActionButtons.kt" "$MK"; do
  [ -f "$f" ] || { echo "!! 見つからない: $f"; exit 1; }
done
[ -d /mnt/c/minim-gapps ] || echo "（C:\\minim-gapps がないので、Google アプリの自動インストールは入れません。公開版はこれで OK）"

# 0) バックアップ（ソースツリーの外）
B=~/minim-backup/1.2-part2; mkdir -p "$B"
cp "$LA/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt" "$B/"
cp "$LA/modules/widgetpicker/src/com/android/launcher3/widgetpicker/ui/fullcatalog/screens/landing/LandingScreenSinglePane.kt" "$B/"
cp "$UI" "$B/"; cp "$DI/actions/DeviceInfoActionButtons.kt" "$B/"; cp "$MK" "$B/"

# 1) アイコン（Launcher3）とテーマ色の除外（iconloaderlib）
python3 "$HERE/apply_icons.py"
cp -r "$HERE/launcher/res/." "$LA/res/"

# 2) ウィジェット画面の MiniM タブ
python3 "$HERE/apply_widget_tab.py"

# 3) 改善点ページ
cp "$HERE/DeviceInfoActionButtons.kt" "$DI/actions/DeviceInfoActionButtons.kt"

# 4) Googleアプリ（初回起動で自動インストール）
mkdir -p $L/vendor/minim/apps
rm -rf $L/vendor/minim/apps/MiniMSetup && cp -r "$HERE/MiniMSetup" $L/vendor/minim/apps/
G=$L/vendor/minim/prebuilt/minim-apps; rm -rf "$G"; mkdir -p "$G"
for d in $( [ -d /mnt/c/minim-gapps ] && ls -d /mnt/c/minim-gapps/*/ ); do
  p=$(basename "$d"); mkdir -p "$G/$p"
  for a in "$d"*.apk; do cp "$a" "$G/$p/$(basename "${a%.apk}").apkx"; done
done

# 5) シャッター音（MCC 441）
O=$L/vendor/minim/overlay/frameworks/base/core/res/res/values-mcc441
mkdir -p "$O" && cp "$HERE/overlay/values-mcc441/config.xml" "$O/"

# 6) minim.mk とバージョン 1.2.0
grep -q "MiniMSetup" "$MK" || cat >> "$MK" <<'MKEOF'

# MiniM OS 1.2: bundled Google apps (installed once on first boot as normal apps)
PRODUCT_PACKAGES += MiniMSetup
PRODUCT_COPY_FILES += $(call find-copy-subdir-files,*.apkx,vendor/minim/prebuilt/minim-apps,$(TARGET_COPY_OUT_PRODUCT)/etc/minim-apps)
MKEOF
sed -i 's/ro\.minim\.version=[0-9.]*/ro.minim.version=1.2.0/' "$MK"
[ -f ~/minim-sign.sh ] && sed -i 's/1\.1\.0/1.2.0/g' ~/minim-sign.sh

# 7) 保管用コピー
mkdir -p ~/minim-patches && rm -rf ~/minim-patches/1.2-part2 && cp -r "$HERE" ~/minim-patches/1.2-part2

echo "== 確認 =="
grep -c "MINIM_ICONS" "$LA/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt"
grep -c "isMiniMIcon" "$UI"
grep -c "MINIM_WIDGET_PACKAGES" "$LA/modules/widgetpicker/src/com/android/launcher3/widgetpicker/ui/fullcatalog/screens/landing/LandingScreenSinglePane.kt"
ls "$LA/res/drawable/" | grep -c minim_ic_
du -sh "$G"/*
grep -n "ro.minim.version\|MiniMSetup" "$MK"
grep -o "MiniM-OS-[0-9.]*-Tetris-signed.zip" ~/minim-sign.sh | head -1
find $L/packages/apps/Launcher3/res $L/packages/apps/Updater/app/src/main/res -name "*.orig" | head
echo "== 準備OK =="
