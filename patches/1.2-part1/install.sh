#!/bin/bash
# MiniM OS 1.2 test build 1: Updater easter egg + release notes button
# Only edits two existing .kt files (no new files) -> no Soong re-analysis.
set -e
L=~/android/lineage
DI=$L/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo
HERE="$(cd "$(dirname "$0")" && pwd)/files"
for f in "$DI/UpdaterCard.kt" "$DI/actions/DeviceInfoActionButtons.kt"; do
  [ -f "$f" ] || { echo "!! 見つからない: $f"; exit 1; }
done
# バックアップはソースツリーの外（解析が走らないように）
B=~/minim-backup/1.2-test1; mkdir -p "$B"
cp "$DI/UpdaterCard.kt" "$B/UpdaterCard.kt.before"
cp "$DI/actions/DeviceInfoActionButtons.kt" "$B/DeviceInfoActionButtons.kt.before"
cp "$HERE/UpdaterCard.kt" "$DI/UpdaterCard.kt"
cp "$HERE/DeviceInfoActionButtons.kt" "$DI/actions/DeviceInfoActionButtons.kt"
mkdir -p ~/minim-patches/1.2-test1 && cp "$HERE"/*.kt ~/minim-patches/1.2-test1/
echo "== 確認 =="
grep -c "EGG_TAPS" "$DI/UpdaterCard.kt"
grep -c "NOTES_VERSION" "$DI/actions/DeviceInfoActionButtons.kt"
find $L/packages/apps/Updater -name "*.orig" | head
echo "== 準備OK =="
