/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-FileCopyrightText: MiniM OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.deviceinfo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.lineageos.updater.R

// MiniM OS: the "M" mark is as tall as the version digits.
private const val MARK_CAP_HEIGHT_RATIO = 0.72f

// MiniM OS: keep the mark's own proportions (175 x 133).
private const val MARK_ASPECT = 175f / 133f

// MiniM OS: Zen Dots (SIL Open Font License 1.1) for the whole card.
private val MiniMFont: FontFamily = FontFamily(Font(R.font.zen_dots))

// MiniM OS: hidden droid animation (tap the droid 5 times). Length in ms.
private const val EGG_TAPS = 5
private const val EGG_MS = 8600

private val DroidGreen = Color(0xFF00BF63)
private val DroidDark = Color(0xFF00733D)
private val MiniMGold = Color(0xFFE8C93A)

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

    // --- Easter egg state ---
    val markPainter = painterResource(R.drawable.minim_mark)
    val scope = rememberCoroutineScope()
    val egg = remember { Animatable(0f) }
    val hop = remember { Animatable(0f) }
    var taps by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var boxBounds by remember { mutableStateOf(Rect.Zero) }
    var markBounds by remember { mutableStateOf(Rect.Zero) }
    var droidBounds by remember { mutableStateOf(Rect.Zero) }
    val tapSource = remember { MutableInteractionSource() }

    val t = if (playing) egg.value * EGG_MS / 1000f else 0f
    // Text fades out at the start and back in at the end.
    val contentAlpha = if (!playing) 1f else when {
        t < 0.4f -> 1f - ease(t / 0.4f)
        t < 7.6f -> 0f
        else -> ease((t - 7.6f) / 0.5f)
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
                .background(brandColor)
                .onGloballyPositioned { boxBounds = it.boundsInRoot() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(SettingsDimension.paddingLarge),
            ) {
                // Top: gold "M" + version number.
                Row(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = markPainter,
                        contentDescription = "MiniM OS",
                        modifier = Modifier
                            .width(markWidth)
                            .alignBy { it.measuredHeight }
                            .onGloballyPositioned { markBounds = it.boundsInRoot() }
                            .alpha(if (playing) 0f else 1f),
                        contentScale = ContentScale.FillWidth,
                    )

                    Spacer(modifier = Modifier.width(markWidth * 0.18f))

                    Text(
                        text = buildVersion,
                        style = versionStyle,
                        color = onBrandColor,
                        modifier = Modifier.alignByBaseline().alpha(contentAlpha),
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))

                // Bottom: two rows so the date never wraps.
                // Row 1: "MiniM 0S x.y.z" ... "security update"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "MiniM 0S $buildVersion",
                        style = labelStyle,
                        color = onBrandColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alpha(contentAlpha),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "security update",
                        style = labelStyle,
                        color = onBrandColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alpha(contentAlpha),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Row 2: droid + Android version ... security patch date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.minim_android_head),
                            contentDescription = "Android",
                            modifier = Modifier
                                .height(robotHeight)
                                .width(robotHeight * (142f / 130f))
                                .onGloballyPositioned { droidBounds = it.boundsInRoot() }
                                .graphicsLayer {
                                    translationY = -hop.value * 14.dp.toPx()
                                    rotationZ = hop.value * (if (taps % 2 == 0) 7f else -7f)
                                }
                                .alpha(if (playing && t < 8.0f) 0f else 1f)
                                .clickable(
                                    interactionSource = tapSource,
                                    indication = null,
                                ) {
                                    if (playing) return@clickable
                                    taps += 1
                                    if (taps >= EGG_TAPS) {
                                        taps = 0
                                        playing = true
                                        scope.launch {
                                            egg.snapTo(0f)
                                            egg.animateTo(
                                                1f,
                                                tween(EGG_MS, easing = LinearEasing),
                                            )
                                            playing = false
                                        }
                                    } else {
                                        scope.launch {
                                            hop.snapTo(0f)
                                            hop.animateTo(1f, tween(120))
                                            hop.animateTo(0f, tween(180))
                                        }
                                    }
                                },
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = androidVersion,
                            style = bigValueStyle,
                            color = onBrandColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.alpha(contentAlpha),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = securityPatch,
                        style = bigValueStyle,
                        color = onBrandColor,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alpha(contentAlpha),
                    )
                }
            }

            if (playing) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawEgg(
                        t = t,
                        mark = markBounds.translate(-boxBounds.left, -boxBounds.top),
                        droid = droidBounds.translate(-boxBounds.left, -boxBounds.top),
                        markPainter = markPainter,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Easter egg drawing. Units of the full droid: 142 wide, 290 tall
// (antenna tips at y=0, feet at y=290). The small droid on the card is the
// top 130 units of the same figure.
// ---------------------------------------------------------------------------

private fun ease(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

private fun lerp(a: Float, b: Float, k: Float) = a + (b - a) * k

private class Pose(val cx: Float, val top: Float, val s: Float)

private fun lerpPose(a: Pose, b: Pose, k: Float) =
    Pose(lerp(a.cx, b.cx, k), lerp(a.top, b.top, k), lerp(a.s, b.s, k))

// Shoulders, arm length (units). Arm angle 0 = hanging down,
// positive = outwards, negative = inwards (hug).
private const val SHOULDER_L_X = -19f
private const val SHOULDER_R_X = 161f
private const val SHOULDER_Y = 128f
private const val ARM = 96f
private const val HUG = -1.15f
private const val REST = 0.06f

private fun hand(p: Pose, left: Boolean, ang: Float): Offset {
    val sx = if (left) SHOULDER_L_X else SHOULDER_R_X
    val sign = if (left) -1f else 1f
    val ux = sx + sin(ang) * sign * ARM
    val uy = SHOULDER_Y + cos(ang) * ARM
    return Offset(p.cx + (ux - 71f) * p.s, p.top + uy * p.s)
}

private fun DrawScope.drawDroidBody(p: Pose) {
    translate(p.cx - 71f * p.s, p.top) {
        scale(p.s, p.s, pivot = Offset.Zero) {
            // Antennas
            drawLine(DroidGreen, Offset(6f, 3f), Offset(38f, 32f), strokeWidth = 11f)
            drawLine(DroidGreen, Offset(136f, 3f), Offset(104f, 32f), strokeWidth = 11f)
            // Head with eye holes
            val head = Path().apply {
                fillType = PathFillType.EvenOdd
                moveTo(0f, 97f)
                lineTo(0f, 89f)
                arcTo(Rect(0f, 18f, 142f, 160f), 180f, 180f, false)
                lineTo(142f, 97f)
                close()
                addOval(Rect(28f, 56f, 48f, 76f))
                addOval(Rect(94f, 56f, 114f, 76f))
            }
            drawPath(head, DroidGreen)
            // Body (rounded bottom)
            val body = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = 0f, top = 110f, right = 142f, bottom = 230f,
                        topLeftCornerRadius = CornerRadius.Zero,
                        topRightCornerRadius = CornerRadius.Zero,
                        bottomRightCornerRadius = CornerRadius(20f, 20f),
                        bottomLeftCornerRadius = CornerRadius(20f, 20f),
                    )
                )
            }
            drawPath(body, DroidGreen)
            // Legs
            drawLine(DroidGreen, Offset(42f, 225f), Offset(42f, 275f), 30f, StrokeCap.Round)
            drawLine(DroidGreen, Offset(100f, 225f), Offset(100f, 275f), 30f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawArms(p: Pose, angL: Float, angR: Float, outlined: Boolean) {
    translate(p.cx - 71f * p.s, p.top) {
        scale(p.s, p.s, pivot = Offset.Zero) {
            val l1 = Offset(SHOULDER_L_X, SHOULDER_Y)
            val l2 = Offset(SHOULDER_L_X - sin(angL) * ARM, SHOULDER_Y + cos(angL) * ARM)
            val r1 = Offset(SHOULDER_R_X, SHOULDER_Y)
            val r2 = Offset(SHOULDER_R_X + sin(angR) * ARM, SHOULDER_Y + cos(angR) * ARM)
            if (outlined) {
                drawLine(DroidDark, l1, l2, 38f, StrokeCap.Round)
                drawLine(DroidDark, r1, r2, 38f, StrokeCap.Round)
            }
            drawLine(DroidGreen, l1, l2, 30f, StrokeCap.Round)
            drawLine(DroidGreen, r1, r2, 30f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawMark(painter: Painter, x: Float, y: Float, w: Float) {
    val h = w * 133f / 175f
    translate(x, y) {
        with(painter) { draw(Size(w, h)) }
    }
}

private fun DrawScope.drawSparkle(c: Offset, r: Float, a: Float) {
    if (a <= 0f) return
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        cubicTo(c.x, c.y, c.x, c.y, c.x + r, c.y)
        cubicTo(c.x, c.y, c.x, c.y, c.x, c.y + r)
        cubicTo(c.x, c.y, c.x, c.y, c.x - r, c.y)
        cubicTo(c.x, c.y, c.x, c.y, c.x, c.y - r)
        close()
    }
    drawPath(p, Color(1f, 0.93f, 0.6f, a.coerceIn(0f, 1f)))
}

private fun DrawScope.drawHeart(c: Offset, s: Float, a: Float) {
    if (a <= 0f) return
    val p = Path().apply {
        moveTo(c.x, c.y + 6f * s)
        cubicTo(c.x - 14f * s, c.y - 4f * s, c.x - 8f * s, c.y - 16f * s, c.x, c.y - 8f * s)
        cubicTo(c.x + 8f * s, c.y - 16f * s, c.x + 14f * s, c.y - 4f * s, c.x, c.y + 6f * s)
        close()
    }
    drawPath(p, MiniMGold.copy(alpha = a.coerceIn(0f, 1f)))
}

private fun DrawScope.drawEgg(t: Float, mark: Rect, droid: Rect, markPainter: Painter) {
    if (mark.width <= 0f || droid.width <= 0f) return

    // Small droid = the icon on the card; big droid stands almost card-high.
    val small = Pose(droid.center.x, droid.top, droid.width / 142f)
    val bigS = size.height * 0.94f / 290f
    val big = Pose(size.width * 0.46f, size.height - 290f * bigS - 6f, bigS)

    // Where the left hand grabs the M (right side, middle).
    val grab = Offset(mark.left + mark.width * 0.75f, mark.top + mark.height * 0.55f)
    val sh = Offset(big.cx + (SHOULDER_L_X - 71f) * big.s, big.top + SHOULDER_Y * big.s)
    val reach = atan2(-(grab.x - sh.x), (grab.y - sh.y))

    var pose = big
    var angL = REST
    var angR = REST
    var sway = 0f
    var bob = 0f
    val markHeld: Boolean
    when {
        t < 0.75f -> { // grow out of the card
            val k = ease(t / 0.75f)
            pose = lerpPose(small, big, k)
            angR = lerp(REST, 2.3f, k)
            markHeld = false
        }
        t < 2.15f -> { // wave
            angR = 2.3f + 0.45f * sin((t - 0.75f) * 2f * PI.toFloat() * 1.6f)
            markHeld = false
        }
        t < 2.85f -> { // reach for the M
            val k = ease((t - 2.15f) / 0.7f)
            angR = lerp(2.3f, REST, k)
            angL = lerp(REST, reach, k)
            markHeld = false
        }
        t < 4.65f -> { // bring it to the chest and hug
            val k = ease((t - 2.85f) / 0.7f)
            angL = lerp(reach, HUG, k)
            angR = lerp(REST, HUG, k)
            if (t > 3.55f) sway = 0.07f * sin((t - 3.55f) * 2f * PI.toFloat() * 1.1f)
            markHeld = true
        }
        t < 6.35f -> { // shrink back home, still hugging
            val k = ease((t - 4.65f) / 0.9f)
            pose = lerpPose(big, small, k)
            angL = HUG
            angR = HUG
            if (t > 5.55f) bob = -abs(sin((t - 5.55f) * PI.toFloat() * 2.2f)) * 6f
            markHeld = true
        }
        else -> { // let go
            pose = small
            val k = ease((t - 6.35f) / 0.5f)
            angL = lerp(HUG, REST, k)
            angR = angL
            markHeld = false
        }
    }
    val p = Pose(pose.cx, pose.top + bob, pose.s)

    // Fade the full droid back into the plain icon at the very end.
    val droidAlpha = 1f - ease((t - 7.8f) / 0.3f)

    val feet = Offset(p.cx, p.top + 290f * p.s)
    rotate(degrees = sway * 180f / PI.toFloat(), pivot = feet) {
        if (droidAlpha > 0f) {
            drawDroidBody(p)
        }
        if (markHeld) {
            val chest = Offset(p.cx, p.top + 168f * p.s)
            val hugW = 175f * 0.68f * p.s * 0.95f
            if (t < 3.55f) {
                val k = ease((t - 2.85f) / 0.7f)
                val w = lerp(mark.width, hugW, k)
                val x = lerp(mark.left, chest.x - w / 2f, k)
                val y = lerp(mark.top, chest.y - w * 133f / 175f / 2f, k)
                drawMark(markPainter, x, y, w)
            } else {
                drawMark(markPainter, chest.x - hugW / 2f, chest.y - hugW * 133f / 175f / 2f, hugW)
            }
        }
        if (droidAlpha > 0f) {
            drawArms(p, angL, angR, outlined = markHeld)
        }
    }

    if (!markHeld) {
        if (t < 2.85f) {
            drawMark(markPainter, mark.left, mark.top, mark.width)
        } else if (t >= 6.35f) {
            // Fly back to its place in an arc.
            val k = ease((t - 6.35f) / 0.7f)
            val hugW = 175f * 0.68f * small.s * 0.95f
            val chest = Offset(small.cx, small.top + 168f * small.s)
            val w = lerp(hugW, mark.width, k)
            val x = lerp(chest.x - hugW / 2f, mark.left, k)
            val y = lerp(chest.y - hugW * 133f / 175f / 2f, mark.top, k) -
                sin(k * PI.toFloat()) * 60.dp.toPx()
            drawMark(markPainter, x, y, w)
            if (t > 6.9f) {
                val d = t - 6.9f
                val pts = listOf(
                    Offset(-0.06f, 0.15f), Offset(0.74f, -0.04f),
                    Offset(0.94f, 0.53f), Offset(0.23f, 0.90f),
                )
                pts.forEachIndexed { i, o ->
                    val a = sin((d * 1.6f + i * 0.2f) * PI.toFloat()).coerceAtLeast(0f)
                    drawSparkle(
                        Offset(mark.left + o.x * mark.width, mark.top + o.y * mark.height),
                        6.dp.toPx() * a + 2.dp.toPx(), a,
                    )
                }
            }
        }
    }

    // Grab flash
    if (t in 2.85f..3.25f) {
        val hnd = hand(big, true, reach)
        drawSparkle(hnd, 9.dp.toPx(), 1f - (t - 2.85f) / 0.4f)
    }
    // Little hearts while hugging
    if (t in 3.55f..4.65f) {
        val d = t - 3.55f
        val xs = listOf(-130f, 130f, -110f, 115f)
        val ph = listOf(0f, 0.35f, 0.7f, 0.55f)
        for (i in xs.indices) {
            val q = (d * 0.9f + ph[i]) % 1f
            val a = sin(q * PI.toFloat())
            drawHeart(
                Offset(big.cx + xs[i] * big.s / 1.38f * 0.5f, big.top + (150f - q * 100f) * big.s / 1.38f),
                1.4f * big.s / 1.38f, a,
            )
        }
    }
}

@UiModePreviews
@Composable
private fun UpdaterCardPreview() {
    SettingsTheme {
        UpdaterCard(
            buildVersion = "1.2.0",
            androidVersion = "17",
            buildDate = "Dec 17",
            securityPatch = "2026/12",
            modifier = Modifier.padding(SettingsDimension.itemPadding),
        )
    }
}
