package com.monobhai.monocamera.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Timer10Select
import androidx.compose.material.icons.rounded.Timer3Select
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.monobhai.monocamera.data.FlashOption
import com.monobhai.monocamera.data.GridMode
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.LiquidMotion
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont
import com.monobhai.monocamera.ui.theme.SpaceGroteskFont

@Composable
fun TopGlassBar(
    flashOption: FlashOption,
    hdrEnabled: Boolean,
    timerSeconds: Int,
    gridMode: GridMode,
    isRecording: Boolean,
    onFlashClick: () -> Unit,
    onHdrClick: () -> Unit,
    onTimerClick: () -> Unit,
    onGridClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pure colorless translucent floating 3D glass capsule bar
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = CircleShape,
            elevation = 16.dp,
            tintTop = GlassColors.GlassDarkTop,
            tintBottom = GlassColors.GlassDarkBottom,
            rimColor = GlassColors.RimSilver,
            interactiveEffects = true,
            scaleOnPress = false
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val flashIcon = when (flashOption) {
                    FlashOption.AUTO -> Icons.Rounded.FlashAuto
                    FlashOption.ON -> Icons.Rounded.FlashOn
                    FlashOption.OFF -> Icons.Rounded.FlashOff
                }
                val flashActive = flashOption != FlashOption.OFF
                val cdFlash = stringResource(R.string.cd_flash_toggle)
                GlassCapsuleButton(
                    active = flashActive,
                    enabled = !isRecording,
                    onClick = onFlashClick,
                    modifier = Modifier
                        .testTag("top_flash_button")
                        .semantics { contentDescription = cdFlash }
                ) {
                    Icon(
                        imageVector = flashIcon,
                        contentDescription = null,
                        tint = if (flashActive) GlassColors.TextPrimary else GlassColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Pure crystal glass HDR badge
                val cdHdr = stringResource(R.string.cd_hdr_toggle)
                val hdrColor by animateColorAsState(
                    targetValue = if (hdrEnabled) GlassColors.TextPrimary else GlassColors.TextSecondary,
                    animationSpec = LiquidMotion.uiSpring(),
                    label = "hdrTint"
                )
                GlassCapsuleButton(
                    active = hdrEnabled,
                    enabled = !isRecording,
                    onClick = onHdrClick,
                    modifier = Modifier
                        .testTag("top_hdr_button")
                        .semantics { contentDescription = cdHdr }
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (hdrEnabled) Color(0x36FFFFFF) else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (hdrEnabled) GlassColors.RimCrystal else GlassColors.RimSubtle,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "HDR",
                            fontFamily = JetBrainsMonoFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp,
                            color = hdrColor
                        )
                    }
                }

                // Timer toggle
                val timerIcon = when (timerSeconds) {
                    3 -> Icons.Rounded.Timer3Select
                    10 -> Icons.Rounded.Timer10Select
                    else -> Icons.Rounded.Timer
                }
                val cdTimer = stringResource(R.string.cd_timer_toggle)
                GlassCapsuleButton(
                    active = timerSeconds > 0,
                    enabled = !isRecording,
                    onClick = onTimerClick,
                    modifier = Modifier
                        .testTag("top_timer_button")
                        .semantics { contentDescription = cdTimer }
                ) {
                    Icon(
                        imageVector = timerIcon,
                        contentDescription = null,
                        tint = if (timerSeconds > 0) GlassColors.TextPrimary else GlassColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Grid overlay toggle
                val gridIcon = when (gridMode) {
                    GridMode.OFF -> Icons.Rounded.GridOff
                    GridMode.THIRDS -> Icons.Rounded.Grid3x3
                    GridMode.GOLDEN -> Icons.Rounded.GridOn
                    GridMode.CROSS -> Icons.Rounded.Tune
                }
                val cdGrid = stringResource(R.string.cd_grid_toggle)
                GlassCapsuleButton(
                    active = gridMode != GridMode.OFF,
                    enabled = true,
                    onClick = onGridClick,
                    modifier = Modifier
                        .testTag("top_grid_button")
                        .semantics { contentDescription = cdGrid }
                ) {
                    Icon(
                        imageVector = gridIcon,
                        contentDescription = null,
                        tint = if (gridMode != GridMode.OFF) GlassColors.TextPrimary else GlassColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Settings button
                val cdSettings = stringResource(R.string.cd_settings)
                GlassCapsuleButton(
                    active = false,
                    enabled = !isRecording,
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .testTag("top_settings_button")
                        .semantics { contentDescription = cdSettings }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = GlassColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Clean colorless branding + crystal glass 2027 pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.brand_title),
                fontFamily = SpaceGroteskFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = (-0.2).sp,
                color = GlassColors.TextPrimary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(GlassColors.FrostedSilver)
            )
            Spacer(modifier = Modifier.width(6.dp))
            LiquidGlassSurface(
                shape = CircleShape,
                elevation = 4.dp,
                tintTop = Color(0x42FFFFFF),
                tintBottom = Color(0x16FFFFFF),
                rimColor = GlassColors.RimCrystal.copy(alpha = 0.78f),
                sheenAlpha = 0.28f,
                interactiveEffects = true
            ) {
                Text(
                    text = stringResource(R.string.brand_edition_badge),
                    fontFamily = JetBrainsMonoFont,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    color = GlassColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = stringResource(R.string.version_credit),
            fontFamily = PlusJakartaSansFont,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            letterSpacing = 0.3.sp,
            color = GlassColors.TextSecondary.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun GlassCapsuleButton(
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tintTop by animateColorAsState(
        targetValue = if (active) GlassColors.GlassActiveTop else Color.Transparent,
        animationSpec = LiquidMotion.uiSpring(),
        label = "capsuleTintTop"
    )
    val tintBottom by animateColorAsState(
        targetValue = if (active) GlassColors.GlassActiveBottom else Color.Transparent,
        animationSpec = LiquidMotion.uiSpring(),
        label = "capsuleTintBottom"
    )
    val rimColor by animateColorAsState(
        targetValue = if (active) GlassColors.RimCrystal.copy(alpha = 0.78f) else Color.Transparent,
        animationSpec = LiquidMotion.uiSpring(),
        label = "capsuleRim"
    )
    LiquidGlassSurface(
        modifier = modifier.size(48.dp),
        shape = CircleShape,
        elevation = if (active) 6.dp else 0.dp,
        tintTop = tintTop,
        tintBottom = tintBottom,
        rimColor = rimColor,
        sheenAlpha = if (active) 0.24f else 0f,
        onClick = if (enabled) onClick else null
    ) {
        Box(modifier = Modifier.align(Alignment.Center)) {
            content()
        }
    }
}
