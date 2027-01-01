package com.monobhai.monocamera.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Shared 120Hz spring choreography used across all Mono Camera controls.
 */
object LiquidMotion {
    fun <T> uiSpring() = spring<T>(dampingRatio = 0.68f, stiffness = 360f)
    fun <T> glideSpring() = spring<T>(dampingRatio = 0.70f, stiffness = 360f)
    fun <T> pressSpring() = spring<T>(dampingRatio = 0.68f, stiffness = 360f)
    fun <T> rippleSpring() = spring<T>(dampingRatio = 0.86f, stiffness = 210f)
    fun <T> sheenDecaySpring() = spring<T>(dampingRatio = 0.74f, stiffness = 260f)
}

/**
 * Pure colorless iOS 3D Liquid Glass palette.
 * Strictly clear white/silver refraction with neutral optical scrims;
 * crimson is reserved exclusively for active Video recording states.
 */
object GlassColors {
    val Obsidian = Color(0xFF06080B)
    val BgTop = Color(0xFF0B0D11)
    val BgBottom = Color(0xFF13171D)
    val SurfaceDark = Color(0xFF0E1116)

    // Balanced clear colorless frosted glass fills
    val GlassClearTop = Color(0x36FFFFFF)
    val GlassClearBottom = Color(0x12FFFFFF)
    val GlassDarkTop = Color(0x5212161C)
    val GlassDarkBottom = Color(0x6E080A0E)
    val GlassActiveTop = Color(0x4DFFFFFF)
    val GlassActiveBottom = Color(0x1FFFFFFF)
    val GlassSheetTop = Color(0xD612151B)
    val GlassSheetBottom = Color(0xE8080A0E)

    // Luminous white & silver edge refraction
    val RimCrystal = Color(0xB8FFFFFF)
    val RimSilver = Color(0x8AFFFFFF)
    val RimSubtle = Color(0x42FFFFFF)
    val SpecularWhite = Color(0xFFFFFFFF)
    val FrostedSilver = Color(0xFFE1E6EE)

    // Crimson reserved exclusively for Video recording
    val RecordRed = Color(0xFFFF3B4E)
    val RecordRedGlow = Color(0x99FF2A40)
    val RecordRedDeep = Color(0xFFB81428)

    // Pure monochrome neutral typography inks
    val TextPrimary = Color(0xFFFAFBFE)
    val TextSecondary = Color(0xFFD2D8E2)
    val TextMuted = Color(0xFF9AA4B2)
}

val SpaceGroteskFont = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold)
)

val PlusJakartaSansFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

val MonoCameraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
        color = GlassColors.TextPrimary
    ),
    headlineSmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = GlassColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = GlassColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = GlassColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = GlassColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = GlassColors.TextSecondary
    )
)

private val MonoCameraColorScheme = darkColorScheme(
    primary = GlassColors.TextPrimary,
    onPrimary = GlassColors.Obsidian,
    secondary = GlassColors.FrostedSilver,
    onSecondary = GlassColors.Obsidian,
    background = GlassColors.Obsidian,
    onBackground = GlassColors.TextPrimary,
    surface = GlassColors.SurfaceDark,
    onSurface = GlassColors.TextPrimary,
    surfaceVariant = Color(0xFF1A1E26),
    onSurfaceVariant = GlassColors.TextSecondary,
    error = GlassColors.RecordRed
)

@Composable
fun MonoCameraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonoCameraColorScheme,
        typography = MonoCameraTypography,
        content = content
    )
}

/**
 * Pure Colorless 3D Liquid Glass surface featuring:
 * - Balanced clear translucent refraction over live camera preview
 * - Crisp 1dp luminous multi-stop white/silver rim border
 * - Subtle top-edge specular sheen
 * - 120Hz spring press-scale bounce (dampingRatio = 0.68f, stiffness = 360f)
 * - Dynamic expanding radial touch ripple + gliding specular edge reflection on press/drag
 */
