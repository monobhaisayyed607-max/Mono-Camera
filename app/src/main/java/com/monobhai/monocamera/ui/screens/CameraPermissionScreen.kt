package com.monobhai.monocamera.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont
import com.monobhai.monocamera.ui.theme.SpaceGroteskFont

@Composable
fun CameraPermissionScreen(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit
) {
    val bgPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_camera_backdrop) else null
    val iconPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_monocamera_fg) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(GlassColors.BgTop, GlassColors.Obsidian)))
    ) {
        AsyncImage(
            model = R.drawable.img_camera_backdrop,
            contentDescription = null,
            placeholder = bgPreview,
            error = bgPreview,
            contentScale = ContentScale.Crop,
            alpha = 0.7f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp),
                shape = RoundedCornerShape(32.dp),
                elevation = 24.dp,
                tintTop = GlassColors.GlassSheetTop,
                tintBottom = GlassColors.GlassSheetBottom,
                rimColor = GlassColors.RimSilver
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .size(96.dp)
                            .testTag("permission_icon_preview"),
                        shape = RoundedCornerShape(26.dp),
                        elevation = 16.dp,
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
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(26.dp))
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = stringResource(R.string.permission_camera_title),
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        color = GlassColors.TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.permission_camera_body),
                        fontFamily = PlusJakartaSansFont,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = GlassColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    LiquidGlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("grant_camera_permission_button"),
                        shape = CircleShape,
                        elevation = 10.dp,
                        tintTop = GlassColors.GlassActiveTop,
                        tintBottom = GlassColors.GlassActiveBottom,
                        rimColor = GlassColors.RimCrystal,
                        onClick = if (permanentlyDenied) onOpenAppSettings else onRequestPermission
                    ) {
                        Text(
                            text = if (permanentlyDenied) {
                                stringResource(R.string.permission_camera_settings)
                            } else {
                                stringResource(R.string.permission_camera_grant)
                            },
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = GlassColors.TextPrimary,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.version_credit),
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 10.sp,
                        color = GlassColors.TextMuted
                    )
                }
            }
        }
    }
}
