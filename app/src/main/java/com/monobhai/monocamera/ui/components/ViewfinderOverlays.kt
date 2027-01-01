package com.monobhai.monocamera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monobhai.monocamera.data.AspectRatioOption
import com.monobhai.monocamera.data.FocusReticleState
import com.monobhai.monocamera.data.GridMode
import com.monobhai.monocamera.data.HorizonReading
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.LiquidMotion
import com.monobhai.monocamera.ui.theme.SpaceGroteskFont
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AspectRatioMaskOverlay(
    aspectRatio: AspectRatioOption,
    modifier: Modifier = Modifier
) {
    if (aspectRatio == AspectRatioOption.RATIO_1_1) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val side = size.width
            val barH = ((size.height - side) / 2f).coerceAtLeast(0f)
            if (barH > 1f) {
                drawRect(
                    color = Color.Black.copy(alpha = 0.62f),
                    topLeft = Offset.Zero,
                    size = androidx.compose.ui.geometry.Size(size.width, barH)
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.62f),
                    topLeft = Offset(0f, barH + side),
                    size = androidx.compose.ui.geometry.Size(size.width, barH)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.3f),
                    start = Offset(0f, barH),
                    end = Offset(size.width, barH),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.3f),
                    start = Offset(0f, barH + side),
                    end = Offset(size.width, barH + side),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
    }
}

@Composable
fun CompositionGridOverlay(
    gridMode: GridMode,
    modifier: Modifier = Modifier
) {
    if (gridMode == GridMode.OFF) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val lineColor = Color.White.copy(alpha = 0.38f)
        val stroke = 0.9.dp.toPx()
        when (gridMode) {
            GridMode.THIRDS -> {
                for (i in 1..2) {
                    val x = size.width * (i / 3f)
                    val y = size.height * (i / 3f)
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), stroke)
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), stroke)
                }
            }
            GridMode.GOLDEN -> {
                val p1 = 0.382f
                val p2 = 0.618f
                drawLine(lineColor, Offset(size.width * p1, 0f), Offset(size.width * p1, size.height), stroke)
                drawLine(lineColor, Offset(size.width * p2, 0f), Offset(size.width * p2, size.height), stroke)
                drawLine(lineColor, Offset(0f, size.height * p1), Offset(size.width, size.height * p1), stroke)
                drawLine(lineColor, Offset(0f, size.height * p2), Offset(size.width, size.height * p2), stroke)
            }
            GridMode.CROSS -> {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val arm = 22.dp.toPx()
                drawLine(lineColor, Offset(cx - arm, cy), Offset(cx + arm, cy), stroke * 1.4f, StrokeCap.Round)
                drawLine(lineColor, Offset(cx, cy - arm), Offset(cx, cy + arm), stroke * 1.4f, StrokeCap.Round)
                drawCircle(lineColor, radius = 8.dp.toPx(), center = Offset(cx, cy), style = Stroke(stroke))
            }
            GridMode.OFF -> Unit
        }
    }
}

