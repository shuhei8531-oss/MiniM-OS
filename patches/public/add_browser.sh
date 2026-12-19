#!/bin/bash
# 公開版にブラウザ（LineageOS の Jelly）を戻す。make_public.sh のあとに 1 回だけ実行。
set -e
L=~/android/lineage
BP=$L/vendor/minim/Android.bp
B=~/minim-backup/private-before-public
[ -f ~/.minim-public-mode ] || { echo "!! 先に make_public.sh で公開用にしてね"; exit 1; }
[ -f "$B/vendor-minim-Android.bp" ] || cp "$BP" "$B/vendor-minim-Android.bp"
sed -i 's|overrides: \["Jelly", "Twelve"\],|overrides: ["Twelve"], // MINIM_PUBLIC: Jelly を残す|' "$BP"
grep -n "overrides" "$BP"
echo "== 公開版にブラウザ（Jelly）を入れました。もう一度ビルド → 署名してね =="