private class GlassAnimJobs(
    var ripple: Job? = null,
    var sheen: Job? = null
)

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    elevation: Dp = 14.dp,
    tintTop: Color = GlassColors.GlassDarkTop,
    tintBottom: Color = GlassColors.GlassDarkBottom,
    rimColor: Color = GlassColors.RimSilver,
    sheenAlpha: Float = 0.28f,
    interactiveEffects: Boolean = false,
    scaleOnPress: Boolean = true,
    pressScale: Float = 0.94f,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    var isPointerDown by remember { mutableStateOf(false) }
    var touchPos by remember { mutableStateOf(Offset.Unspecified) }
    val rippleProgress = remember { Animatable(0f) }
    val sheenOpacity = remember { Animatable(0f) }
    val animJobs = remember { GlassAnimJobs() }
    val hasEffects = onClick != null || interactiveEffects

    LaunchedEffect(hasEffects) {
        if (!hasEffects) {
            isPointerDown = false
            animJobs.sheen?.cancel()
            animJobs.ripple?.cancel()
            sheenOpacity.snapTo(0f)
            rippleProgress.snapTo(0f)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if ((isPointerDown || isPressed) && hasEffects && scaleOnPress) pressScale else 1f,
        animationSpec = LiquidMotion.pressSpring(),
        label = "liquidGlassSpring"
    )

    val pointerModifier = if (hasEffects) {
        Modifier.pointerInput(hasEffects) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                isPointerDown = true
                touchPos = down.position
                animJobs.ripple?.cancel()
                animJobs.sheen?.cancel()
                animJobs.ripple = scope.launch {
                    rippleProgress.snapTo(0.05f)
                    rippleProgress.animateTo(1.25f, LiquidMotion.rippleSpring())
                }
                animJobs.sheen = scope.launch {
                    sheenOpacity.snapTo(1f)
                }

                try {
                    do {
                        val event = awaitPointerEvent()
                        val active = event.changes.firstOrNull { it.id == down.id }
                        if (active != null) {
                            touchPos = active.position
                        }
                    } while (event.changes.any { it.pressed })
                } finally {
                    isPointerDown = false
                    animJobs.sheen?.cancel()
                    animJobs.sheen = scope.launch {
                        sheenOpacity.animateTo(0f, LiquidMotion.sheenDecaySpring())
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.44f),
                spotColor = Color.Black.copy(alpha = 0.38f)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(tintTop, tintBottom)))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        rimColor,
                        rimColor.copy(alpha = rimColor.alpha * 0.38f),
                        rimColor.copy(alpha = rimColor.alpha * 0.72f)
                    )
                ),
                shape = shape
            )
            .drawWithContent {
                drawContent()

                // Subtle curved top-edge specular sheen
                if (sheenAlpha > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = sheenAlpha),
                                Color.White.copy(alpha = sheenAlpha * 0.22f),
                                Color.Transparent
                            ),
                            endY = size.height * 0.46f
                        )
                    )
                    // Inner bottom rebound refraction line
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = sheenAlpha * 0.32f)
                            ),
                            startY = size.height * 0.72f,
                            endY = size.height
                        )
                    )
                }

                // Dynamic gliding specular reflection + radial touch ripple
                val fade = sheenOpacity.value
                val prog = rippleProgress.value
                if (touchPos != Offset.Unspecified && (fade > 0.01f || prog in 0.01f..1.24f)) {
                    val maxR = size.maxDimension * 0.95f
                    if (fade > 0.01f) {
                        // Gliding specular highlight tracking exact finger/drag position
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.42f * fade),
                                    Color.White.copy(alpha = 0.14f * fade),
                                    Color.Transparent
                                ),
                                center = touchPos,
                                radius = maxR * 0.78f
                            ),
                            center = touchPos,
                            radius = maxR * 0.78f
                        )
                        // Subtle edge sheen streak gliding across curved top edge toward touch X
                        val edgeX = touchPos.x.coerceIn(0f, size.width)
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.78f * fade),
                                    Color.Transparent
                                ),
                                startX = edgeX - size.width * 0.4f,
                                endX = edgeX + size.width * 0.4f
                            ),
                            start = Offset(0f, 1.dp.toPx()),
                            end = Offset(size.width, 1.dp.toPx()),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }

                    // Soft expanding liquid radial ripple + inner glow
                    if (prog in 0.01f..1.24f) {
                        val rippleRadius = (maxR * 0.16f) + (maxR * 0.78f * prog.coerceAtMost(1.05f))
                        val rippleAlpha = ((1.24f - prog) / 1.24f).coerceIn(0f, 1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.18f * rippleAlpha),
                                    Color.Transparent
                                ),
                                center = touchPos,
                                radius = rippleRadius
                            ),
                            radius = rippleRadius,
                            center = touchPos
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.46f * rippleAlpha),
                            radius = rippleRadius,
                            center = touchPos,
                            style = Stroke(width = 1.8.dp.toPx())
                        )
                    }
                }
            }
            .then(pointerModifier)
            .then(clickableModifier),
        content = content
    )
}
