#!/bin/bash
# MiniM 公開版の準備：配れないものがどこにあるか「調べるだけ」（何も消さない）
L=~/android/lineage
cd $L || exit 1
OUT=~/minim-public-check.txt
{
echo "===== 1. Google アプリ（vendor/gapps）を入れている設定 ====="
grep -rn "vendor/gapps" device/nothing vendor/minim vendor/lineage/config --include=*.mk --include=*.bp 2>/dev/null | head -20
echo
echo "===== 2. 最初の起動で入れる Google アプリ（minim-apps） ====="
ls vendor/minim/prebuilt/minim-apps 2>/dev/null
grep -n "minim-apps" vendor/minim/minim.mk
echo
echo "===== 3. kaiso フォント ====="
find vendor/minim device/nothing frameworks/base/data/fonts packages/apps external/noto-fonts -iname "*kaiso*" 2>/dev/null | head -20
grep -rli "kaiso" vendor/minim device/nothing/Tetris 2>/dev/null | head -20
echo
echo "===== 4. MiniM に入っているフォントファイル ====="
find vendor/minim -iname "*.ttf" -o -iname "*.otf" 2>/dev/null | head -30
echo
echo "===== 5. MiniM に入っている画像（壁紙など、大きい順） ====="
find vendor/minim device/nothing/Tetris \( -iname "*.png" -o -iname "*.jpg" -o -iname "*.jpeg" -o -iname "*.webp" \) -size +100k -printf "%s\t%p\n" 2>/dev/null | sort -rn | head -30
echo
echo "===== 6. 壁紙の設定 ====="
grep -rn -i "wallpaper" vendor/minim --include=*.mk --include=*.xml 2>/dev/null | head -20
echo
echo "===== 7. イヤホンのエフェクトの画像 ====="
ls vendor/minim/apps/MiniMBar/res/drawable-nodpi 2>/dev/null
echo
echo "===== 8. 鍵がまぎれていないか（何も出なければ OK） ====="
find vendor/minim device/nothing -iname "*.pk8" -o -iname "*.keystore" -o -iname "*.jks" 2>/dev/null | head
} > "$OUT" 2>&1
cat "$OUT"
echo
echo "== 結果は $OUT にも保存しました。全部コピーして貼ってね =="
