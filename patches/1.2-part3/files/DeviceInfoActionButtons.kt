/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: MiniM OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.deviceinfo.actions

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsShape.CornerExtraLarge1
import com.android.settingslib.spa.framework.theme.SettingsShape.CornerExtraSmall2
import com.android.settingslib.spa.framework.theme.SettingsSpace.small1
import com.android.settingslib.spa.framework.theme.SettingsTheme
import org.lineageos.updater.R

// MiniM OS: the button no longer opens a web page (there is no LineageOS page
// for this device, and with no browser installed it crashed). It shows the
// MiniM release notes built into the system instead.

private val MiniMFont: FontFamily = FontFamily(Font(R.font.zen_dots))
private val Gold = Color(0xFFE8C93A)

private const val NOTES_VERSION = "1.2.0"

private val NOTES = listOf(
    "MiniMオリジナルのアプリアイコンになりました（ダークモードは黒×金、ライトモードは白×茶）",
    "ウィジェットを選ぶ画面に「MiniM」タブを追加しました",
    "カメラのデザインを一新しました。ズームボタンを左右にスワイプすると、ダイヤルで細かくズームできます",
    "ロック画面の時計に、MiniMのフォントを5種類追加しました",
    "画面の動きが120Hzでなめらかになりました",
    "YouTube・Googleフォト・Gboard・Chrome・Geminiを最初から使えるようにしました",
    "日本・韓国のSIMでは、マナーモードでもシャッター音が鳴るようにしました",
    "アップデート画面の表示のずれと、ボタンを押すと止まってしまう問題を直しました",
    "このページから、新しくなったところを確認できるようになりました",
)

@Composable
fun DeviceInfoActionButtons(modifier: Modifier = Modifier) {
    var showNotes by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(
                CornerExtraLarge1.copy(
                    topStart = CornerExtraSmall2.topStart,
                    topEnd = CornerExtraSmall2.topEnd,
                )
            )
            .background(MaterialTheme.colorScheme.surfaceBright)
            .padding(SettingsDimension.itemPaddingAround),
        horizontalArrangement = Arrangement.spacedBy(small1),
    ) {
        val buttonColors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurface,
        )
        TextButton(
            onClick = { showNotes = true },
            colors = buttonColors,
        ) {
            Text(text = "MiniM $NOTES_VERSION の新機能")
        }
    }

    if (showNotes) {
        AlertDialog(
            onDismissRequest = { showNotes = false },
            confirmButton = {
                TextButton(onClick = { showNotes = false }) {
                    Text(text = "OK", color = Gold)
                }
            },
            title = {
                Text(
                    text = "MiniM 0S $NOTES_VERSION",
                    fontFamily = MiniMFont,
                    color = Gold,
                    fontSize = 22.sp,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    for (line in NOTES) {
                        Text(text = "・$line")
                    }
                }
            },
        )
    }
}

@UiModePreviews
@Composable
private fun DeviceInfoActionButtonsPreview() {
    SettingsTheme {
        DeviceInfoActionButtons(
            modifier = Modifier.padding(SettingsDimension.itemPadding),
        )
    }
}
