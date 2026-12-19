#!/bin/bash
# MiniM OS 1.2 part 3: camera redesign + zoom dial, MiniM lock-screen clock fonts,
# static MiniM clock/calendar icons, icon corner fix, updater card layout fix,
# 120Hz default, final release notes.
set -e
L=~/android/lineage
HERE="$(cd "$(dirname "$0")" && pwd)"
LA=$L/packages/apps/Launcher3
AP=$L/packages/apps/Aperture/app/src/main
IP=$L/frameworks/libs/systemui/iconloaderlib/src/com/android/launcher3/icons/IconProvider.java
CK=$L/frameworks/base/packages/SystemUI/customization
DI=$L/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo
for f in "$LA/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt" "$IP" \
         "$CK/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt" \
         "$AP/java/org/lineageos/aperture/CameraActivity.kt" \
         "$DI/UpdaterCard.kt" "$DI/actions/DeviceInfoActionButtons.kt"; do
  [ -f "$f" ] || { echo "!! 見つからない: $f"; exit 1; }
done
grep -q MINIM_ICONS "$LA/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt" || { echo "!! part2 が入っていない"; exit 1; }

# 0) バックアップ
B=~/minim-backup/1.2-part3; mkdir -p "$B"
cp "$LA/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt" "$IP" \
   "$CK/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt" \
   "$AP/java/org/lineageos/aperture/CameraActivity.kt" \
   "$AP/java/org/lineageos/aperture/ui/views/LensSelectorLayout.kt" \
   "$AP/res/layout/activity_camera.xml" "$AP/res/layout/lens_selector_button.xml" "$AP/res/values/colors.xml" \
   "$AP/res/drawable/lens_selector_button_background.xml" "$AP/res/drawable/camera_focus_circle.xml" \
   "$DI/UpdaterCard.kt" "$DI/actions/DeviceInfoActionButtons.kt" "$B/" 2>/dev/null || true

# 1) アイコン：角の修正、時計とカレンダーも MiniM アイコンに
cp -r "$HERE/launcher/res/." "$LA/res/"
python3 "$HERE/apply_static_icons.py"

# 2) カメラ
python3 "$HERE/apply_aperture.py"

# 3) ロック画面の時計フォント
mkdir -p "$CK/res/font" && cp "$HERE"/clock/font/* "$CK/res/font/"
python3 "$HERE/apply_clock_fonts.py"

# 4) アップデート画面（日付のずれ）と新機能ページ
cp "$HERE/files/UpdaterCard.kt" "$DI/UpdaterCard.kt"
cp "$HERE/files/DeviceInfoActionButtons.kt" "$DI/actions/DeviceInfoActionButtons.kt"

# 5) 120Hz
O=$L/vendor/minim/overlay/frameworks/base/core/res/res/values
mkdir -p "$O" && cp "$HERE/overlay/values/minim_refresh.xml" "$O/"

# 6) 保管用コピー
mkdir -p ~/minim-patches && rm -rf ~/minim-patches/1.2-part3 && cp -r "$HERE" ~/minim-patches/1.2-part3

echo "== 確認 =="
grep -c "minimSkipDynamicIcon" "$IP" "$LA/quickstep/src/com/android/launcher3/icons/LauncherIconProviderImpl.kt"
grep -c "MINIM_CLOCKS" "$CK/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt"
ls "$CK/res/font"
grep -c "MiniM zoom dial" "$AP/java/org/lineageos/aperture/CameraActivity.kt"
ls "$AP/java/org/lineageos/aperture/ui/views/ZoomDialView.kt" "$AP/res/font/minim_zendots.ttf"
grep -c "Row 2" "$DI/UpdaterCard.kt"
echo "== 準備OK =="
