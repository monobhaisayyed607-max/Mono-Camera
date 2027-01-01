package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.monobhai.monocamera.data.CameraMediaHelper
import com.monobhai.monocamera.data.CameraMode
import com.monobhai.monocamera.data.MonoCameraViewModel
import com.monobhai.monocamera.data.MonoCameraViewModelFactory
import com.monobhai.monocamera.ui.components.AspectRatioMaskOverlay
import com.monobhai.monocamera.ui.components.BottomControlsContainer
import com.monobhai.monocamera.ui.components.BottomShutterRow
import com.monobhai.monocamera.ui.components.CompositionGridOverlay
import com.monobhai.monocamera.ui.components.CountdownOverlay
import com.monobhai.monocamera.ui.components.HorizonLevelerOverlay
import com.monobhai.monocamera.ui.components.LiveHistogramOverlay
import com.monobhai.monocamera.ui.components.ModeDockBar
import com.monobhai.monocamera.ui.components.NightPresetStrip
import com.monobhai.monocamera.ui.components.PortraitPresetStrip
import com.monobhai.monocamera.ui.components.ProManualStrip
import com.monobhai.monocamera.ui.components.RecordingTimerBadge
import com.monobhai.monocamera.ui.components.ScanResultCard
import com.monobhai.monocamera.ui.components.ScannerReticleOverlay
import com.monobhai.monocamera.ui.components.TapToFocusReticle
import com.monobhai.monocamera.ui.components.TopGlassBar
import com.monobhai.monocamera.ui.components.ZoomPillBar
import com.monobhai.monocamera.ui.screens.CameraPermissionScreen
import com.monobhai.monocamera.ui.screens.CameraSettingsSheet
import com.monobhai.monocamera.ui.screens.MediaPreviewSheet
import com.monobhai.monocamera.ui.theme.GlassColors
import com.monobhai.monocamera.ui.theme.LiquidGlassSurface
import com.monobhai.monocamera.ui.theme.LiquidMotion
import com.monobhai.monocamera.ui.theme.MonoCameraTheme
import com.monobhai.monocamera.ui.theme.PlusJakartaSansFont

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MonoCameraTheme {
                val vm: MonoCameraViewModel = viewModel(
                    factory = MonoCameraViewModelFactory(applicationContext)
                )
                MonoCameraRoot(viewModel = vm)
            }
        }
    }
}

private fun hasCameraPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun hasAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private fun cameraStartupPermissions(): Array<String> = buildList {
    add(Manifest.permission.CAMERA)
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
        add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }
}.toTypedArray()

