package com.monobhai.monocamera.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.QrCode2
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monobhai.monocamera.data.ScanResult
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.LiquidMotion
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont

@Composable
fun ScannerReticleOverlay(
    hasResult: Boolean,
    modifier: Modifier = Modifier
) {
    val sweep by rememberInfiniteTransition(label = "scanLaser").animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanSweepY"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassSurface(
            shape = CircleShape,
            elevation = 8.dp,
            tintTop = GlassColors.GlassDarkTop,
            tintBottom = GlassColors.GlassDarkBottom,
            rimColor = GlassColors.RimSilver
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = null,
                    tint = GlassColors.TextPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (hasResult) "Code Detected" else "Point at QR code or barcode",
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = GlassColors.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .size(228.dp)
                .testTag("scanner_reticle_frame")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cornerLen = 30.dp.toPx()
                val stroke = 3.dp.toPx()
                val color = if (hasResult) GlassColors.SpecularWhite else Color.White.copy(alpha = 0.88f)
                val pad = 4.dp.toPx()
                val w = size.width
                val h = size.height

                // Faint frosted frame outline
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.16f),
                    topLeft = Offset(pad, pad),
                    size = androidx.compose.ui.geometry.Size(w - pad * 2, h - pad * 2),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
                )

                // Top-left L bracket
                drawLine(color, Offset(pad, pad + cornerLen), Offset(pad, pad), stroke, StrokeCap.Round)
                drawLine(color, Offset(pad, pad), Offset(pad + cornerLen, pad), stroke, StrokeCap.Round)
                // Top-right L bracket
                drawLine(color, Offset(w - pad - cornerLen, pad), Offset(w - pad, pad), stroke, StrokeCap.Round)
                drawLine(color, Offset(w - pad, pad), Offset(w - pad, pad + cornerLen), stroke, StrokeCap.Round)
                // Bottom-left L bracket
                drawLine(color, Offset(pad, h - pad - cornerLen), Offset(pad, h - pad), stroke, StrokeCap.Round)
                drawLine(color, Offset(pad, h - pad), Offset(pad + cornerLen, h - pad), stroke, StrokeCap.Round)
                // Bottom-right L bracket
                drawLine(color, Offset(w - pad - cornerLen, h - pad), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
                drawLine(color, Offset(w - pad, h - pad), Offset(w - pad, h - pad - cornerLen), stroke, StrokeCap.Round)

                // Animated pure white scanning laser line
                if (!hasResult) {
                    val y = pad + (h - pad * 2) * sweep
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.72f),
                                Color.White,
                                Color.White.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(pad + 12.dp.toPx(), y),
                        end = Offset(w - pad - 12.dp.toPx(), y),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun ScanResultCard(
    result: ScanResult?,
    onOpenUrl: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = result != null,
        enter = fadeIn(LiquidMotion.uiSpring()) + slideInVertically(LiquidMotion.uiSpring()) { it / 3 },
        exit = fadeOut(LiquidMotion.uiSpring()) + slideOutVertically(LiquidMotion.uiSpring()) { it / 3 },
        modifier = modifier
    ) {
        result?.let { scan ->
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 8.dp)
                    .testTag("scan_result_card"),
                shape = RoundedCornerShape(22.dp),
                elevation = 18.dp,
                tintTop = GlassColors.GlassSheetTop,
                tintBottom = GlassColors.GlassSheetBottom,
                rimColor = if (scan.isUrl) GlassColors.RimCrystal else GlassColors.RimSilver
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (scan.isUrl) Color(0x36FFFFFF) else Color(0x20FFFFFF))
                                    .border(
                                        1.dp,
                                        if (scan.isUrl) GlassColors.RimCrystal else GlassColors.RimSubtle,
                                        CircleShape
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (scan.isUrl) {
                                        Icon(
                                            imageVector = Icons.Rounded.Link,
                                            contentDescription = null,
                                            tint = GlassColors.TextPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (scan.isUrl) "${scan.formatLabel} • LINK" else scan.formatLabel,
                                        fontFamily = JetBrainsMonoFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.sp,
                                        color = GlassColors.TextPrimary
                                    )
                                }
                            }
                        }
                        LiquidGlassSurface(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("scan_dismiss_button"),
                            shape = CircleShape,
                            elevation = 0.dp,
                            tintTop = Color.Transparent,
                            tintBottom = Color.Transparent,
                            rimColor = Color.Transparent,
                            sheenAlpha = 0f,
                            onClick = onDismiss
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Scan again",
                                tint = GlassColors.TextSecondary,
                                modifier = Modifier
                                    .size(18.dp)
                                    .align(Alignment.Center)
                            )
                        }
                    }

                    Text(
                        text = scan.displayValue,
                        fontFamily = if (scan.isUrl) JetBrainsMonoFont else PlusJakartaSansFont,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = GlassColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (scan.isUrl) {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("scan_open_url_button"),
                                shape = CircleShape,
                                elevation = 4.dp,
                                tintTop = GlassColors.GlassActiveTop,
                                tintBottom = GlassColors.GlassActiveBottom,
                                rimColor = GlassColors.RimCrystal,
                                onClick = { onOpenUrl(scan.rawValue) }
                            ) {
                                Row(
                                    modifier = Modifier.align(Alignment.Center),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInBrowser,
                                        contentDescription = null,
                                        tint = GlassColors.TextPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Open URL",
                                        fontFamily = PlusJakartaSansFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = GlassColors.TextPrimary
                                    )
                                }
                            }
                        }

                        LiquidGlassSurface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_copy_button"),
                            shape = CircleShape,
                            elevation = 0.dp,
                            tintTop = Color(0x32FFFFFF),
                            tintBottom = Color(0x16FFFFFF),
                            rimColor = GlassColors.RimSilver.copy(alpha = 0.6f),
                            onClick = { onCopy(scan.rawValue) }
                        ) {
                            Row(
                                modifier = Modifier.align(Alignment.Center),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = GlassColors.TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Copy",
                                    fontFamily = PlusJakartaSansFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = GlassColors.TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
