package com.monobhai.monocamera.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monobhai.monocamera.data.CameraCapabilities
import com.monobhai.monocamera.data.IsoPresets
import com.monobhai.monocamera.data.NightPreset
import com.monobhai.monocamera.data.PortraitPreset
import com.monobhai.monocamera.data.ProManualState
import com.monobhai.monocamera.data.ProParameter
import com.monobhai.monocamera.data.ShutterSpeedPresetsNs
import com.monobhai.monocamera.data.WhiteBalancePreset
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.LiquidMotion
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont
import kotlin.math.roundToInt

@Composable
fun NightPresetStrip(
    activePreset: NightPreset,
    hasHardwareExt: Boolean,
    onSelect: (NightPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier.widthIn(max = 420.dp),
        shape = CircleShape,
        elevation = 10.dp,
        tintTop = GlassColors.GlassDarkTop,
        tintBottom = GlassColors.GlassDarkBottom,
        rimColor = GlassColors.RimSilver,
        interactiveEffects = true,
        scaleOnPress = false
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hasHardwareExt) {
                SmallCapabilityBadge("NIGHT+")
            }
            NightPreset.entries.forEach { preset ->
                MiniChoicePill(
                    label = preset.label,
                    selected = preset == activePreset,
                    onClick = { onSelect(preset) }
                )
            }
        }
    }
}

@Composable
fun PortraitPresetStrip(
    activePreset: PortraitPreset,
    hasHardwareExt: Boolean,
    onSelect: (PortraitPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier.widthIn(max = 420.dp),
        shape = CircleShape,
        elevation = 10.dp,
        tintTop = GlassColors.GlassDarkTop,
        tintBottom = GlassColors.GlassDarkBottom,
        rimColor = GlassColors.RimSilver,
        interactiveEffects = true,
        scaleOnPress = false
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (hasHardwareExt) {
                SmallCapabilityBadge("BOKEH")
            }
            PortraitPreset.entries.forEach { preset ->
                MiniChoicePill(
                    label = preset.label,
                    selected = preset == activePreset,
                    onClick = { onSelect(preset) }
                )
            }
        }
    }
}

