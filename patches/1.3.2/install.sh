#!/bin/bash
# MiniM OS 1.3.2: MiniM Bar fixes (landscape double-tap, folded calculator, drawn media icons).
# Overwrites files in place (no folder delete) so the build can skip the long analysis.
set -e
L=~/android/lineage
HERE="$(cd "$(dirname "$0")" && pwd)"
DI=$L/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo
MK=$L/vendor/minim/minim.mk
MB=$L/vendor/minim/apps/MiniMBar
[ -d "$MB" ] || { echo "!! 1.3 が入っていない"; exit 1; }
B=~/minim-backup/1.3.2; mkdir -p "$B"
cp -r "$MB" "$B/" && cp "$DI/actions/DeviceInfoActionButtons.kt" "$MK" "$B/"

# 中身だけ上書き（同じ名前のファイルだけ。フォルダは消さない）
for f in $( [ -d "$HERE/panel" ] && cd "$HERE/panel" && find . -type f); do
  if ! cmp -s "$HERE/panel/$f" "$MB/$f"; then
    mkdir -p "$(dirname "$MB/$f")" && cp "$HERE/panel/$f" "$MB/$f" && echo "更新: $f"
  fi
done

python3 "$HERE/apply_notes_132.py"
sed -i 's/ro\.minim\.version=[0-9.]*/ro.minim.version=1.3.2/' "$MK"
[ -f ~/minim-sign.sh ] && sed -i 's/MiniM-OS-1\.3\.[0-9]*-Tetris/MiniM-OS-1.3.2-Tetris/g' ~/minim-sign.sh || true

mkdir -p ~/minim-patches && rm -rf ~/minim-patches/1.3.2 && cp -r "$HERE" ~/minim-patches/1.3.2
echo "== 確認 =="
grep -c "class MediaIcon" "$MB/src/org/minim/bar/MusicCard.kt"
grep -c "updateLandscapeTap" "$MB/src/org/minim/bar/BarService.kt"
grep -n "ro.minim.version" "$MK"
grep -o "MiniM-OS-[0-9.]*-Tetris-signed.zip" ~/minim-sign.sh | head -1
echo "== 準備OK =="
