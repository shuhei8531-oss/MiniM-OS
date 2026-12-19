#!/bin/bash
# MiniM OS: 公開用 → 自分用 に戻す（make_public.sh で保存した状態に戻す）
set -e
L=~/android/lineage
B=~/minim-backup/private-before-public
MB=$L/vendor/minim/apps/MiniMBar
[ -f ~/.minim-public-mode ] || echo "（公開用への切り替えが途中で止まっていた状態から戻します）"
[ -d "$B/MiniMBar" ] || { echo "!! 保存した自分用の状態が見つからない: $B"; exit 1; }
cp "$B/lineage_Tetris.mk" $L/device/nothing/Tetris/lineage_Tetris.mk
cp "$B/minim.mk" $L/vendor/minim/minim.mk
[ -f "$B/MiniMWeather.apk" ] && cp "$B/MiniMWeather.apk" $L/vendor/minim/apps/MiniMWeather/MiniMWeather.apk
# 中身だけ戻す（画像は入れ替え）
rm -f "$MB"/res/drawable-nodpi/minim_bt_*.png
cp "$B"/MiniMBar/res/drawable-nodpi/minim_bt_*.png "$MB/res/drawable-nodpi/"
cp "$B"/MiniMBar/src/org/minim/bar/*.kt "$MB/src/org/minim/bar/"
[ -f "$B/vendor-minim-Android.bp" ] && cp "$B/vendor-minim-Android.bp" $L/vendor/minim/Android.bp
# 念のため：コメントにした行（# MINIM_PUBLIC ）を元に戻す（バックアップが上書きされていても戻せる）
sed -i 's|^# MINIM_PUBLIC ||' $L/device/nothing/Tetris/lineage_Tetris.mk $L/vendor/minim/minim.mk
rm -f ~/.minim-public-mode
echo "== 確認 =="
grep -n "gapps" $L/device/nothing/Tetris/lineage_Tetris.mk
grep -n "minim-apps" $L/vendor/minim/minim.mk
echo "== 自分用に戻しました（次のビルドは自分のスマホに焼いて OK）=="
