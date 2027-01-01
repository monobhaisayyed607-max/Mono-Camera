package com.monobhai.monocamera.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.monobhai.monocamera.data.CapturedMedia
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.JetBrainsMonoFont
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont
import com.monobhai.monocamera.ui.theme.SpaceGroteskFont

@Composable
fun MediaPreviewSheet(
    media: CapturedMedia?,
    onShare: (CapturedMedia) -> Unit,
    onOpenWith: (CapturedMedia) -> Unit,
    onDelete: () -> Unit,
    onBrowseGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var scale by remember(media?.uriString) { mutableFloatStateOf(1f) }
    var offsetX by remember(media?.uriString) { mutableFloatStateOf(0f) }
    var offsetY by remember(media?.uriString) { mutableFloatStateOf(0f) }
    var confirmDelete by remember(media?.uriString) { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE8070B11))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = media?.displayName ?: stringResource(R.string.preview_title),
                        fontFamily = SpaceGroteskFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = GlassColors.TextPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = buildMetaSubtitle(media)
                            ?: stringResource(R.string.preview_subtitle),
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 10.sp,
                        color = GlassColors.TextSecondary,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                val cdClose = stringResource(R.string.cd_close_sheet)
                LiquidGlassSurface(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("preview_close_button")
                        .semantics { contentDescription = cdClose },
                    shape = CircleShape,
                    elevation = 0.dp,
                    tintTop = Color(0x30FFFFFF),
                    tintBottom = Color(0x14FFFFFF),
                    rimColor = GlassColors.RimSilver.copy(alpha = 0.55f),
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

            Spacer(modifier = Modifier.height(14.dp))

            // Main preview viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF0D141E))
                    .border(1.dp, GlassColors.RimSubtle, RoundedCornerShape(26.dp))
                    .pointerInput(media?.uriString) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            if (nextScale > 1f) {
                                offsetX += pan.x
                                offsetY += pan.y
                            } else {
                                offsetX = 0f
                                offsetY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (media != null) {
                    AsyncImage(
                        model = media.uri,
                        contentDescription = media.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                    if (media.isVideo) {
                        LiquidGlassSurface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .testTag("preview_play_video"),
                            shape = CircleShape,
                            tintTop = Color(0xB80B111A),
                            tintBottom = Color(0xD8070B11),
                            rimColor = GlassColors.RimSilver,
                            onClick = { onOpenWith(media) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    tint = GlassColors.TextPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Play Video",
                                    fontFamily = PlusJakartaSansFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = GlassColors.TextPrimary
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Camera,
                            contentDescription = null,
                            tint = GlassColors.TextPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.preview_empty_title),
                            fontFamily = SpaceGroteskFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = GlassColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.preview_empty_body),
                            fontFamily = PlusJakartaSansFont,
                            fontSize = 13.sp,
                            color = GlassColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Fallback info note
            Text(
                text = "Mono Photo app not detected — viewing in-app fallback",
                fontFamily = PlusJakartaSansFont,
                fontSize = 11.sp,
                color = GlassColors.TextMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Action glass dock
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                tintTop = GlassColors.GlassDarkTop,
                tintBottom = GlassColors.GlassDarkBottom,
                rimColor = GlassColors.RimSilver,
                interactiveEffects = true,
                scaleOnPress = false
            ) {
                if (confirmDelete && media != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Delete this capture?",
                            fontFamily = PlusJakartaSansFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = GlassColors.TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PreviewActionChip("Cancel", false) { confirmDelete = false }
                            PreviewActionChip("Delete", true) {
                                confirmDelete = false
                                onDelete()
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (media != null) {
                            PreviewIconButton(
                                icon = Icons.Rounded.Share,
                                label = "Share",
                                onClick = { onShare(media) },
                                tag = "preview_share_button"
                            )
                            PreviewIconButton(
                                icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                label = "Open With",
                                onClick = { onOpenWith(media) },
                                tag = "preview_open_with_button"
                            )
                            PreviewIconButton(
                                icon = Icons.Rounded.Delete,
                                label = "Delete",
                                tint = GlassColors.RecordRed,
                                onClick = { confirmDelete = true },
                                tag = "preview_delete_button"
                            )
                        }
                        PreviewIconButton(
                            icon = Icons.Rounded.PhotoLibrary,
                            label = "Gallery",
                            tint = GlassColors.TextPrimary,
                            onClick = onBrowseGallery,
                            tag = "preview_pick_gallery_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = GlassColors.TextPrimary,
    onClick: () -> Unit,
    tag: String
) {
    LiquidGlassSurface(
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 48.dp)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        elevation = 0.dp,
        tintTop = Color.Transparent,
        tintBottom = Color.Transparent,
        rimColor = Color.Transparent,
        sheenAlpha = 0f,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                fontFamily = PlusJakartaSansFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = GlassColors.TextSecondary
            )
        }
    }
}

@Composable
private fun PreviewActionChip(label: String, danger: Boolean, onClick: () -> Unit) {
    LiquidGlassSurface(
        modifier = Modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        elevation = 0.dp,
        tintTop = if (danger) GlassColors.RecordRed.copy(alpha = 0.38f) else Color(0x28FFFFFF),
        tintBottom = if (danger) GlassColors.RecordRedDeep.copy(alpha = 0.28f) else Color(0x14FFFFFF),
        rimColor = if (danger) GlassColors.RecordRed.copy(alpha = 0.8f) else GlassColors.RimSubtle,
        onClick = onClick
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = GlassColors.TextPrimary,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

private fun buildMetaSubtitle(media: CapturedMedia?): String? {
    if (media == null) return null
    val parts = mutableListOf<String>()
    if (media.width > 0 && media.height > 0) parts.add("${media.width}×${media.height}")
    if (media.sizeBytes > 0L) {
        val mb = media.sizeBytes / (1024f * 1024f)
        if (mb >= 1f) parts.add("%.1f MB".format(mb))
        else parts.add("${(media.sizeBytes / 1024L).coerceAtLeast(1L)} KB")
    }
    return parts.joinToString(" • ").ifBlank { null }
}
