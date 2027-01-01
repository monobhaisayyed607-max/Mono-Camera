package com.monobhai.monocamera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.monobhai.monocamera.data.CameraMode
import com.monobhai.monocamera.data.CapturedMedia
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.LiquidMotion
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private val ZoomStops: List<Pair<String, Float>> = listOf(
    "0.5x" to 0.5f,
    "1x" to 1f,
    "2x" to 2f,
    "5x" to 5f
)

/**
 * Pure colorless 3D Liquid Glass zoom pill bar with a single continuous gliding
 * frosted circle indicator that springs smoothly between zoom levels.
 */
@Composable
fun ZoomPillBar(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onSelectZoom: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeIndex = when {
        currentZoom < 0.85f -> 0
        currentZoom < 1.50f -> 1
        currentZoom < 3.80f -> 2
        else -> 3
    }
    val itemSize = 48.dp
    val itemGap = 2.dp
    val stepWidth = itemSize + itemGap
    val indicatorOffsetX by animateDpAsState(
        targetValue = stepWidth * activeIndex,
        animationSpec = LiquidMotion.glideSpring(),
        label = "zoomIndicatorX"
    )

    LiquidGlassSurface(
        modifier = modifier,
        shape = CircleShape,
        elevation = 12.dp,
        tintTop = GlassColors.GlassDarkTop,
        tintBottom = GlassColors.GlassDarkBottom,
        rimColor = GlassColors.RimSilver,
        interactiveEffects = true,
        scaleOnPress = false
    ) {
        Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
            // Single fluidly gliding frosted glass active circle
            LiquidGlassSurface(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .size(itemSize),
                shape = CircleShape,
                elevation = 6.dp,
                tintTop = GlassColors.GlassActiveTop,
                tintBottom = GlassColors.GlassActiveBottom,
                rimColor = GlassColors.RimCrystal,
                sheenAlpha = 0.30f
            ) {}

            Row(
                horizontalArrangement = Arrangement.spacedBy(itemGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZoomStops.forEachIndexed { idx, (label, target) ->
                    val isSelected = idx == activeIndex
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) GlassColors.TextPrimary
                        else GlassColors.TextSecondary.copy(alpha = 0.85f),
                        animationSpec = LiquidMotion.uiSpring(),
                        label = "zoomText"
                    )
                    val displayText = if (isSelected && abs(currentZoom - target) >= 0.15f) {
                        "%.1fx".format(currentZoom.coerceIn(minZoom, maxZoom))
                    } else label

                    LiquidGlassSurface(
                        modifier = Modifier
                            .size(itemSize)
                            .testTag("zoom_pill_${label.replace('.', '_')}"),
                        shape = CircleShape,
                        elevation = 0.dp,
                        tintTop = Color.Transparent,
                        tintBottom = Color.Transparent,
                        rimColor = Color.Transparent,
                        sheenAlpha = 0f,
                        onClick = { onSelectZoom(target) }
                    ) {
                        Box(modifier = Modifier.align(Alignment.Center)) {
                            Text(
                                text = displayText,
                                fontFamily = JetBrainsMonoFont,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = if (displayText.length > 3) 10.sp else 11.sp,
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Pure colorless 3D Liquid Glass mode dock with a single continuous gliding
 * pill lens that travels smoothly across Night / Portrait / Photo / Video / Pro / Scan.
 */
@Composable
fun ModeDockBar(
    activeMode: CameraMode,
    isRecording: Boolean,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val modes = CameraMode.entries
    val activeIndex = modes.indexOf(activeMode).coerceAtLeast(0)
    val isVideoActive = activeMode == CameraMode.VIDEO

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        shape = CircleShape,
        elevation = 14.dp,
        tintTop = GlassColors.GlassDarkTop,
        tintBottom = GlassColors.GlassDarkBottom,
        rimColor = GlassColors.RimSilver,
        interactiveEffects = true,
        scaleOnPress = false
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp)
        ) {
            val slotWidth = maxWidth / modes.size.toFloat()
            val indicatorOffsetX by animateDpAsState(
                targetValue = slotWidth * activeIndex,
                animationSpec = LiquidMotion.glideSpring(),
                label = "modeIndicatorX"
            )
            val indicatorTop by animateColorAsState(
                targetValue = if (isVideoActive && isRecording) GlassColors.RecordRed.copy(alpha = 0.28f)
                else GlassColors.GlassActiveTop,
                animationSpec = LiquidMotion.uiSpring(),
                label = "modeIndTop"
            )
            val indicatorBottom by animateColorAsState(
                targetValue = if (isVideoActive && isRecording) GlassColors.RecordRedDeep.copy(alpha = 0.16f)
                else GlassColors.GlassActiveBottom,
                animationSpec = LiquidMotion.uiSpring(),
                label = "modeIndBottom"
            )
            val indicatorRim by animateColorAsState(
                targetValue = if (isVideoActive && isRecording) GlassColors.RecordRed.copy(alpha = 0.8f)
                else GlassColors.RimCrystal,
                animationSpec = LiquidMotion.uiSpring(),
                label = "modeIndRim"
            )

            // Single continuous gliding 3D glass pill indicator
            LiquidGlassSurface(
                modifier = Modifier
                    .offset(x = indicatorOffsetX)
                    .width(slotWidth)
                    .height(48.dp),
                shape = CircleShape,
                elevation = 6.dp,
                tintTop = indicatorTop,
                tintBottom = indicatorBottom,
                rimColor = indicatorRim,
                sheenAlpha = 0.30f
            ) {}

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                modes.forEach { mode ->
                    val selected = mode == activeMode
                    val dotColor = when {
                        selected && mode == CameraMode.VIDEO -> GlassColors.RecordRed
                        selected -> GlassColors.SpecularWhite
                        else -> Color.Transparent
                    }
                    val textColor by animateColorAsState(
                        targetValue = if (selected) GlassColors.TextPrimary
                        else GlassColors.TextSecondary.copy(alpha = 0.78f),
                        animationSpec = LiquidMotion.uiSpring(),
                        label = "modeText"
                    )
                    val dotScale by animateFloatAsState(
                        targetValue = if (selected) 1f else 0f,
                        animationSpec = LiquidMotion.uiSpring(),
                        label = "modeDotScale"
                    )

                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mode_tab_${mode.name.lowercase()}"),
                        shape = CircleShape,
                        elevation = 0.dp,
                        tintTop = Color.Transparent,
                        tintBottom = Color.Transparent,
                        rimColor = Color.Transparent,
                        sheenAlpha = 0f,
                        onClick = if (!isRecording) { { onSelectMode(mode) } } else null
                    ) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = mode.label,
                                fontFamily = PlusJakartaSansFont,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 11.sp,
                                color = textColor,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(4.dp)
                                    .graphicsLayer {
                                        scaleX = dotScale
                                        scaleY = dotScale
                                        alpha = dotScale
                                    }
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BottomShutterRow(
    lastCapture: CapturedMedia?,
    isVideoMode: Boolean,
    isScanMode: Boolean,
    isScanTorchOn: Boolean,
    isRecording: Boolean,
    isCapturing: Boolean,
    isFrontCamera: Boolean,
    audioAmplitude: Float,
    isAudioActive: Boolean,
    onThumbnailClick: () -> Unit,
    onShutterClick: () -> Unit,
    onScanTorchClick: () -> Unit,
    onFlipClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var flipTurns by remember { mutableFloatStateOf(0f) }
    val rotation by animateFloatAsState(
        targetValue = flipTurns,
        animationSpec = LiquidMotion.uiSpring(),
        label = "flipRotation"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Clear frosted rounded glass last-photo thumbnail preview
        val cdLastCapture = stringResource(R.string.cd_last_capture)
        LiquidGlassSurface(
            modifier = Modifier
                .size(58.dp)
                .testTag("gallery_thumbnail_button")
                .semantics { contentDescription = cdLastCapture },
            shape = RoundedCornerShape(18.dp),
            elevation = 14.dp,
            tintTop = GlassColors.GlassDarkTop,
            tintBottom = GlassColors.GlassDarkBottom,
            rimColor = GlassColors.RimSilver,
            onClick = onThumbnailClick
        ) {
            if (lastCapture != null) {
                AsyncImage(
                    model = lastCapture.uri,
                    contentDescription = cdLastCapture,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (lastCapture.isVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0x99080A0E))
                            .border(1.dp, GlassColors.RimCrystal, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = GlassColors.SpecularWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.Camera,
                    contentDescription = null,
                    tint = GlassColors.TextPrimary.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(26.dp)
                        .align(Alignment.Center)
                )
            }
        }

        // Center: Pure 3D Liquid Glass Shutter Ring OR Crystal Torch Button in Scan mode
        if (isScanMode) {
            LiquidGlassSurface(
                modifier = Modifier
                    .size(72.dp)
                    .testTag("scan_torch_button")
                    .semantics {
                        contentDescription = if (isScanTorchOn) "Turn off flashlight" else "Turn on flashlight"
                    },
                shape = CircleShape,
                elevation = 16.dp,
                tintTop = if (isScanTorchOn) GlassColors.GlassActiveTop else GlassColors.GlassDarkTop,
                tintBottom = if (isScanTorchOn) GlassColors.GlassActiveBottom else GlassColors.GlassDarkBottom,
                rimColor = if (isScanTorchOn) GlassColors.RimCrystal else GlassColors.RimSilver,
                onClick = onScanTorchClick
            ) {
                Icon(
                    imageVector = if (isScanTorchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                    contentDescription = null,
                    tint = GlassColors.TextPrimary,
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.Center)
                )
            }
        } else {
            val cdShutter = when {
                isRecording -> stringResource(R.string.cd_shutter_stop)
                isVideoMode -> stringResource(R.string.cd_shutter_record)
                else -> stringResource(R.string.cd_shutter_photo)
            }
            LiquidGlassShutterButton(
                isVideoMode = isVideoMode,
                isRecording = isRecording,
                isCapturing = isCapturing,
                audioAmplitude = audioAmplitude,
                isAudioActive = isAudioActive,
                onClick = onShutterClick,
                modifier = Modifier
                    .testTag("shutter_button")
                    .semantics { contentDescription = cdShutter }
            )
        }

        // Right: Pure colorless frosted glass Front/Rear Camera Flip button
        val cdFlip = stringResource(R.string.cd_flip_camera)
        LiquidGlassSurface(
            modifier = Modifier
                .size(58.dp)
                .testTag("flip_camera_button")
                .semantics { contentDescription = cdFlip },
            shape = CircleShape,
            elevation = 14.dp,
            tintTop = if (isFrontCamera) GlassColors.GlassActiveTop else GlassColors.GlassDarkTop,
            tintBottom = if (isFrontCamera) GlassColors.GlassActiveBottom else GlassColors.GlassDarkBottom,
            rimColor = if (isFrontCamera) GlassColors.RimCrystal else GlassColors.RimSilver,
            onClick = {
                if (!isRecording) {
                    flipTurns += 180f
                    onFlipClick()
                }
            }
        ) {
            Icon(
                imageVector = Icons.Rounded.FlipCameraAndroid,
                contentDescription = null,
                tint = GlassColors.TextPrimary,
                modifier = Modifier
                    .size(26.dp)
                    .align(Alignment.Center)
                    .graphicsLayer { rotationZ = rotation }
            )
        }
    }
}

@Composable
private fun LiquidGlassShutterButton(
    isVideoMode: Boolean,
    isRecording: Boolean,
    isCapturing: Boolean,
    audioAmplitude: Float,
    isAudioActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var isPointerDown by remember { mutableStateOf(false) }
    var touchPos by remember { mutableStateOf(Offset.Unspecified) }
    val rippleProgress = remember { Animatable(0f) }
    val sheenOpacity = remember { Animatable(0f) }

    val outerScale by animateFloatAsState(
        targetValue = if (isPointerDown || isPressed || isCapturing) 0.90f else 1f,
        animationSpec = LiquidMotion.pressSpring(),
        label = "shutterOuterScale"
    )
    val innerSize by animateDpAsState(
        targetValue = if (isRecording) 30.dp else 56.dp,
        animationSpec = LiquidMotion.uiSpring(),
        label = "shutterInnerSize"
    )
    val innerCorner by animateDpAsState(
        targetValue = if (isRecording) 8.dp else 28.dp,
        animationSpec = LiquidMotion.uiSpring(),
        label = "shutterInnerCorner"
    )
    val outerRimColor by animateColorAsState(
        targetValue = if (isVideoMode || isRecording) GlassColors.RecordRed else GlassColors.SpecularWhite,
        animationSpec = LiquidMotion.uiSpring(),
        label = "shutterRim"
    )
    val coreBrush = if (isVideoMode || isRecording) {
        Brush.verticalGradient(listOf(Color(0xFFFF5968), GlassColors.RecordRed, GlassColors.RecordRedDeep))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE7ECF3), Color(0xFFC5CFD9)))
    }

    Box(
        modifier = modifier.size(82.dp),
        contentAlignment = Alignment.Center
    ) {
        // Real-time circular audio waveform overlay during Video recording
        AnimatedVisibility(
            visible = isRecording,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220))
        ) {
            LiveAudioWaveformHalo(
                amplitude = audioAmplitude,
                isAudioActive = isAudioActive,
                modifier = Modifier
                    .requiredSize(128.dp)
                    .testTag("recording_audio_waveform")
            )
        }

        Box(
            modifier = Modifier
                .size(82.dp)
                .graphicsLayer {
                    scaleX = outerScale
                    scaleY = outerScale
                }
                .shadow(
                    elevation = if (isVideoMode || isRecording) 20.dp else 18.dp,
                    shape = CircleShape,
                    ambientColor = if (isVideoMode || isRecording) GlassColors.RecordRedGlow else Color.Black.copy(alpha = 0.52f),
                    spotColor = if (isVideoMode || isRecording) GlassColors.RecordRedGlow else Color.Black.copy(alpha = 0.48f)
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x46FFFFFF), Color(0x18FFFFFF), Color(0x32FFFFFF))
                    )
                )
                .border(
                    width = 3.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            outerRimColor.copy(alpha = 0.98f),
                            outerRimColor.copy(alpha = 0.54f),
                            outerRimColor.copy(alpha = 0.88f)
                        )
                    ),
                    shape = CircleShape
                )
                .drawWithContent {
                    drawContent()
                    // Specular top curved sheen
                    drawCircle(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.48f), Color.Transparent),
                            endY = size.height * 0.46f
                        ),
                        radius = size.minDimension * 0.48f
                    )
                    // Dynamic gliding specular reflection + spring radial ripple on shutter press
                    val fade = sheenOpacity.value
                    val prog = rippleProgress.value
                    if (touchPos != Offset.Unspecified && fade > 0.01f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.45f * fade),
                                    Color.White.copy(alpha = 0.14f * fade),
                                    Color.Transparent
                                ),
                                center = touchPos,
                                radius = size.minDimension * 0.65f
                            ),
                            center = touchPos,
                            radius = size.minDimension * 0.65f
                        )
                    }
                    if (touchPos != Offset.Unspecified && prog in 0.01f..1.24f) {
                        val alpha = ((1.24f - prog) / 1.24f).coerceIn(0f, 1f)
                        val r = size.minDimension * (0.20f + 0.45f * prog.coerceAtMost(1.05f))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f * alpha),
                                    Color.Transparent
                                ),
                                center = touchPos,
                                radius = r
                            ),
                            radius = r,
                            center = touchPos
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.58f * alpha),
                            radius = r,
                            center = touchPos,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
                .pointerInput(Unit) {
                    var rippleJob: kotlinx.coroutines.Job? = null
                    var sheenJob: kotlinx.coroutines.Job? = null
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        isPointerDown = true
                        touchPos = down.position
                        rippleJob?.cancel()
                        sheenJob?.cancel()
                        rippleJob = scope.launch {
                            rippleProgress.snapTo(0.05f)
                            rippleProgress.animateTo(1.25f, LiquidMotion.rippleSpring())
                        }
                        sheenJob = scope.launch {
                            sheenOpacity.snapTo(1f)
                        }
                        try {
                            do {
                                val event = awaitPointerEvent()
                                event.changes.firstOrNull { it.id == down.id }?.let { touchPos = it.position }
                            } while (event.changes.any { it.pressed })
                        } finally {
                            isPointerDown = false
                            sheenJob?.cancel()
                            sheenJob = scope.launch {
                                sheenOpacity.animateTo(0f, LiquidMotion.sheenDecaySpring())
                            }
                        }
                    }
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(innerSize)
                    .shadow(6.dp, RoundedCornerShape(innerCorner))
                    .clip(RoundedCornerShape(innerCorner))
                    .background(coreBrush)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(innerCorner)
                    )
            )
        }
    }
}