@Composable
fun ProManualStrip(
    activeParam: ProParameter,
    manual: ProManualState,
    exposureIndex: Int,
    capabilities: CameraCapabilities,
    onSelectParam: (ProParameter) -> Unit,
    onIsoChange: (Int?) -> Unit,
    onShutterChange: (Long?) -> Unit,
    onWbChange: (WhiteBalancePreset) -> Unit,
    onEvChange: (Int) -> Unit,
    onFocusChange: (Float?) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .padding(horizontal = 8.dp),
        shape = RoundedCornerShape(22.dp),
        elevation = 14.dp,
        tintTop = GlassColors.GlassDarkTop,
        tintBottom = GlassColors.GlassDarkBottom,
        rimColor = GlassColors.RimSilver,
        interactiveEffects = true,
        scaleOnPress = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Parameter tabs with live readouts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProParameter.entries.forEach { param ->
                    val selected = param == activeParam
                    val valueLabel = when (param) {
                        ProParameter.ISO -> manual.iso?.toString() ?: "AUTO"
                        ProParameter.SHUTTER -> ShutterSpeedPresetsNs.firstOrNull { it.second == manual.shutterSpeedNs }?.first ?: "AUTO"
                        ProParameter.WB -> manual.whiteBalance.label
                        ProParameter.EV -> formatEvLabel(exposureIndex, capabilities.exposureStep)
                        ProParameter.FOCUS -> if (manual.manualFocusDistance == null) "AF" else "MF"
                    }
                    val tabTintTop by animateColorAsState(
                        targetValue = if (selected) GlassColors.GlassActiveTop else Color.Transparent,
                        animationSpec = LiquidMotion.uiSpring(),
                        label = "proTabTop"
                    )
                    val tabTintBottom by animateColorAsState(
                        targetValue = if (selected) GlassColors.GlassActiveBottom else Color.Transparent,
                        animationSpec = LiquidMotion.uiSpring(),
                        label = "proTabBottom"
                    )
                    val tabRim by animateColorAsState(
                        targetValue = if (selected) GlassColors.RimCrystal else Color.Transparent,
                        animationSpec = LiquidMotion.uiSpring(),
                        label = "proTabRim"
                    )
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("pro_param_${param.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        elevation = 0.dp,
                        tintTop = tabTintTop,
                        tintBottom = tabTintBottom,
                        rimColor = tabRim,
                        sheenAlpha = if (selected) 0.22f else 0f,
                        onClick = { onSelectParam(param) }
                    ) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 4.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = param.label,
                                fontFamily = JetBrainsMonoFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 9.sp,
                                color = if (selected) GlassColors.TextPrimary else GlassColors.TextMuted
                            )
                            Text(
                                text = valueLabel,
                                fontFamily = JetBrainsMonoFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = GlassColors.TextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (manual.isManualActive || exposureIndex != 0) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pro_reset_button"),
                        shape = CircleShape,
                        elevation = 0.dp,
                        tintTop = Color.Transparent,
                        tintBottom = Color.Transparent,
                        rimColor = Color.Transparent,
                        sheenAlpha = 0f,
                        onClick = onReset
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset Pro controls",
                            tint = GlassColors.TextPrimary,
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.Center)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Active parameter picker row
            AnimatedContent(
                targetState = activeParam,
                transitionSpec = {
                    (fadeIn(LiquidMotion.uiSpring()) + slideInVertically(LiquidMotion.uiSpring()) { it / 4 }) togetherWith
                        (fadeOut(LiquidMotion.uiSpring()) + slideOutVertically(LiquidMotion.uiSpring()) { -it / 4 })
                },
                label = "proParamPicker"
            ) { param ->
                when (param) {
                    ProParameter.ISO -> {
                        if (!capabilities.supportsManualSensor) {
                            Text(
                                text = "Manual ISO limited on this sensor • Auto AE active",
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 11.sp,
                                color = GlassColors.TextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IsoPresets.forEach { iso ->
                                    val label = iso?.toString() ?: "Auto"
                                    MiniChoicePill(
                                        label = label,
                                        selected = manual.iso == iso,
                                        onClick = { onIsoChange(iso) }
                                    )
                                }
                            }
                        }
                    }

                    ProParameter.SHUTTER -> {
                        if (!capabilities.supportsManualSensor) {
                            Text(
                                text = "Manual shutter limited on this sensor • Auto AE active",
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 11.sp,
                                color = GlassColors.TextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ShutterSpeedPresetsNs.forEach { (label, valueNs) ->
                                    MiniChoicePill(
                                        label = label,
                                        selected = manual.shutterSpeedNs == valueNs,
                                        onClick = { onShutterChange(valueNs) }
                                    )
                                }
                            }
                        }
                    }

                    ProParameter.WB -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WhiteBalancePreset.entries.forEach { wb ->
                                MiniChoicePill(
                                    label = wb.label,
                                    selected = manual.whiteBalance == wb,
                                    onClick = { onWbChange(wb) }
                                )
                            }
                        }
                    }

                    ProParameter.EV -> {
                        val minEv = capabilities.exposureMin.toFloat()
                        val maxEv = capabilities.exposureMax.toFloat().coerceAtLeast(minEv + 1f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatEvLabel(capabilities.exposureMin, capabilities.exposureStep),
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 10.sp,
                                color = GlassColors.TextMuted
                            )
                            Slider(
                                value = exposureIndex.toFloat().coerceIn(minEv, maxEv),
                                onValueChange = { onEvChange(it.roundToInt()) },
                                valueRange = minEv..maxEv,
                                colors = SliderDefaults.colors(
                                    thumbColor = GlassColors.SpecularWhite,
                                    activeTrackColor = GlassColors.FrostedSilver,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                text = formatEvLabel(capabilities.exposureMax, capabilities.exposureStep),
                                fontFamily = JetBrainsMonoFont,
                                fontSize = 10.sp,
                                color = GlassColors.TextMuted
                            )
                        }
                    }

                    ProParameter.FOCUS -> {
                        if (!capabilities.supportsManualFocus) {
                            Text(
                                text = "Fixed-focus or AF-only lens • Tap viewfinder to focus",
                                fontFamily = PlusJakartaSansFont,
                                fontSize = 11.sp,
                                color = GlassColors.TextSecondary,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MiniChoicePill(
                                    label = "AF",
                                    selected = manual.manualFocusDistance == null,
                                    onClick = { onFocusChange(null) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "∞",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 14.sp,
                                    color = GlassColors.TextSecondary
                                )
                                Slider(
                                    value = (manual.manualFocusDistance ?: 0f)
                                        .coerceIn(0f, capabilities.minFocusDistance),
                                    onValueChange = { onFocusChange(it) },
                                    valueRange = 0f..capabilities.minFocusDistance.coerceAtLeast(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = GlassColors.SpecularWhite,
                                        activeTrackColor = GlassColors.FrostedSilver,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                )
                                Text(
                                    text = "Macro",
                                    fontFamily = JetBrainsMonoFont,
                                    fontSize = 10.sp,
                                    color = GlassColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallCapabilityBadge(label: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x28FFFFFF))
            .border(1.dp, GlassColors.RimSilver, CircleShape)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
            color = GlassColors.TextPrimary
        )
    }
}

@Composable
private fun MiniChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tintTop by animateColorAsState(
        targetValue = if (selected) GlassColors.GlassActiveTop else Color.Transparent,
        animationSpec = LiquidMotion.uiSpring(),
        label = "miniPillTop"
    )
    val tintBottom by animateColorAsState(
        targetValue = if (selected) GlassColors.GlassActiveBottom else Color.Transparent,
        animationSpec = LiquidMotion.uiSpring(),
        label = "miniPillBottom"
    )
    val rimColor by animateColorAsState(
        targetValue = if (selected) GlassColors.RimCrystal else Color.Transparent,
        animationSpec = LiquidMotion.uiSpring(),
        label = "miniPillRim"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) GlassColors.TextPrimary else GlassColors.TextSecondary,
        animationSpec = LiquidMotion.uiSpring(),
        label = "miniPillText"
    )
    LiquidGlassSurface(
        modifier = Modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        elevation = if (selected) 4.dp else 0.dp,
        tintTop = tintTop,
        tintBottom = tintBottom,
        rimColor = rimColor,
        sheenAlpha = if (selected) 0.22f else 0f,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFont,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.sp,
                color = textColor
            )
        }
    }
}
