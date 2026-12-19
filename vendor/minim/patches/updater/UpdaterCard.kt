/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: MiniM OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.deviceinfo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.android.settingslib.spa.debug.UiModePreviews
import com.android.settingslib.spa.framework.theme.SettingsDimension
import com.android.settingslib.spa.framework.theme.SettingsShape.CornerExtraLarge1
import com.android.settingslib.spa.framework.theme.SettingsTheme
import org.lineageos.updater.R

// MiniM OS: the "M" mark is as tall as the version digits.
private const val MARK_CAP_HEIGHT_RATIO = 0.72f

// MiniM OS: keep the mark's own proportions (175 x 133).
private const val MARK_ASPECT = 175f / 133f

// MiniM OS: Zen Dots (SIL Open Font License 1.1) for the whole card.
private val MiniMFont: FontFamily = FontFamily(Font(R.font.zen_dots))

@Suppress("UNUSED_PARAMETER")
@Composable
fun UpdaterCard(
    buildVersion: String,
    androidVersion: String,
    buildDate: String,
    securityPatch: String,
    modifier: Modifier = Modifier,
    shape: Shape = CornerExtraLarge1,
) {
    val brandColor = colorResource(R.color.brand_primary)
    val onBrandColor = colorResource(R.color.on_brand_surface)

    val density = LocalDensity.current
    val displayLarge = MaterialTheme.typography.displayLarge
    val displaySmall = MaterialTheme.typography.displaySmall
    val titleMedium = MaterialTheme.typography.titleMedium

    val versionStyle = remember(displayLarge) {
        displayLarge.copy(
            fontFamily = MiniMFont,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.em,
            lineHeight = displayLarge.fontSize,
        )
    }
    val bigValueStyle = remember(displaySmall) {
        displaySmall.copy(fontFamily = MiniMFont, fontWeight = FontWeight.Normal)
    }
    val labelStyle = remember(titleMedium) {
        titleMedium.copy(fontFamily = MiniMFont, fontWeight = FontWeight.Normal)
    }

    val markHeight = remember(versionStyle, density) {
        with(density) { (versionStyle.fontSize.toPx() * MARK_CAP_HEIGHT_RATIO).toDp() }
    }
    val markWidth = markHeight * MARK_ASPECT
    val robotHeight = remember(bigValueStyle, density) {
        with(density) { (bigValueStyle.fontSize.toPx() * 1.2f).toDp() }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = onBrandColor,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brandColor),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(SettingsDimension.paddingLarge),
            ) {
                // Top: gold "M" + version number.
                Row(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(R.drawable.minim_mark),
                        contentDescription = "MiniM OS",
                        modifier = Modifier
                            .width(markWidth)
                            .alignBy { it.measuredHeight },
                        contentScale = ContentScale.FillWidth,
                    )

                    Spacer(modifier = Modifier.width(markWidth * 0.18f))

                    Text(
                        text = buildVersion,
                        style = versionStyle,
                        color = onBrandColor,
                        modifier = Modifier.alignByBaseline(),
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))

                // Bottom: "MiniM OS x.y.z" + Android version | security update + date.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "MiniM 0S $buildVersion",
                            style = labelStyle,
                            color = onBrandColor,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.minim_android_head),
                                contentDescription = "Android",
                                modifier = Modifier.height(robotHeight).width(robotHeight * (142f / 130f)),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = androidVersion,
                                style = bigValueStyle,
                                color = onBrandColor,
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "security update",
                            style = labelStyle,
                            color = onBrandColor,
                        )
                        Text(
                            text = securityPatch,
                            style = bigValueStyle,
                            color = onBrandColor,
                        )
                    }
                }
            }
        }
    }
}

@UiModePreviews
@Composable
private fun UpdaterCardPreview() {
    SettingsTheme {
        UpdaterCard(
            buildVersion = "1.1.0",
            androidVersion = "17",
            buildDate = "Dec 15",
            securityPatch = "2026/12",
            modifier = Modifier.padding(SettingsDimension.itemPadding),
        )
    }
}
