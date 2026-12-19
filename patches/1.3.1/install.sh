#!/bin/bash
# MiniM OS 1.3.1: double-tap the status bar around the front camera to open MiniM Bar (any app),
# choose per app whether to use the game menu. Changes MiniM Bar and two SystemUI files.
set -e
L=~/android/lineage
HERE="$(cd "$(dirname "$0")" && pwd)"
DI=$L/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo
MK=$L/vendor/minim/minim.mk
[ -d $L/vendor/minim/apps/MiniMBar ] || { echo "!! 1.3 が入っていない"; exit 1; }
B=~/minim-backup/1.3.1; mkdir -p "$B"
SH=$L/frameworks/base/packages/SystemUI/src/com/android/systemui/shade
cp -r $L/vendor/minim/apps/MiniMBar "$B/" && cp "$DI/actions/DeviceInfoActionButtons.kt" "$MK" "$SH/QQSGestureListener.kt" "$SH/NotificationPanelViewController.java" "$B/"

if [ -d "$HERE/panel" ]; then rm -rf $L/vendor/minim/apps/MiniMBar && cp -r "$HERE/panel" $L/vendor/minim/apps/MiniMBar; fi  # 公開リポジトリでは vendor/minim に最新版が入っている
python3 "$HERE/apply_systemui_dt.py"
python3 "$HERE/apply_notes_131.py"
sed -i 's/ro\.minim\.version=[0-9.]*/ro.minim.version=1.3.1/' "$MK"
[ -f ~/minim-sign.sh ] && sed -i 's/MiniM-OS-1\.3\.0/MiniM-OS-1.3.1/g' ~/minim-sign.sh || true

mkdir -p ~/minim-patches && rm -rf ~/minim-patches/1.3.1 && cp -r "$HERE" ~/minim-patches/1.3.1
echo "== 確認 =="
grep -c "ACTION_TOGGLE" $L/vendor/minim/apps/MiniMBar/src/org/minim/bar/BarService.kt
grep -c "org.minim.bar.TOGGLE" "$SH/QQSGestureListener.kt" "$SH/NotificationPanelViewController.java"
grep -n "ro.minim.version" "$MK"
grep -n 'NOTES_VERSION = ' "$DI/actions/DeviceInfoActionButtons.kt"
grep -o "MiniM-OS-[0-9.]*-Tetris-signed.zip" ~/minim-sign.sh | head -1
echo "== 準備OK =="
