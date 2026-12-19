#!/usr/bin/env python3
# MiniM Weather の中の assets/kaiso.ttf を、配って OK なフォントに入れ替える
# 使い方: swap_font.py 元.apk 新フォント.ttf 出力.apk
import sys, zipfile
src, font, out = sys.argv[1:4]
new_font = open(font, "rb").read()
replaced = False
with zipfile.ZipFile(src) as zi, zipfile.ZipFile(out, "w") as zo:
    for info in zi.infolist():
        name = info.filename
        up = name.upper()
        # 古い署名は捨てる（あとで署名し直す）
        if up.startswith("META-INF/") and (up.endswith(".SF") or up.endswith(".RSA") or up.endswith(".EC")
                                           or up.endswith(".DSA") or up.endswith("MANIFEST.MF")):
            continue
        data = zi.read(name)
        if name == "assets/kaiso.ttf":
            data = new_font
            replaced = True
        ni = zipfile.ZipInfo(name, date_time=info.date_time)
        ni.compress_type = info.compress_type
        ni.external_attr = info.external_attr
        zo.writestr(ni, data)
if not replaced:
    sys.exit("!! assets/kaiso.ttf が APK の中に見つからない")
print("フォントを入れ替えました:", out)
