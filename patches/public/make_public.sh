#!/bin/bash
# MiniM OS: 自分用 → 公開用 に切り替える
#  - Google アプリ（vendor/gapps）を外す
#  - 最初の起動で入れる Google アプリ 5 つ（minim-apps）を外す
#  - MiniM Weather の kaiso フォントを Zen Maru Gothic（OFL）に入れ替える
#  - イヤホンのエフェクトを、描き下ろしの絵＋どの Bluetooth 機器でも動く版にする
# 元に戻すときは make_private.sh
set -e
L=~/android/lineage
HERE="$(cd "$(dirname "$0")" && pwd)"
DEV=$L/device/nothing/Tetris/lineage_Tetris.mk
MK=$L/vendor/minim/minim.mk
MB=$L/vendor/minim/apps/MiniMBar
B=~/minim-backup/private-before-public
[ -f ~/.minim-public-mode ] && { echo "!! もう公開用になっています（戻すなら make_private.sh）"; exit 1; }
for f in "$DEV" "$MK" "$MB/src/org/minim/bar/EarEffect.kt"; do [ -e "$f" ] || { echo "!! 見つからない: $f"; exit 1; }; done

# 0) 自分用の状態をまるごと保存
WA=$L/vendor/minim/apps/MiniMWeather/MiniMWeather.apk
if [ -f "$B/minim.mk" ] && [ -f "$B/MiniMWeather.apk" ]; then
  echo "（前回の途中から再開します。最初に保存した自分用の状態はそのまま残します）"
  cp "$B/MiniMWeather.apk" "$WA"   # フォント入れ替えは必ず元の APK から
else
  rm -rf "$B" && mkdir -p "$B"
  cp "$DEV" "$MK" "$B/" && cp -r "$MB" "$B/MiniMBar"
  cp "$WA" "$B/MiniMWeather.apk"
fi

# 1) Google アプリを外す
sed -i 's|^\(\$(call inherit-product, vendor/gapps/arm64/arm64-vendor.mk)\)|# MINIM_PUBLIC \1|' "$DEV"
# 2) 最初の起動で入れる Google アプリを外す
sed -i 's|^\(PRODUCT_COPY_FILES += $(call find-copy-subdir-files,\*.apkx,vendor/minim/prebuilt/minim-apps.*\)|# MINIM_PUBLIC \1|' "$MK"
# 3) MiniM Weather：kaiso フォントを Zen Maru Gothic に入れ替える（アプリは残す）
T=$(mktemp -d)
python3 "$HERE/weather/swap_font.py" "$WA" "$HERE/weather/ZenMaruGothic-Medium.ttf" "$T/swapped.apk"
ZA=$L/out/host/linux-x86/bin/zipalign
[ -x "$ZA" ] || { echo "!! zipalign が見つからない（一度ビルドしてから実行してね）"; exit 1; }
"$ZA" -f -p 4 "$T/swapped.apk" "$T/aligned.apk"
# ビルドで署名し直されない設定（PRESIGNED）なら、ここで自分の鍵で署名する
if grep -rn -B3 -A15 "MiniMWeather" $L/vendor/minim $L/device/nothing/Tetris --include=*.bp --include=*.mk 2>/dev/null | grep -qi "presigned"; then
  JAVA=$(ls -d $L/prebuilts/jdk/jdk*/linux-x86/bin/java 2>/dev/null | sort -V | tail -1)
  [ -x "$JAVA" ] || { echo "!! Android 付属の Java が見つからない"; exit 1; }
  AS=$L/out/host/linux-x86/framework/apksigner.jar
  [ -f "$AS" ] || { echo "!! apksigner.jar が見つからない（一度署名スクリプトを実行してから）"; exit 1; }
  "$JAVA" -jar "$AS" sign \
    --key ~/.android-certs/releasekey.pk8 --cert ~/.android-certs/releasekey.x509.pem "$T/aligned.apk"
  echo "（PRESIGNED なので releasekey で署名しました）"
fi
cp "$T/aligned.apk" "$WA" && rm -rf "$T"
unzip -l "$WA" | grep -i "kaiso.ttf"

# 3b) ブラウザ（LineageOS の Jelly）を残す（公開版には Chrome がないため）
BP=$L/vendor/minim/Android.bp
[ -f "$B/vendor-minim-Android.bp" ] || cp "$BP" "$B/vendor-minim-Android.bp"
sed -i 's|overrides: \["Jelly", "Twelve"\],|overrides: ["Twelve"], // MINIM_PUBLIC: Jelly を残す|' "$BP"

# 4) イヤホンのエフェクト：Nothing の写真を消して、描き下ろしの絵に
rm -f "$MB"/res/drawable-nodpi/minim_bt_*.png
cp "$HERE"/panel/res/drawable-nodpi/minim_bt_*.png "$MB/res/drawable-nodpi/"
cp "$HERE"/panel/src/org/minim/bar/*.kt "$MB/src/org/minim/bar/"

touch ~/.minim-public-mode
echo "== 確認 =="
grep -n "gapps" "$DEV"
grep -n "minim-apps" "$MK"
ls "$MB/res/drawable-nodpi"
echo "== 公開用に切り替えました =="
echo "このあと: ビルド → 署名。できた zip は名前に -public を付けて保存してね"
echo "⚠️ 公開版を自分のスマホに上書きで焼かないこと（Google アプリが壊れる）"