/**
 * Pure silver/white circular waveform around the active video record button
 * shifting cleanly to crimson on loud live peaks (driven by CameraX AudioStats).
 */
@Composable
private fun LiveAudioWaveformHalo(
    amplitude: Float,
    isAudioActive: Boolean,
    modifier: Modifier = Modifier
) {
    val normalizedTarget = if (isAudioActive) {
        amplitude.coerceIn(0f, 1f).toDouble().pow(0.55).toFloat()
    } else {
        0f
    }
    val smoothedLevel by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = LiquidMotion.uiSpring(),
        label = "audioLevel"
    )
    val phase by rememberInfiniteTransition(label = "wavePhase").animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveRotationPhase"
    )

    Canvas(modifier = modifier) {
        val barCount = 36
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = 45.dp.toPx()
        val maxBarLen = 17.dp.toPx()
        val minBarLen = 2.5.dp.toPx()
        val strokeW = 2.2.dp.toPx()

        val glowRadius = baseRadius + 4.dp.toPx() + (smoothedLevel * 6.dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    GlassColors.RecordRed.copy(alpha = 0.22f + smoothedLevel * 0.28f),
                    GlassColors.RecordRed.copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = glowRadius + 14.dp.toPx()
            ),
            radius = glowRadius + 14.dp.toPx(),
            center = Offset(cx, cy)
        )

        for (i in 0 until barCount) {
            val angle = (2.0 * PI * i / barCount) - (PI / 2.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()

            val harmonic = if (isAudioActive && smoothedLevel > 0.01f) {
                val w1 = sin(angle * 4.0 + phase).toFloat()
                val w2 = cos(angle * 7.0 - phase * 1.5f).toFloat()
                (0.45f + 0.35f * abs(w1) + 0.20f * abs(w2)).coerceIn(0.25f, 1f)
            } else {
                0f
            }

            val barLen = minBarLen + (maxBarLen * smoothedLevel * harmonic)
            val start = Offset(cx + cosA * baseRadius, cy + sinA * baseRadius)
            val end = Offset(cx + cosA * (baseRadius + barLen), cy + sinA * (baseRadius + barLen))

            val barColor = when {
                !isAudioActive -> Color.White.copy(alpha = 0.26f)
                smoothedLevel * harmonic > 0.62f -> GlassColors.RecordRed.copy(alpha = 0.94f)
                smoothedLevel * harmonic > 0.22f -> GlassColors.SpecularWhite.copy(alpha = 0.92f)
                else -> GlassColors.FrostedSilver.copy(alpha = 0.62f)
            }

            drawLine(
                color = barColor,
                start = start,
                end = end,
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun BottomControlsContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 14.dp, end = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        content()
    }
}
