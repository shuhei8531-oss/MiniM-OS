/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: MiniM OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.deviceinfo

import android.content.res.Configuration
import android.icu.text.DateFormat
import android.icu.util.TimeZone
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsRadius
import com.android.settingslib.spa.framework.theme.SettingsShape.CornerExtraLarge1
import com.android.settingslib.spa.framework.theme.SettingsTheme
import org.lineageos.updater.deviceinfo.actions.DeviceInfoActionButtons
import org.lineageos.updater.deviceinfo.actions.DeviceInfoTvAction
import org.lineageos.updater.util.StringUtil
import java.util.Date

@Composable
fun DeviceInfoBanner(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = remember(context, configuration.locales) { StringUtil.getCurrentLocale(context) }
    // MiniM OS: show our own version (ro.minim.version) instead of the LineageOS one.
    val buildVersion = remember { minimVersion(DeviceInfoUtils.buildVersion) }
    val androidVersion = remember { DeviceInfoUtils.androidVersion }
    val buildDate = remember(locale) {
        DateFormat.getInstanceForSkeleton("MMMd", locale)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(DeviceInfoUtils.buildDateTimestamp * 1000L))
    }
    // MiniM OS: "2026-12-05" -> "2026/12"
    val securityPatch = remember(locale) {
        minimSecurityPatch(DeviceInfoUtils.buildSecurityPatch.toString())
            ?: StringUtil.formatSecurityPatch(context, DeviceInfoUtils.buildSecurityPatch)
    }

    DeviceInfoBanner(
        buildVersion = buildVersion,
        androidVersion = androidVersion,
        buildDate = buildDate,
        securityPatch = securityPatch,
        modifier = modifier,
    )
}

// MiniM OS: read ro.minim.version; fall back to the LineageOS version.
private fun minimVersion(fallback: String): String = try {
    val sp = Class.forName("android.os.SystemProperties")
    val v = sp.getMethod("get", String::class.java, String::class.java)
        .invoke(null, "ro.minim.version", "") as String
    v.ifEmpty { fallback }
} catch (e: Exception) {
    fallback
}

// MiniM OS: "YYYY-MM-DD" -> "YYYY/MM", or null if the format is unexpected.
private fun minimSecurityPatch(raw: String): String? {
    val m = Regex("^(\\d{4})-(\\d{2})").find(raw) ?: return null
    return "${m.groupValues[1]}/${m.groupValues[2]}"
}

@Composable
fun DeviceInfoBanner(
    buildVersion: String,
    androidVersion: String,
    buildDate: String,
    securityPatch: String,
    modifier: Modifier = Modifier,
) {
    val uiMode = LocalConfiguration.current.uiMode
    val isTv = (uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(SettingsDimension.itemPadding)
    ) {
        UpdaterCard(
            buildVersion = buildVersion,
            androidVersion = androidVersion,
            buildDate = buildDate,
            securityPatch = securityPatch,
            modifier = Modifier.fillMaxWidth(),
            shape = if (isTv) {
                CornerExtraLarge1
            } else {
                CornerExtraLarge1.copy(
                    bottomStart = CornerSize(SettingsRadius.extraSmall2),
                    bottomEnd = CornerSize(SettingsRadius.extraSmall2),
                )
            },
        )

        if (!isTv) {
            Spacer(modifier = Modifier.height(SettingsDimension.paddingTiny))
            DeviceInfoActionButtons()
        } else {
            DeviceInfoTvAction()
        }
    }
}

@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION or Configuration.UI_MODE_NIGHT_NO
)
@Preview(
    showBackground = true,
    uiMode = Configuration.UI_MODE_TYPE_TELEVISION or Configuration.UI_MODE_NIGHT_YES
)
@UiModePreviews
@Composable
private fun DeviceInfoBannerPreview() {
    SettingsTheme {
        DeviceInfoBanner(
            buildVersion = "1.1.0",
            androidVersion = "17",
            buildDate = "Feb 20",
            securityPatch = "2026/12",
        )
    }
}
