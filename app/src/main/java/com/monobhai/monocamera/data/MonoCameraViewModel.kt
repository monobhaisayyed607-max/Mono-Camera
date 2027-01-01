package com.monobhai.monocamera.data

import android.content.Context
import android.net.Uri
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MonoCameraViewModel(
    private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    val cameraController: CameraXController,
    private val horizonMonitor: HorizonLevelMonitor,
    private val soundHelper: CameraSoundHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var countdownJob: Job? = null
    private var focusHideJob: Job? = null
    private var flashScrimJob: Job? = null
    private var horizonJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { saved ->
                val verifiedLast = saved.lastCapture?.takeIf {
                    CameraMediaHelper.isMediaAccessible(appContext, it.uri)
                }
                _uiState.update {
                    it.copy(settings = saved.copy(lastCapture = verifiedLast ?: saved.lastCapture))
                }
                toggleHorizonObserver(saved.showLeveler)
            }
        }
    }

    private fun toggleHorizonObserver(enabled: Boolean) {
        if (enabled && horizonJob == null) {
            horizonJob = viewModelScope.launch {
                horizonMonitor.readings().collect { reading ->
                    _uiState.update { it.copy(horizon = reading) }
                }
            }
        } else if (!enabled && horizonJob != null) {
            horizonJob?.cancel()
            horizonJob = null
        }
    }

    fun initializeAndBind(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        viewModelScope.launch {
            val initResult = cameraController.ensureInitialized()
            if (initResult.isFailure) {
                val msg = initResult.exceptionOrNull()?.localizedMessage ?: "Camera initialization failed."
                _uiState.update { it.copy(cameraReady = false, cameraError = msg) }
                emitToast(msg)
                return@launch
            }
            val s = _uiState.value
            cameraController.bind(
                lifecycleOwner = lifecycleOwner,
                previewView = previewView,
                mode = s.mode,
                isFrontCamera = s.isFrontCamera,
                flashOption = s.flashOption,
                hdrEnabled = s.hdrEnabled,
                aspectRatio = s.settings.aspectRatio,
                videoQuality = s.settings.videoQuality,
                enableHistogram = s.settings.showHistogram,
                proManual = s.proManual,
                onCapabilities = { caps ->
                    val clampedZoom = s.zoomRatio.coerceIn(caps.minZoom, caps.maxZoom)
                    val clampedExp = s.exposureIndex.coerceIn(caps.exposureMin, caps.exposureMax)
                    _uiState.update {
                        it.copy(
                            capabilities = caps,
                            zoomRatio = clampedZoom,
                            exposureIndex = clampedExp,
                            cameraReady = true,
                            cameraError = null
                        )
                    }
                    cameraController.setZoomRatio(clampedZoom)
                    cameraController.setExposureIndex(clampedExp)
                },
                onHistogram = { bins ->
                    _uiState.update { it.copy(histogramBins = bins) }
                },
                onBarcodeDetected = { result ->
                    if (_uiState.value.mode == CameraMode.SCAN) {
                        _uiState.update { it.copy(scanResult = result) }
                    }
                },
                onError = { err ->
                    _uiState.update { it.copy(cameraReady = false, cameraError = err) }
                    emitToast(err)
                }
            )
        }
    }

    fun selectMode(mode: CameraMode) {
        val current = _uiState.value
        if (current.mode == mode) return
        cancelCountdown()
        if (current.isRecording) {
            stopVideoRecording()
        }
        if (current.mode == CameraMode.SCAN) {
            cameraController.setTorchEnabled(false)
        }
        cameraController.resetBarcodeDebounce()
        _uiState.update {
            it.copy(
                mode = mode,
                cameraError = null,
                scanResult = null,
                isScanTorchOn = false,
                focusReticle = it.focusReticle.copy(visible = false)
            )
        }
    }

    fun dismissScanResult() {
        cameraController.resetBarcodeDebounce()
        _uiState.update { it.copy(scanResult = null) }
    }

    fun toggleScanTorch() {
        val next = !_uiState.value.isScanTorchOn
        _uiState.update { it.copy(isScanTorchOn = next) }
        cameraController.setTorchEnabled(next)
    }

    fun toggleCameraFacing() {
        if (_uiState.value.isRecording) {
            emitToast("Stop recording before switching lenses")
            return
        }
        cancelCountdown()
        _uiState.update {
            it.copy(
                isFrontCamera = !it.isFrontCamera,
                zoomRatio = 1f,
                exposureIndex = 0,
                focusReticle = it.focusReticle.copy(visible = false)
            )
        }
    }

    fun cycleFlash() {
        val next = _uiState.value.flashOption.next()
        _uiState.update { it.copy(flashOption = next) }
        cameraController.updateFlash(next, _uiState.value.mode)
        emitToast("Flash: ${next.label}")
    }

    fun toggleHdr() {
        val next = !_uiState.value.hdrEnabled
        _uiState.update { it.copy(hdrEnabled = next) }
        emitToast(if (next) "HDR enabled" else "HDR off")
    }

    fun cycleTimer() {
        val next = when (_uiState.value.timerSeconds) {
            0 -> 3
            3 -> 10
            else -> 0
        }
        cancelCountdown()
        _uiState.update { it.copy(timerSeconds = next) }
        emitToast(if (next == 0) "Timer off" else "Timer: ${next}s")
    }

    fun cycleGridMode() {
        val next = _uiState.value.settings.gridMode.next()
        viewModelScope.launch { settingsRepository.setGridMode(next) }
        emitToast("Grid: ${next.label}")
    }

    fun setZoom(targetZoom: Float) {
        val caps = _uiState.value.capabilities
        val clamped = targetZoom.coerceIn(caps.minZoom, caps.maxZoom)
        _uiState.update { it.copy(zoomRatio = clamped) }
        cameraController.setZoomRatio(clamped)
    }

    fun onTapToFocus(xPx: Float, yPx: Float) {
        val nextId = _uiState.value.focusReticle.id + 1L
        _uiState.update {
            it.copy(focusReticle = FocusReticleState(xPx, yPx, visible = true, locked = false, id = nextId))
        }
        cameraController.tapToFocus(xPx, yPx) { locked ->
            _uiState.update {
                if (it.focusReticle.id == nextId) {
                    it.copy(focusReticle = it.focusReticle.copy(locked = locked))
                } else it
            }
        }
        scheduleFocusHide(nextId)
    }

    fun setExposureIndex(index: Int) {
        val caps = _uiState.value.capabilities
        val clamped = index.coerceIn(caps.exposureMin, caps.exposureMax)
        _uiState.update { it.copy(exposureIndex = clamped) }
        cameraController.setExposureIndex(clamped)
        scheduleFocusHide(_uiState.value.focusReticle.id)
    }

    private fun scheduleFocusHide(reticleId: Long) {
        focusHideJob?.cancel()
        focusHideJob = viewModelScope.launch {
            delay(3800L)
            _uiState.update {
                if (it.focusReticle.id == reticleId) {
                    it.copy(focusReticle = it.focusReticle.copy(visible = false))
                } else it
            }
        }
    }

    fun selectNightPreset(preset: NightPreset) {
        _uiState.update { it.copy(nightPreset = preset) }
        val targetEv = when (preset) {
            NightPreset.AUTO -> 0
            NightPreset.HANDHELD -> 1
            NightPreset.LONG_EXP -> 2
        }
        setExposureIndex(targetEv)
    }

    fun selectPortraitPreset(preset: PortraitPreset) {
        _uiState.update { it.copy(portraitPreset = preset) }
        val targetEv = when (preset) {
            PortraitPreset.NATURAL -> 0
            PortraitPreset.STUDIO -> 1
            PortraitPreset.MONO_KEY -> -1
        }
        setExposureIndex(targetEv)
    }

    fun selectProParameter(param: ProParameter) {
        _uiState.update { it.copy(activeProParam = param) }
    }

    fun setProIso(iso: Int?) {
        updateProManual { it.copy(iso = iso) }
    }

    fun setProShutter(shutterNs: Long?) {
        updateProManual { it.copy(shutterSpeedNs = shutterNs) }
    }

    fun setProWhiteBalance(wb: WhiteBalancePreset) {
        updateProManual { it.copy(whiteBalance = wb) }
    }

    fun setProFocusDistance(distance: Float?) {
        updateProManual { it.copy(manualFocusDistance = distance) }
    }

    fun resetProManual() {
        updateProManual { ProManualState() }
        setExposureIndex(0)
        emitToast("Pro controls reset to Auto")
    }

    private fun updateProManual(transform: (ProManualState) -> ProManualState) {
        val next = transform(_uiState.value.proManual)
        _uiState.update { it.copy(proManual = next) }
        cameraController.applyProManualControls(next, _uiState.value.capabilities)
    }

    fun onShutterClicked(hasAudioPermission: Boolean) {
        val state = _uiState.value
        if (state.mode == CameraMode.VIDEO) {
            if (state.isRecording) {
                stopVideoRecording()
            } else {
                startVideoRecording(enableAudio = hasAudioPermission)
            }
            return
        }

        if (state.isCapturing) return
        if (state.countdownRemaining > 0) {
            cancelCountdown()
            emitToast("Timer canceled")
            return
        }

        if (state.timerSeconds > 0) {
            countdownJob = viewModelScope.launch {
                for (sec in state.timerSeconds downTo 1) {
                    _uiState.update { it.copy(countdownRemaining = sec) }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdownRemaining = 0) }
                executePhotoCapture()
            }
        } else {
            executePhotoCapture()
        }
    }

    private fun executePhotoCapture() {
        val s = _uiState.value
        _uiState.update { it.copy(isCapturing = true, showShutterFlash = true) }
        soundHelper.playShutter(s.settings.shutterSound)

        flashScrimJob?.cancel()
        flashScrimJob = viewModelScope.launch {
            delay(130L)
            _uiState.update { it.copy(showShutterFlash = false) }
        }

        cameraController.takePhoto(
            aspectRatio = s.settings.aspectRatio,
            isFrontCamera = s.isFrontCamera,
            mirrorFrontSelfie = s.settings.mirrorFrontSelfie,
            watermarkEnabled = s.settings.watermarkEnabled,
            watermarkText = s.settings.watermarkText,
            watermarkIncludeTimestamp = s.settings.watermarkIncludeTimestamp,
            watermarkPosition = s.settings.watermarkPosition,
            onSaved = { media ->
                _uiState.update { it.copy(isCapturing = false) }
                viewModelScope.launch { settingsRepository.saveLastCapture(media) }
                emitToast(
                    if (s.settings.watermarkEnabled) "Saved with signature watermark"
                    else "Saved to DCIM/MonoCamera"
                )
            },
            onError = { err ->
                _uiState.update { it.copy(isCapturing = false) }
                emitToast(err)
            }
        )
    }

    private fun startVideoRecording(enableAudio: Boolean) {
        val s = _uiState.value
        soundHelper.playVideoStart(s.settings.shutterSound)
        cameraController.startRecording(
            enableAudio = enableAudio,
            onStarted = {
                _uiState.update {
                    it.copy(
                        isRecording = true,
                        recordingElapsedMs = 0L,
                        audioAmplitude = 0f,
                        isAudioActive = enableAudio
                    )
                }
                if (!enableAudio) emitToast("Recording silent video (mic permission off)")
            },
            onStatus = { elapsedMs, amplitude, audioActive ->
                _uiState.update {
                    it.copy(
                        recordingElapsedMs = elapsedMs,
                        audioAmplitude = amplitude,
                        isAudioActive = audioActive
                    )
                }
            },
            onFinished = { media ->
                soundHelper.playVideoStop(_uiState.value.settings.shutterSound)
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        recordingElapsedMs = 0L,
                        audioAmplitude = 0f,
                        isAudioActive = false
                    )
                }
                viewModelScope.launch { settingsRepository.saveLastCapture(media) }
                emitToast("Video saved to DCIM/MonoCamera")
            },
            onError = { err ->
                _uiState.update {
                    it.copy(
                        isRecording = false,
                        recordingElapsedMs = 0L,
                        audioAmplitude = 0f,
                        isAudioActive = false
                    )
                }
                emitToast(err)
            }
        )
    }

    fun stopVideoRecording() {
        cameraController.stopRecording()
    }

    private fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _uiState.update { it.copy(countdownRemaining = 0) }
    }

    fun openThumbnail(context: Context) {
        val media = _uiState.value.settings.lastCapture
        val launchedMonoPhoto = CameraMediaHelper.launchMonoPhotoIfInstalled(context, media)
        if (!launchedMonoPhoto) {
            _uiState.update { it.copy(showPreviewSheet = true, previewMedia = media) }
        }
    }

    fun onPickedExternalMedia(context: Context, uri: Uri) {
        val meta = CameraMediaHelper.loadMediaMetadata(context, uri)
        _uiState.update { it.copy(showPreviewSheet = true, previewMedia = meta) }
    }

    fun dismissPreviewSheet() {
        _uiState.update { it.copy(showPreviewSheet = false, previewMedia = null) }
    }

    fun deleteActivePreviewMedia(context: Context) {
        val media = _uiState.value.activeMedia ?: return
        val deleted = CameraMediaHelper.deleteMedia(context, media)
        if (deleted) {
            if (_uiState.value.settings.lastCapture?.uriString == media.uriString) {
                viewModelScope.launch { settingsRepository.saveLastCapture(null) }
            }
            _uiState.update { it.copy(showPreviewSheet = false, previewMedia = null) }
            emitToast("Capture deleted")
        } else {
            emitToast("Unable to delete this item")
        }
    }

    fun openSettingsSheet() {
        _uiState.update { it.copy(showSettingsSheet = true) }
    }

    fun dismissSettingsSheet() {
        _uiState.update { it.copy(showSettingsSheet = false) }
    }

    fun setAspectRatio(option: AspectRatioOption) {
        viewModelScope.launch { settingsRepository.setAspectRatio(option) }
    }

    fun setVideoQuality(option: VideoQualityOption) {
        viewModelScope.launch { settingsRepository.setVideoQuality(option) }
    }

    fun setGridMode(mode: GridMode) {
        viewModelScope.launch { settingsRepository.setGridMode(mode) }
    }

    fun setMirrorFrontSelfie(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setMirrorFrontSelfie(enabled) }
    }

    fun setShutterSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShutterSound(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setHapticsEnabled(enabled) }
    }

    fun setShowHistogram(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowHistogram(enabled) }
    }

    fun setShowLeveler(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowLeveler(enabled) }
    }

    fun setWatermarkEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWatermarkEnabled(enabled) }
    }

    fun setWatermarkText(text: String) {
        viewModelScope.launch { settingsRepository.setWatermarkText(text) }
    }

    fun setWatermarkIncludeTimestamp(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWatermarkIncludeTimestamp(enabled) }
    }

    fun setWatermarkPosition(position: WatermarkPosition) {
        viewModelScope.launch { settingsRepository.setWatermarkPosition(position) }
    }

    fun resetSettings() {
        viewModelScope.launch { settingsRepository.resetDefaults() }
        emitToast("Settings reset to defaults")
    }

    fun emitToast(message: String) {
        _events.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        cancelCountdown()
        focusHideJob?.cancel()
        flashScrimJob?.cancel()
        horizonJob?.cancel()
        cameraController.release()
        soundHelper.release()
    }
}

class MonoCameraViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val appCtx = context.applicationContext
        return MonoCameraViewModel(
            appContext = appCtx,
            settingsRepository = SettingsRepository(appCtx),
            cameraController = CameraXController(appCtx),
            horizonMonitor = HorizonLevelMonitor(appCtx),
            soundHelper = CameraSoundHelper()
        ) as T
    }
}