@Composable
fun MonoCameraRoot(viewModel: MonoCameraViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var cameraGranted by remember { mutableStateOf(hasCameraPermission(context)) }
    var audioGranted by remember { mutableStateOf(hasAudioPermission(context)) }
    var cameraAskedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        cameraAskedOnce = true
        cameraGranted = hasCameraPermission(context)
        audioGranted = hasAudioPermission(context)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        audioGranted = granted
        if (!granted) {
            viewModel.emitToast("Mic off — video will record silently")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onPickedExternalMedia(context, uri)
        }
    }

    // Re-check permissions when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                cameraGranted = hasCameraPermission(context)
                audioGranted = hasAudioPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Request camera permission smoothly on first launch
    LaunchedEffect(Unit) {
        if (!cameraGranted) {
            cameraPermissionLauncher.launch(cameraStartupPermissions())
        }
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val performHaptic: (Int) -> Unit = { feedbackConstant ->
        if (state.settings.hapticsEnabled) {
            view.performHapticFeedback(feedbackConstant)
        }
    }

    if (!cameraGranted) {
        val permanentlyDenied = cameraAskedOnce && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
        CameraPermissionScreen(
            permanentlyDenied = permanentlyDenied,
            onRequestPermission = { cameraPermissionLauncher.launch(cameraStartupPermissions()) },
            onOpenAppSettings = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            }
        )
        return
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Rebind CameraX whenever core pipeline configuration changes
    LaunchedEffect(
        state.mode,
        state.isFrontCamera,
        state.hdrEnabled,
        state.settings.aspectRatio,
        state.settings.videoQuality,
        state.settings.showHistogram
    ) {
        viewModel.initializeAndBind(lifecycleOwner, previewView)
    }

    val currentZoom by rememberUpdatedState(state.zoomRatio)
    val isRecording by rememberUpdatedState(state.isRecording)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlassColors.Obsidian)
    ) {
        // 1. Live full-screen CameraX viewfinder with pinch-to-zoom & tap-to-focus
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoomChange, _ ->
                        if (kotlin.math.abs(zoomChange - 1f) > 0.01f) {
                            viewModel.setZoom(currentZoom * zoomChange)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                        viewModel.onTapToFocus(offset.x, offset.y)
                    }
                }
        )

        // Subtle optical top & bottom vignette so frosted glass always reads crisply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x88060A10),
                        0.22f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to Color(0xB8060A10)
                    )
                )
        )

        // 2. Viewfinder optical guides (hidden during QR/Barcode Scan mode for clean reticle)
        if (state.mode != CameraMode.SCAN) {
            AspectRatioMaskOverlay(aspectRatio = state.settings.aspectRatio)
            CompositionGridOverlay(gridMode = state.settings.gridMode)

            if (state.settings.showLeveler) {
                HorizonLevelerOverlay(
                    horizon = state.horizon,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else {
            ScannerReticleOverlay(
                hasResult = state.scanResult != null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 84.dp)
            )
        }

        // 3. Tap-to-focus glowing glass square + vertical EV exposure slider
        TapToFocusReticle(
            reticle = state.focusReticle,
            exposureIndex = state.exposureIndex,
            exposureMin = state.capabilities.exposureMin,
            exposureMax = state.capabilities.exposureMax,
            onExposureChange = viewModel::setExposureIndex
        )

        // 4. Top Floating Glass Capsule Bar + Branding
        TopGlassBar(
            flashOption = state.flashOption,
            hdrEnabled = state.hdrEnabled,
            timerSeconds = state.timerSeconds,
            gridMode = state.settings.gridMode,
            isRecording = state.isRecording,
            onFlashClick = {
                performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                viewModel.cycleFlash()
            },
            onHdrClick = {
                performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                viewModel.toggleHdr()
            },
            onTimerClick = {
                performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                viewModel.cycleTimer()
            },
            onGridClick = {
                performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                viewModel.cycleGridMode()
            },
            onSettingsClick = {
                performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                viewModel.openSettingsSheet()
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 5. Optional Live Histogram + Active Recording Timer
        if (state.settings.showHistogram) {
            LiveHistogramOverlay(
                bins = state.histogramBins,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 124.dp, end = 16.dp)
            )
        }

        AnimatedVisibility(
            visible = isRecording,
            enter = fadeIn(LiquidMotion.uiSpring()) + slideInVertically(LiquidMotion.uiSpring()) { -it / 2 },
            exit = fadeOut(LiquidMotion.uiSpring()) + slideOutVertically(LiquidMotion.uiSpring()) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 122.dp)
        ) {
            RecordingTimerBadge(elapsedMs = state.recordingElapsedMs)
        }

        // 6. Center Self-Timer Countdown
        CountdownOverlay(
            secondsRemaining = state.countdownRemaining,
            modifier = Modifier.align(Alignment.Center)
        )

        // 7. Bottom Floating Controls (Mode Contextual Strip + Zoom Pills + Mode Dock + Shutter Row)
        BottomControlsContainer(modifier = Modifier.align(Alignment.BottomCenter)) {
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = {
                    (fadeIn(LiquidMotion.uiSpring()) + slideInVertically(LiquidMotion.uiSpring()) { it / 4 }) togetherWith
                        (fadeOut(LiquidMotion.uiSpring()) + slideOutVertically(LiquidMotion.uiSpring()) { it / 5 })
                },
                label = "contextualModeStrip"
            ) { mode ->
                when (mode) {
                    CameraMode.NIGHT -> NightPresetStrip(
                        activePreset = state.nightPreset,
                        hasHardwareExt = state.capabilities.hasNightExtension,
                        onSelect = {
                            performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectNightPreset(it)
                        }
                    )
                    CameraMode.PORTRAIT -> PortraitPresetStrip(
                        activePreset = state.portraitPreset,
                        hasHardwareExt = state.capabilities.hasPortraitExtension,
                        onSelect = {
                            performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectPortraitPreset(it)
                        }
                    )
                    CameraMode.PRO -> ProManualStrip(
                        activeParam = state.activeProParam,
                        manual = state.proManual,
                        exposureIndex = state.exposureIndex,
                        capabilities = state.capabilities,
                        onSelectParam = {
                            performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.selectProParameter(it)
                        },
                        onIsoChange = viewModel::setProIso,
                        onShutterChange = viewModel::setProShutter,
                        onWbChange = viewModel::setProWhiteBalance,
                        onEvChange = viewModel::setExposureIndex,
                        onFocusChange = viewModel::setProFocusDistance,
                        onReset = viewModel::resetProManual
                    )
                    CameraMode.SCAN -> ScanResultCard(
                        result = state.scanResult,
                        onOpenUrl = { rawUrl ->
                            val normalized = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) {
                                rawUrl
                            } else {
                                "https://$rawUrl"
                            }
                            val uri = runCatching { Uri.parse(normalized) }.getOrNull()
                            if (uri != null && (uri.scheme == "http" || uri.scheme == "https")) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, uri).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    })
                                }.onFailure {
                                    viewModel.emitToast("No browser found to open link")
                                }
                            } else {
                                viewModel.emitToast("Invalid web URL")
                            }
                        },
                        onCopy = { value ->
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Scanned Code", value))
                            performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                            viewModel.emitToast("Copied to clipboard")
                        },
                        onDismiss = viewModel::dismissScanResult
                    )
                    else -> Spacer(modifier = Modifier.height(0.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            ZoomPillBar(
                currentZoom = state.zoomRatio,
                minZoom = state.capabilities.minZoom,
                maxZoom = state.capabilities.maxZoom,
                onSelectZoom = { target ->
                    performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.setZoom(target)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ModeDockBar(
                activeMode = state.mode,
                isRecording = state.isRecording,
                onSelectMode = { mode ->
                    performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.selectMode(mode)
                    if (mode == CameraMode.VIDEO && !audioGranted) {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            BottomShutterRow(
                lastCapture = state.settings.lastCapture,
                isVideoMode = state.mode == CameraMode.VIDEO,
                isScanMode = state.mode == CameraMode.SCAN,
                isScanTorchOn = state.isScanTorchOn,
                isRecording = state.isRecording,
                isCapturing = state.isCapturing,
                isFrontCamera = state.isFrontCamera,
                audioAmplitude = state.audioAmplitude,
                isAudioActive = state.isAudioActive,
                onThumbnailClick = {
                    performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.openThumbnail(context)
                },
                onShutterClick = {
                    performHaptic(HapticFeedbackConstants.VIRTUAL_KEY)
                    viewModel.onShutterClicked(hasAudioPermission = audioGranted)
                },
                onScanTorchClick = {
                    performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.toggleScanTorch()
                },
                onFlipClick = {
                    performHaptic(HapticFeedbackConstants.CLOCK_TICK)
                    viewModel.toggleCameraFacing()
                }
            )
        }

        // 8. Instant white shutter flash scrim
        AnimatedVisibility(
            visible = state.showShutterFlash,
            enter = fadeIn(tween(30)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.72f))
            )
        }

        // 9. Settings Frosted Glass Sheet (120Hz spring transition)
        AnimatedVisibility(
            visible = state.showSettingsSheet,
            enter = fadeIn(LiquidMotion.uiSpring()) + slideInVertically(LiquidMotion.uiSpring()) { it / 6 },
            exit = fadeOut(LiquidMotion.uiSpring()) + slideOutVertically(LiquidMotion.uiSpring()) { it / 6 }
        ) {
            CameraSettingsSheet(
                settings = state.settings,
                capabilities = state.capabilities,
                onAspectRatioChange = viewModel::setAspectRatio,
                onVideoQualityChange = viewModel::setVideoQuality,
                onGridModeChange = viewModel::setGridMode,
                onMirrorSelfieChange = viewModel::setMirrorFrontSelfie,
                onShutterSoundChange = viewModel::setShutterSound,
                onHapticsChange = viewModel::setHapticsEnabled,
                onHistogramChange = viewModel::setShowHistogram,
                onLevelerChange = viewModel::setShowLeveler,
                onWatermarkEnabledChange = viewModel::setWatermarkEnabled,
                onWatermarkTextChange = viewModel::setWatermarkText,
                onWatermarkTimestampChange = viewModel::setWatermarkIncludeTimestamp,
                onWatermarkPositionChange = viewModel::setWatermarkPosition,
                onReset = viewModel::resetSettings,
                onDismiss = viewModel::dismissSettingsSheet
            )
        }

        // 10. Fallback In-App Media Preview Sheet (120Hz spring transition)
        AnimatedVisibility(
            visible = state.showPreviewSheet,
            enter = fadeIn(LiquidMotion.uiSpring()) + slideInVertically(LiquidMotion.uiSpring()) { it / 8 },
            exit = fadeOut(LiquidMotion.uiSpring()) + slideOutVertically(LiquidMotion.uiSpring()) { it / 8 }
        ) {
            MediaPreviewSheet(
                media = state.activeMedia,
                onShare = { media -> CameraMediaHelper.shareMedia(context, media) },
                onOpenWith = { media -> CameraMediaHelper.openWithChooser(context, media) },
                onDelete = { viewModel.deleteActivePreviewMedia(context) },
                onBrowseGallery = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                onDismiss = viewModel::dismissPreviewSheet
            )
        }

        // 11. Pure colorless frosted glass feedback toast pill
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 228.dp, start = 24.dp, end = 24.dp)
        ) { data ->
            LiquidGlassSurface(
                shape = RoundedCornerShape(50),
                tintTop = GlassColors.GlassSheetTop,
                tintBottom = GlassColors.GlassSheetBottom,
                rimColor = GlassColors.RimCrystal.copy(alpha = 0.78f)
            ) {
                Text(
                    text = data.visuals.message,
                    fontFamily = PlusJakartaSansFont,
                    fontSize = 12.sp,
                    color = GlassColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}
