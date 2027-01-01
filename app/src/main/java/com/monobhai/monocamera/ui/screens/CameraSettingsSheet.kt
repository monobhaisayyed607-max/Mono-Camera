package com.monobhai.monocamera.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.monobhai.monocamera.data.AspectRatioOption
import com.monobhai.monocamera.data.CameraCapabilities
import com.monobhai.monocamera.data.CameraSettings
import com.monobhai.monocamera.data.GridMode
import com.monobhai.monocamera.data.VideoQualityOption
import com.monobhai.monocamera.data.WatermarkPosition
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.LiquidMotion
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont
import com.monobhai.monocamera.ui.theme.SpaceGroteskFont

@Composable
fun CameraSettingsSheet(
    settings: CameraSettings,
    capabilities: CameraCapabilities,
    onAspectRatioChange: (AspectRatioOption) -> Unit,
    onVideoQualityChange: (VideoQualityOption) -> Unit,
    onGridModeChange: (GridMode) -> Unit,
    onMirrorSelfieChange: (Boolean) -> Unit,
    onShutterSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onHistogramChange: (Boolean) -> Unit,
    onLevelerChange: (Boolean) -> Unit,
    onWatermarkEnabledChange: (Boolean) -> Unit,
    onWatermarkTextChange: (String) -> Unit,
    onWatermarkTimestampChange: (Boolean) -> Unit,
    onWatermarkPositionChange: (WatermarkPosition) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB305090F))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .navigationBarsPadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = RoundedCornerShape(30.dp),
            elevation = 24.dp,
            tintTop = GlassColors.GlassSheetTop,
            tintBottom = GlassColors.GlassSheetBottom,
            rimColor = GlassColors.RimSilver.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Drag indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Header with interactive Liquid Glass launcher icon preview
                val iconPreview = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.ic_monocamera_fg)
                } else null
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiquidGlassSurface(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_icon_preview"),
                            shape = RoundedCornerShape(14.dp),
                            elevation = 8.dp,
                            tintTop = GlassColors.GlassClearTop,
                            tintBottom = GlassColors.GlassClearBottom,
                            rimColor = GlassColors.RimCrystal,
                            interactiveEffects = true
                        ) {
                            AsyncImage(
                                model = R.drawable.ic_monocamera_fg,
                                contentDescription = stringResource(R.string.app_name),
                                placeholder = iconPreview,
                                error = iconPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.settings_title),
                                fontFamily = SpaceGroteskFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 20.sp,
                                color = GlassColors.TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.settings_subtitle),
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 12.sp,
                                color = GlassColors.TextSecondary
                            )
                        }
                    }
                    val cdClose = stringResource(R.string.cd_close_sheet)
                    LiquidGlassSurface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_close_button")
                            .semantics { contentDescription = cdClose },
                        shape = CircleShape,
                        elevation = 0.dp,
                        tintTop = Color(0x2EFFFFFF),
                        tintBottom = Color(0x14FFFFFF),
                        rimColor = GlassColors.RimSubtle,
                        onClick = onDismiss
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = GlassColors.TextPrimary,
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.Center)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Aspect Ratio section
                SectionHeader(Icons.Rounded.AspectRatio, "Photo Aspect Ratio")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AspectRatioOption.entries.forEach { option ->
                        SegmentedGlassChip(
                            label = option.label,
                            selected = settings.aspectRatio == option,
                            enabled = true,
                            onClick = { onAspectRatioChange(option) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("aspect_${option.name.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Video Quality section
                SectionHeader(Icons.Rounded.HighQuality, "Video Quality")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VideoQualityOption.entries.forEach { quality ->
                        val supported = capabilities.supportedVideoQualities.contains(quality)
                        SegmentedGlassChip(
                            label = quality.shortLabel,
                            selected = settings.videoQuality == quality,
                            enabled = supported,
                            onClick = { onVideoQualityChange(quality) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("video_quality_${quality.shortLabel.lowercase()}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Grid Style section
                SectionHeader(Icons.Rounded.GridOn, "Composition Grid")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GridMode.entries.forEach { mode ->
                        SegmentedGlassChip(
                            label = mode.label,
                            selected = settings.gridMode == mode,
                            enabled = true,
                            onClick = { onGridModeChange(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Toggle Rows
                SettingsToggleRow(
                    icon = Icons.Rounded.Flip,
                    title = "Mirror Front Selfie",
                    subtitle = "Save front captures horizontally mirrored",
                    checked = settings.mirrorFrontSelfie,
                    onCheckedChange = onMirrorSelfieChange,
                    testTag = "toggle_mirror_selfie"
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.VolumeUp,
                    title = "Shutter Sound",
                    subtitle = "Play camera shutter & recording tones",
                    checked = settings.shutterSound,
                    onCheckedChange = onShutterSoundChange,
                    testTag = "toggle_shutter_sound"
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = "Haptic Feedback",
                    subtitle = "Crisp tactile pulses on shutter & dials",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onHapticsChange,
                    testTag = "toggle_haptics"
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.Equalizer,
                    title = "Live Histogram",
                    subtitle = "Show real-time luminance curve overlay",
                    checked = settings.showHistogram,
                    onCheckedChange = onHistogramChange,
                    testTag = "toggle_histogram"
                )
                SettingsToggleRow(
                    icon = Icons.Rounded.ScreenRotation,
                    title = "Horizon Leveler",
                    subtitle = "Show dual-axis pitch & roll guide",
                    checked = settings.showLeveler,
                    onCheckedChange = onLevelerChange,
                    testTag = "toggle_leveler"
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Signature Watermark Section
                SectionHeader(Icons.Rounded.AutoAwesome, "Signature Watermark")
                Spacer(modifier = Modifier.height(6.dp))
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Stamp Captured Photos",
                    subtitle = "Add a frosted glass signature badge to photos",
                    checked = settings.watermarkEnabled,
                    onCheckedChange = onWatermarkEnabledChange,
                    testTag = "toggle_watermark"
                )

                AnimatedVisibility(
                    visible = settings.watermarkEnabled,
                    enter = fadeIn(LiquidMotion.uiSpring()) + expandVertically(LiquidMotion.uiSpring()),
                    exit = fadeOut(LiquidMotion.uiSpring()) + shrinkVertically(LiquidMotion.uiSpring())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0x18FFFFFF))
                            .border(1.dp, GlassColors.RimSubtle.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                            .padding(12.dp)
                    ) {
                        // Live miniature watermark preview
                        val previewAlign = when (settings.watermarkPosition) {
                            WatermarkPosition.BOTTOM_LEFT -> Alignment.BottomStart
                            WatermarkPosition.BOTTOM_CENTER -> Alignment.BottomCenter
                            WatermarkPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                        listOf(Color(0xFF1A2535), Color(0xFF0C121B), Color(0xFF232F40))
                                    )
                                )
                                .border(1.dp, GlassColors.RimSubtle, RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(previewAlign)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xAA0A1018))
                                    .border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(GlassColors.FrostedSilver)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = settings.watermarkText.trim().ifEmpty { "Mono Camera • 2027" },
                                            fontFamily = PlusJakartaSansFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = GlassColors.TextPrimary,
                                            maxLines = 1
                                        )
                                        if (settings.watermarkIncludeTimestamp) {
                                            Text(
                                                text = "01 Jan 2027 • 09:32",
                                                fontFamily = JetBrainsMonoFont,
                                                fontSize = 7.sp,
                                                color = GlassColors.TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = settings.watermarkText,
                            onValueChange = onWatermarkTextChange,
                            singleLine = true,
                            label = {
                                Text(
                                    text = "Signature Text",
                                    fontFamily = PlusJakartaSansFont,
                                    fontSize = 11.sp
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "Mono Camera • 2027",
                                    fontFamily = PlusJakartaSansFont,
                                    fontSize = 12.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GlassColors.RimCrystal,
                                unfocusedBorderColor = GlassColors.RimSubtle,
                                focusedTextColor = GlassColors.TextPrimary,
                                unfocusedTextColor = GlassColors.TextPrimary,
                                focusedLabelColor = GlassColors.TextPrimary,
                                unfocusedLabelColor = GlassColors.TextSecondary,
                                cursorColor = GlassColors.SpecularWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("watermark_text_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WatermarkPosition.entries.forEach { pos ->
                                SegmentedGlassChip(
                                    label = pos.label,
                                    selected = settings.watermarkPosition == pos,
                                    enabled = true,
                                    onClick = { onWatermarkPositionChange(pos) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("watermark_pos_${pos.label.lowercase()}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        SettingsToggleRow(
                            icon = Icons.Rounded.Schedule,
                            title = "Include Date & Time",
                            subtitle = "Show subtle timestamp under signature",
                            checked = settings.watermarkIncludeTimestamp,
                            onCheckedChange = onWatermarkTimestampChange,
                            testTag = "toggle_watermark_timestamp"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Reset + Footer
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_reset_button"),
                    shape = RoundedCornerShape(16.dp),
                    elevation = 0.dp,
                    tintTop = Color(0x26FFFFFF),
                    tintBottom = Color(0x10FFFFFF),
                    rimColor = GlassColors.RimSubtle,
                    onClick = onReset
                ) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = GlassColors.TextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Reset Defaults",
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = GlassColors.TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Mono Camera • v1.0.0.0 • Saved to DCIM/MonoCamera",
                    fontFamily = JetBrainsMonoFont,
                    fontSize = 10.sp,
                    color = GlassColors.TextMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GlassColors.TextPrimary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontFamily = PlusJakartaSansFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = GlassColors.TextPrimary
        )
    }
}

@Composable
private fun SegmentedGlassChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tintTop by animateColorAsState(
        targetValue = if (selected) GlassColors.GlassActiveTop else Color(0x16FFFFFF),
        animationSpec = LiquidMotion.uiSpring(),
        label = "chipTop"
    )
    val tintBottom by animateColorAsState(
        targetValue = if (selected) GlassColors.GlassActiveBottom else Color(0x0AFFFFFF),
        animationSpec = LiquidMotion.uiSpring(),
        label = "chipBottom"
    )
    val rimColor by animateColorAsState(
        targetValue = if (selected) GlassColors.RimCrystal else GlassColors.RimSubtle,
        animationSpec = LiquidMotion.uiSpring(),
        label = "chipRim"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            !enabled -> GlassColors.TextMuted.copy(alpha = 0.45f)
            selected -> GlassColors.TextPrimary
            else -> GlassColors.TextSecondary
        },
        animationSpec = LiquidMotion.uiSpring(),
        label = "chipText"
    )
    LiquidGlassSurface(
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        elevation = if (selected) 4.dp else 0.dp,
        tintTop = tintTop,
        tintBottom = tintBottom,
        rimColor = rimColor,
        sheenAlpha = if (selected) 0.24f else 0.06f,
        onClick = if (enabled) onClick else null
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFont,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.sp,
            color = textColor,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val iconBg by animateColorAsState(
        targetValue = if (checked) Color(0x36FFFFFF) else Color(0x1CFFFFFF),
        animationSpec = LiquidMotion.uiSpring(),
        label = "toggleIconBg"
    )
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        elevation = 0.dp,
        tintTop = Color(0x1AFFFFFF),
        tintBottom = Color(0x0CFFFFFF),
        rimColor = GlassColors.RimSubtle.copy(alpha = 0.62f),
        sheenAlpha = 0.14f,
        pressScale = 0.98f,
        onClick = { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) GlassColors.TextPrimary else GlassColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = GlassColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFont,
                    fontSize = 11.sp,
                    color = GlassColors.TextSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = GlassColors.Obsidian,
                    checkedTrackColor = GlassColors.SpecularWhite,
                    uncheckedThumbColor = GlassColors.TextSecondary,
                    uncheckedTrackColor = Color(0x2EFFFFFF),
                    uncheckedBorderColor = GlassColors.RimSubtle
                )
            )
        }
    }
}