@Composable
fun HorizonLevelerOverlay(
    horizon: HorizonReading,
    modifier: Modifier = Modifier
) {
    val activeColor = if (horizon.isLevel) GlassColors.SpecularWhite else Color.White.copy(alpha = 0.64f)
    val rollRad by animateFloatAsState(
        targetValue = horizon.rollDeg.coerceIn(-35f, 35f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f),
        label = "horizonRoll"
    )
    Canvas(modifier = modifier.size(width = 160.dp, height = 56.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val pitchOffsetY = (horizon.pitchDeg / 45f) * 16.dp.toPx()
        val halfWing = 38.dp.toPx()
        val gap = 14.dp.toPx()
        val strokeW = if (horizon.isLevel) 2.2.dp.toPx() else 1.4.dp.toPx()

        // Fixed outer reference ticks
        drawLine(Color.White.copy(alpha = 0.35f), Offset(cx - 56.dp.toPx(), cy), Offset(cx - 44.dp.toPx(), cy), 1.4.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.35f), Offset(cx + 44.dp.toPx(), cy), Offset(cx + 56.dp.toPx(), cy), 1.4.dp.toPx(), StrokeCap.Round)

        // Tilting artificial horizon bar
        val radians = Math.toRadians(rollRad.toDouble())
        val dx = kotlin.math.cos(radians).toFloat()
        val dy = kotlin.math.sin(radians).toFloat()
        val barCy = cy + pitchOffsetY
        drawLine(
            color = activeColor,
            start = Offset(cx - dx * halfWing, barCy - dy * halfWing),
            end = Offset(cx - dx * gap, barCy - dy * gap),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = activeColor,
            start = Offset(cx + dx * gap, barCy + dy * gap),
            end = Offset(cx + dx * halfWing, barCy + dy * halfWing),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = activeColor,
            radius = if (horizon.isLevel) 3.5.dp.toPx() else 2.2.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}

@Composable
fun LiveHistogramOverlay(
    bins: List<Float>,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .width(114.dp)
            .height(50.dp),
        shape = RoundedCornerShape(14.dp),
        elevation = 8.dp,
        tintTop = GlassColors.GlassDarkTop,
        tintBottom = GlassColors.GlassDarkBottom,
        rimColor = GlassColors.RimSilver
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (bins.size < 2) return@Canvas
                val stepX = size.width / (bins.size - 1)
                val fillPath = Path().apply {
                    moveTo(0f, size.height)
                    bins.forEachIndexed { idx, value ->
                        val x = idx * stepX
                        val y = size.height * (1f - value.coerceIn(0.02f, 1f))
                        lineTo(x, y)
                    }
                    lineTo(size.width, size.height)
                    close()
                }
                val strokePath = Path().apply {
                    bins.forEachIndexed { idx, value ->
                        val x = idx * stepX
                        val y = size.height * (1f - value.coerceIn(0.02f, 1f))
                        if (idx == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    )
                )
                drawPath(
                    path = strokePath,
                    color = Color.White.copy(alpha = 0.82f),
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = "LUMA",
                fontFamily = JetBrainsMonoFont,
                fontSize = 7.sp,
                fontWeight = FontWeight.Medium,
                color = GlassColors.TextSecondary.copy(alpha = 0.8f),
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
    }
}

@Composable
fun TapToFocusReticle(
    reticle: FocusReticleState,
    exposureIndex: Int,
    exposureMin: Int,
    exposureMax: Int,
    onExposureChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val ringSizePx = with(density) { 74.dp.toPx() }
    val scale by animateFloatAsState(
        targetValue = if (reticle.visible) 1f else 1.28f,
        animationSpec = LiquidMotion.uiSpring(),
        label = "reticleScale"
    )
    val accent = if (reticle.locked) GlassColors.SpecularWhite else Color.White.copy(alpha = 0.85f)

    AnimatedVisibility(
        visible = reticle.visible,
        enter = fadeIn(LiquidMotion.uiSpring()) + scaleIn(LiquidMotion.uiSpring(), initialScale = 1.18f),
        exit = fadeOut(LiquidMotion.uiSpring()),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.offset {
                IntOffset(
                    x = (reticle.xPx - ringSizePx / 2f).roundToInt(),
                    y = (reticle.yPx - ringSizePx / 2f).roundToInt()
                )
            },
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Glowing frosted square focus ring
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .border(
                        width = 1.4.dp,
                        color = accent.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
            ) {
                // Center tick marks on 4 sides
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(width = 1.4.dp, height = 6.dp)
                        .background(accent)
                )
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .size(width = 1.4.dp, height = 6.dp)
                        .background(accent)
                )
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .size(width = 6.dp, height = 1.4.dp)
                        .background(accent)
                )
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .size(width = 6.dp, height = 1.4.dp)
                        .background(accent)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Vertical Brightness / Exposure slider
            val range = (exposureMax - exposureMin).coerceAtLeast(1)
            val norm = ((exposureIndex - exposureMin).toFloat() / range.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(92.dp)
                    .pointerInput(exposureMin, exposureMax) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            val deltaRatio = -dragAmount / size.height.toFloat()
                            val stepDelta = (deltaRatio * range * 1.4f)
                            val updated = (exposureIndex + stepDelta).roundToInt()
                                .coerceIn(exposureMin, exposureMax)
                            if (updated != exposureIndex) {
                                onExposureChange(updated)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Vertical glass track
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(74.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.35f))
                )
                // Sun thumb moving along track with 120Hz spring smoothing
                val thumbOffsetY by animateDpAsState(
                    targetValue = ((0.5f - norm) * 60f).dp,
                    animationSpec = LiquidMotion.uiSpring(),
                    label = "evThumbOffsetY"
                )
                Box(
                    modifier = Modifier
                        .offset(y = thumbOffsetY)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(GlassColors.Obsidian.copy(alpha = 0.72f))
                        .border(1.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RecordingTimerBadge(
    elapsedMs: Long,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "recPulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "recDotAlpha"
    )
    val totalSec = elapsedMs / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val formatted = "%02d:%02d".format(mins, secs)

    LiquidGlassSurface(
        modifier = modifier,
        shape = CircleShape,
        elevation = 10.dp,
        tintTop = Color(0xCC240B10),
        tintBottom = Color(0xE014060A),
        rimColor = GlassColors.RecordRed.copy(alpha = 0.78f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(GlassColors.RecordRed.copy(alpha = pulse))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatted,
                fontFamily = JetBrainsMonoFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = GlassColors.TextPrimary
            )
        }
    }
}

@Composable
fun CountdownOverlay(
    secondsRemaining: Int,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = secondsRemaining > 0,
        enter = fadeIn(tween(120)) + scaleIn(spring(dampingRatio = 0.62f, stiffness = 360f), initialScale = 1.4f),
        exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.7f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .background(GlassColors.GlassDarkTop)
                .border(1.5.dp, GlassColors.RimCrystal, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = secondsRemaining.toString(),
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.Bold,
                fontSize = 56.sp,
                color = GlassColors.TextPrimary
            )
        }
    }
}

fun formatEvLabel(index: Int, step: Float): String {
    val ev = index * step
    return if (abs(ev) < 0.05f) "0.0" else "%+.1f".format(ev)
}
