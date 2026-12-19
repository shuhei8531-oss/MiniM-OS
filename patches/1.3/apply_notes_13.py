#!/usr/bin/env python3
# MiniM 1.3.0 release notes
import os
L = os.environ.get("MINIM_L", os.path.expanduser("~/android/lineage"))
p = f"{L}/packages/apps/Updater/app/src/main/java/org/lineageos/updater/deviceinfo/actions/DeviceInfoActionButtons.kt"
s = open(p).read()
s = s.replace('private const val NOTES_VERSION = "1.2.0"', 'private const val NOTES_VERSION = "1.3.0"')
a = s.index("private val NOTES = listOf("); b = s.index(")\n", a) + 2
s = s[:a] + '''private val NOTES = listOf(
    "「MiniM Bar」を追加しました。ホーム画面で、右端の上のほうから左にスワイプすると、ガラスのパネルが開きます",
    "MiniM Barでは、音楽の操作・コピー履歴・電卓・ボイスメモが使えます。音楽は曲を流しているときだけ表示されます",
    "MiniM Barの右下の鉛筆ボタンで、表示するものと順番を選べます",
    "Nothingのイヤホンやヘッドホンをつなぐと、接続のアニメーションと電池残量が表示されます",
    "ゲームメニューを追加しました。ゲーム中に左端の上のほうから右にスワイプすると開きます（パフォーマンスモード・着信・通知・明るさ・画面録画・音楽）",
    "ダークモードとライトモードを切り替えるときに、アニメーションが付きました",
    "ロック画面の時計の一覧で、それぞれのフォントの見た目がわかるようになりました",
)
''' + s[b:]
open(p, "w").write(s)
print("notes -> 1.3.0")
