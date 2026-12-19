# MiniM OS

**Less noise, More you.**

MiniM OS は、**CMF Phone 1（コード名 Tetris）** 向けの非公式カスタム ROM です。
LineageOS 24.0（Android 17）をもとに、「精密機械 × 金属 × ガラス」の世界観で、黒と金のデザインに仕上げています。

> ⚠️ **対応機種は CMF Phone 1（Tetris）だけです。** ほかの機種に焼くと、起動しなくなるおそれがあります。

---

## 主な機能（1.3.2）

| 機能 | 内容 |
|---|---|
| **MiniM Bar** | ホーム画面で右端の上のほうから左にスワイプ、またはどのアプリでもインカメラのまわりをダブルタップで開くガラスのパネル。音楽の操作・コピー履歴・電卓・ボイスメモ。右下の鉛筆ボタンで、表示するものと順番を選べます |
| **ゲームメニュー** | ゲーム中に左端の上のほうから右にスワイプ。パフォーマンスモード（120Hz 固定）・着信・通知・明るさ・画面録画・音楽 |
| **接続エフェクト** | Bluetooth のイヤホン・ヘッドホン・スピーカー・スマートウォッチをつなぐと、ガラスのカードと電池残量が表示されます |
| **MiniM アイコン** | 黒 × 金|
| **カメラ** | 黒と白を基本に、金色は「選ばれているもの」だけ。ズームボタンを左右にスワイプすると、0.1 刻みのダイヤルでズーム |
| **ロック画面の時計** | MiniM のフォント（Zen Dots / Vidae）の文字盤を追加 |
| **そのほか** | ダークモード切り替えのアニメーション、120Hz、アップデート画面の「新機能」ページ、MiniM の天気ウィジェット |

---

## 入れ方

> ⚠️ **データはすべて消えます。** 必要なものは先にバックアップしてください。
> ⚠️ **自己責任でお願いします。** 文鎮化などの不具合について、作者は責任を負えません。

### 必要なもの
- CMF Phone 1（Tetris）
- **ブートローダーのアンロック**が済んでいること
- PC と [Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools)（adb / fastboot）

### 手順
1. [Releases](../../releases) から `MiniM-OS-<バージョン>-Tetris-public.zip` をダウンロード
2. スマホをリカバリーで起動（電源を切って **電源 + 音量アップ** を長押し）
3. **Factory reset → Format data / factory reset**
4. **Apply update → Apply from ADB**
5. PC で：
   ```
   adb sideload MiniM-OS-<バージョン>-Tetris-public.zip
   ```
6. **Reboot system now**

### `Error applying update: 5`（kPostinstallRunnerError）が出たら
書き込み自体は終わっています。ブートローダーを開いて、使うスロットを切り替えてください。
```
adb reboot bootloader        # またはリカバリーの Advanced → Reboot to bootloader
fastboot getvar current-slot # 今のスロットを確認
fastboot --set-active=b      # 表示されたのと「逆」のスロット（a なら b、b なら a）
fastboot reboot
```

### Google アプリについて
公開版には **Google アプリ（Play ストアなど）は入っていません**（Google のアプリは再配布できないため）。
- ブラウザ（LineageOS の **Jelly**）は入っています。
- アプリは **F-Droid** などから入れられます。
- Google アプリを使いたい場合は、**MiniM を焼いた直後、最初に起動する前に**、Android 17（LineageOS 24）に対応した GApps パッケージを同じ手順で sideload してください。**一度起動したあとに入れると不具合が出ることがあります。**

### 注意
最初から壁紙やウィジェットは配置されていませんがホーム画面長押しでウィジェット追加、またデフォルトの壁紙を設定できます。


---

## ソースからビルドする

MiniM は LineageOS 24.0 のソースツリーに重ねて使います。

| フォルダ | 中身 |
|---|---|
| `vendor/minim/` | MiniM 本体（設定、オーバーレイ、MiniM Bar、MiniMSetup、天気アプリ、壁紙など）。ソースツリーの `vendor/minim` に置きます |
| `patches/` | LineageOS のアプリ（Launcher3・Aperture・Updater・SystemUI など）に当てる変更。バージョン順に `install.sh` を実行します |
| `patches/public/` | 公開版に切り替えるスクリプト（Google アプリを外す、ブラウザを残す など） |

1. CMF Phone 1（Tetris）用の LineageOS 24.0 ソースを用意する
2. `vendor/minim` をソースツリーに置き、`device/nothing/Tetris/lineage_Tetris.mk` から `vendor/minim/minim.mk` を読み込む
3. `patches/` の `install.sh` を、`1.2-part1 → 1.2-part2 → 1.2-part3 → 1.3 → 1.3.1 → 1.3.2` の順に実行する
4. `source build/envsetup.sh && breakfast Tetris && m bacon`

**ほかの機種で使いたい方へ**：MiniM の変更は機種に依存しない形でまとめてあります。LineageOS 24.0 が動く機種なら、その機種のデバイスツリーと組み合わせて試せるかもしれません。報告をお待ちしています。

> 🔑 署名の鍵はこのリポジトリに含まれていません。ご自身の鍵で署名してください。

---

## カーネル
MiniM はカーネルに手を加えていません。カーネルのソースは、LineageOS の CMF Phone 1（Tetris）向けデバイスリポジトリと、Nothing が公開しているカーネルソースを参照してください。

## ライセンス
- MiniM 独自のコード：Apache License 2.0（LineageOS / AOSP と同じ）
- 使用しているフォントや素材のライセンスは [NOTICE.md](NOTICE.md) と `licenses/` を見てください。

## 作者
shu（[@shu_gadget](https://x.com/shu_gadget)）（[@shuqsbl](https://x.com/shuqsbl)）



> MiniM OS は Nothing Technology Limited、LineageOS、Google とは関係のない、個人の非公式プロジェクトです。
