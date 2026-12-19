#!/bin/bash
# MiniM OS 1.3: MiniM Bar, earbud effect, dark/light switch animation,
# clock picker thumbnails + clock font cleanup, notes, version 1.3.0.
set -e
L=~/android/lineage
HERE="$(cd "$(dirname "$0")" && pwd)"
CK=$L/frameworks/base/packages/SystemUI/customization
DI=$L/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo
MK=$L/vendor/minim/minim.mk
for f in "$CK/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt" "$DI/actions/DeviceInfoActionButtons.kt" "$MK"; do
  [ -f "$f" ] || { echo "!! 見つからない: $f"; exit 1; }
done
grep -q MINIM_CLOCKS "$CK/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt" || { echo "!! 1.2 part3 が入っていない"; exit 1; }

# 0) バックアップ
B=~/minim-backup/1.3; mkdir -p "$B"
cp "$CK/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt" "$DI/actions/DeviceInfoActionButtons.kt" "$MK" "$L/packages/apps/Launcher3/src/com/android/launcher3/Launcher.java" "$B/"
mkdir -p "$B/clockfont" && cp "$CK"/res/font/minim_clock_* "$B/clockfont/" 2>/dev/null || true

# 1) 時計：サムネイルをフォントごとに、配れないフォントを外す
python3 "$HERE/apply_clock_thumbs.py"
python3 "$HERE/remove_clock_fonts.py"

# 2) MiniM Bar（＋イヤホンのエフェクト、ダークモード切り替えのアニメーション）
mkdir -p $L/vendor/minim/apps
if [ -d "$HERE/panel" ]; then rm -rf $L/vendor/minim/apps/MiniMBar && cp -r "$HERE/panel" $L/vendor/minim/apps/MiniMBar; fi  # 公開リポジトリでは vendor/minim に最新版が入っている
grep -q "MiniMBar" "$MK" || cat >> "$MK" <<'MKEOF'

# MiniM OS 1.3: MiniM Bar (edge panel, earbud effect, dark/light switch animation)
PRODUCT_PACKAGES += MiniMBar privapp-permissions-org.minim.bar.xml default-permissions-org.minim.bar.xml
MKEOF

# 2b) ホーム画面のときだけ MiniM Bar を開けるようにする（ランチャーから知らせる）
python3 "$HERE/apply_launcher_home.py"

# 3) 新機能ページとバージョン 1.3.0
python3 "$HERE/apply_notes_13.py"
sed -i 's/ro\.minim\.version=[0-9.]*/ro.minim.version=1.3.0/' "$MK"
[ -f ~/minim-sign.sh ] && sed -i 's/MiniM-OS-1\.2\.0/MiniM-OS-1.3.0/g' ~/minim-sign.sh

# 4) 保管用コピー
mkdir -p ~/minim-patches && rm -rf ~/minim-patches/1.3 && cp -r "$HERE" ~/minim-patches/1.3

echo "== 確認 =="
grep -c "org.minim.bar.HOME" $L/packages/apps/Launcher3/src/com/android/launcher3/Launcher.java
grep -c "minimThumbnail" "$CK/src/com/android/systemui/shared/clocks/DefaultClockProvider.kt"
ls "$CK/res/font"
ls $L/vendor/minim/apps/MiniMBar
grep -n "MiniMBar\|ro.minim.version" "$MK"
grep -n 'NOTES_VERSION = ' "$DI/actions/DeviceInfoActionButtons.kt"
grep -o "MiniM-OS-[0-9.]*-Tetris-signed.zip" ~/minim-sign.sh | head -1
echo "== 準備OK =="
