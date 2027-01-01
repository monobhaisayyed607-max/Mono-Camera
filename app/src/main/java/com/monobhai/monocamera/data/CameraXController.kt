package com.monobhai.monocamera.data

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.hardware.display.DisplayManager
import android.media.MediaCodecList
import android.media.MediaRecorder
import android.net.Uri
import android.provider.MediaStore
import android.util.Range
import android.util.Size
import android.view.Display
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.min

class CameraXController(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var extensionsManager: ExtensionsManager? = null
    private var activeCamera: Camera? = null
    private var previewUseCase: Preview? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var activeRecording: Recording? = null
    private var boundPreviewView: PreviewView? = null
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val ioExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var lastHistogramEmitMs: Long = 0L
    private var lastBarcodeEmitMs: Long = 0L
    private var lastBarcodeValue: String = ""
    private val cachedVideoQualities = mutableMapOf<String, List<Quality>>()
    private val barcodeScanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_CODABAR,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_PDF417,
                Barcode.FORMAT_AZTEC
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    private fun currentDisplayRotation(): Int =
        context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

    suspend fun ensureInitialized(): Result<Unit> = withContext(Dispatchers.Main) {
        runCatching {
            val provider = cameraProvider ?: ProcessCameraProvider.getInstance(context).awaitCompat(context).also {
                cameraProvider = it
            }
            if (extensionsManager == null) {
                extensionsManager = runCatching {
                    ExtensionsManager.getInstanceAsync(context, provider).awaitCompat(context)
                }.getOrNull()
            }
            Unit
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun bind(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        mode: CameraMode,
        isFrontCamera: Boolean,
        flashOption: FlashOption,
        hdrEnabled: Boolean,
        aspectRatio: AspectRatioOption,
        videoQuality: VideoQualityOption,
        enableHistogram: Boolean,
        proManual: ProManualState,
        onCapabilities: (CameraCapabilities) -> Unit,
        onHistogram: (List<Float>) -> Unit,
        onBarcodeDetected: (ScanResult) -> Unit = {},
        onError: (String) -> Unit
    ) {
        val provider = cameraProvider ?: return
        boundPreviewView = previewView

        val baseSelector = if (isFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        val resolvedBaseSelector = when {
            runCatching { provider.hasCamera(baseSelector) }.getOrDefault(false) -> baseSelector
            runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false) ->
                CameraSelector.DEFAULT_BACK_CAMERA
            runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false) ->
                CameraSelector.DEFAULT_FRONT_CAMERA
            else -> {
                onError("No camera lens detected on this device.")
                return
            }
        }

        val extMgr = extensionsManager
        val hasNightExt = extMgr?.isExtensionAvailable(resolvedBaseSelector, ExtensionMode.NIGHT) == true
        val hasPortraitExt = extMgr?.isExtensionAvailable(resolvedBaseSelector, ExtensionMode.BOKEH) == true
        val hasHdrExt = extMgr?.isExtensionAvailable(resolvedBaseSelector, ExtensionMode.HDR) == true

        val selector = when {
            mode == CameraMode.NIGHT && hasNightExt && extMgr != null ->
                extMgr.getExtensionEnabledCameraSelector(resolvedBaseSelector, ExtensionMode.NIGHT)
            mode == CameraMode.PORTRAIT && hasPortraitExt && extMgr != null ->
                extMgr.getExtensionEnabledCameraSelector(resolvedBaseSelector, ExtensionMode.BOKEH)
            mode != CameraMode.VIDEO && mode != CameraMode.PRO && mode != CameraMode.SCAN &&
                hdrEnabled && hasHdrExt && extMgr != null ->
                extMgr.getExtensionEnabledCameraSelector(resolvedBaseSelector, ExtensionMode.HDR)
            else -> resolvedBaseSelector
        }

        val rotation = currentDisplayRotation()
        val aspectStrategy = when (aspectRatio) {
            AspectRatioOption.RATIO_16_9 -> AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
            AspectRatioOption.RATIO_4_3, AspectRatioOption.RATIO_1_1 -> AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
        }
        val resolutionSelector = ResolutionSelector.Builder()
            .setAspectRatioStrategy(aspectStrategy)
            .build()

        val preview = Preview.Builder()
            .setTargetRotation(rotation)
            .setResolutionSelector(resolutionSelector)
            .build()
            .also { it.surfaceProvider = previewView.surfaceProvider }
        previewUseCase = preview

        val useCases = mutableListOf<androidx.camera.core.UseCase>(preview)

        when (mode) {
            CameraMode.VIDEO -> {
                val matchedInfo = runCatching {
                    resolvedBaseSelector.filter(provider.availableCameraInfos).firstOrNull()
                }.getOrNull()
                val validatedQualities = matchedInfo?.let { queryValidatedVideoQualities(it) }.orEmpty()
                if (validatedQualities.isNotEmpty()) {
                    val preferredQuality = videoQuality.toCameraXQuality()
                    val orderedQualities = buildList {
                        if (validatedQualities.contains(preferredQuality)) add(preferredQuality)
                        validatedQualities.forEach { q ->
                            if (!contains(q)) add(q)
                        }
                    }
                    val fallbackTarget = orderedQualities.last()
                    val qualitySelector = QualitySelector.fromOrderedList(
                        orderedQualities,
                        androidx.camera.video.FallbackStrategy.lowerQualityOrHigherThan(fallbackTarget)
                    )
                    val recorder = Recorder.Builder()
                        .setVideoCapabilitiesSource(Recorder.VIDEO_CAPABILITIES_SOURCE_CODEC_CAPABILITIES)
                        .setQualitySelector(qualitySelector)
                        .build()
                    val vc = VideoCapture.Builder(recorder)
                        .setDynamicRange(DynamicRange.SDR)
                        .setTargetRotation(rotation)
                        .build()
                    videoCapture = vc
                    imageCapture = null
                    useCases.add(vc)
                } else {
                    // Camera lens exposes no codec-compatible video output sizes: keep Preview alive cleanly.
                    videoCapture = null
                    imageCapture = null
                }
            }
            CameraMode.SCAN -> {
                imageCapture = null
                videoCapture = null
            }
            else -> {
                val ic = ImageCapture.Builder()
                    .setCaptureMode(
                        if (mode == CameraMode.NIGHT || mode == CameraMode.PRO) {
                            ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                        } else {
                            ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                        }
                    )
                    .setFlashMode(flashOption.toCameraX())
                    .setTargetRotation(rotation)
                    .setResolutionSelector(resolutionSelector)
                    .build()
                imageCapture = ic
                videoCapture = null
                useCases.add(ic)
            }
        }

        if (mode == CameraMode.SCAN || enableHistogram) {
            val ia = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setTargetRotation(rotation)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(analysisExecutor) { image ->
                        if (mode == CameraMode.SCAN) {
                            analyzeBarcodeFrame(image, onBarcodeDetected)
                        } else {
                            val now = System.currentTimeMillis()
                            if (now - lastHistogramEmitMs >= 85L) {
                                lastHistogramEmitMs = now
                                onHistogram(computeLumaHistogram(image, 48))
                            }
                            image.close()
                        }
                    }
                }
            imageAnalysis = ia
            useCases.add(ia)
        } else {
            imageAnalysis = null
        }

        runCatching {
            provider.unbindAll()
            val camera = provider.bindToLifecycle(
                lifecycleOwner,
                selector,
                *useCases.toTypedArray()
            )
            activeCamera = camera
            val caps = readCapabilities(camera, hasNightExt, hasPortraitExt, hasHdrExt)
            onCapabilities(caps)

            if (mode == CameraMode.PRO) {
                applyProManualControls(proManual, caps)
            }
            if (mode == CameraMode.VIDEO && flashOption == FlashOption.ON && caps.hasFlash) {
                camera.cameraControl.enableTorch(true)
            } else {
                camera.cameraControl.enableTorch(false)
            }
        }.onFailure { err ->
            // If an extension or VideoCapture failed unexpectedly, retry safely with Preview only/standard selector.
            if (selector != resolvedBaseSelector) {
                runCatching {
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        resolvedBaseSelector,
                        *useCases.toTypedArray()
                    )
                    activeCamera = camera
                    onCapabilities(readCapabilities(camera, false, false, false))
                }.onFailure { retryErr ->
                    onError(retryErr.localizedMessage ?: "Unable to start camera preview.")
                }
            } else if (mode == CameraMode.VIDEO && videoCapture != null) {
                videoCapture = null
                runCatching {
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        resolvedBaseSelector,
                        preview
                    )
                    activeCamera = camera
                    onCapabilities(readCapabilities(camera, false, false, false))
                }.onFailure { retryErr ->
                    onError(retryErr.localizedMessage ?: "Unable to start camera preview.")
                }
            } else {
                onError(err.localizedMessage ?: "Unable to start camera preview.")
            }
        }
    }

    private fun VideoQualityOption.toCameraXQuality(): Quality = when (this) {
        VideoQualityOption.HD_720P -> Quality.HD
        VideoQualityOption.FHD_1080P -> Quality.FHD
        VideoQualityOption.UHD_4K -> Quality.UHD
    }

    /**
     * Derives supported video qualities directly from StreamConfigurationMap (MediaRecorder &
     * ImageFormat.PRIVATE sizes) and MediaCodecList encoders to match
     * Recorder.VIDEO_CAPABILITIES_SOURCE_CODEC_CAPABILITIES without querying CamcorderProfile
     * or triggering MediaProfiles / CapabilitiesByQuality error logs.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    private fun queryValidatedVideoQualities(cameraInfo: CameraInfo): List<Quality> {
        val c2Info = runCatching { Camera2CameraInfo.from(cameraInfo) }.getOrNull() ?: return emptyList()
        val cameraId = c2Info.cameraId
        cachedVideoQualities[cameraId]?.let { return it }

        val availCaps = runCatching {
            c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        }.getOrNull()
        if (availCaps == null || !availCaps.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE)) {
            cachedVideoQualities[cameraId] = emptyList()
            return emptyList()
        }

        val streamMap = runCatching {
            c2Info.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        }.getOrNull()
        val recorderSizes: Set<Size> = streamMap?.getOutputSizes(MediaRecorder::class.java)?.toSet().orEmpty()
        val privateSizes: Set<Size> = streamMap?.getOutputSizes(ImageFormat.PRIVATE)?.toSet().orEmpty()

        if (recorderSizes.isEmpty() || privateSizes.isEmpty()) {
            cachedVideoQualities[cameraId] = emptyList()
            return emptyList()
        }

        val videoEncoders = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { codec ->
                codec.isEncoder && codec.supportedTypes.any {
                    it.equals("video/avc", ignoreCase = true) ||
                        it.equals("video/hevc", ignoreCase = true)
                }
            }
        }.getOrDefault(emptyList())

        fun supportsSize(sizes: List<Size>): Boolean = sizes.any { target ->
            recorderSizes.contains(target) &&
                privateSizes.contains(target) &&
                videoEncoders.any { codec ->
                    codec.supportedTypes.any { mime ->
                        (mime.equals("video/avc", ignoreCase = true) ||
                            mime.equals("video/hevc", ignoreCase = true)) &&
                            runCatching {
                                val vCaps = codec.getCapabilitiesForType(mime).videoCapabilities
                                    ?: return@runCatching false
                                vCaps.isSizeSupported(target.width, target.height) &&
                                    target.width % vCaps.widthAlignment == 0 &&
                                    target.height % vCaps.heightAlignment == 0
                            }.getOrDefault(false)
                    }
                }
        }

        val result = buildList {
            if (supportsSize(listOf(Size(720, 480), Size(640, 480)))) add(Quality.SD)
            if (supportsSize(listOf(Size(1280, 720)))) add(Quality.HD)
            if (supportsSize(listOf(Size(1920, 1080)))) add(Quality.FHD)
            if (supportsSize(listOf(Size(3840, 2160)))) add(Quality.UHD)
        }
        cachedVideoQualities[cameraId] = result
        return result
    }

    private fun Quality.toVideoQualityOption(): VideoQualityOption? = when (this) {
        Quality.HD -> VideoQualityOption.HD_720P
        Quality.FHD -> VideoQualityOption.FHD_1080P
        Quality.UHD -> VideoQualityOption.UHD_4K
        else -> null
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun readCapabilities(
        camera: Camera,
        hasNightExt: Boolean,
        hasPortraitExt: Boolean,
        hasHdrExt: Boolean
    ): CameraCapabilities {
        val info = camera.cameraInfo
        val zoom = info.zoomState.value
        val expRange: Range<Int>? = info.exposureState.exposureCompensationRange
        val expStep = info.exposureState.exposureCompensationStep.toFloat()

        var supportsManualSensor = false
        var supportsManualFocus = false
        var isoMin = 50
        var isoMax = 3200
        var minFocusDist = 10f

        runCatching {
            val c2 = Camera2CameraInfo.from(info)
            val caps = c2.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
            supportsManualSensor = caps?.contains(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR
            ) == true
            val isoRange = c2.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            if (isoRange != null) {
                isoMin = isoRange.lower
                isoMax = isoRange.upper
            }
            val focusDist = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
            if (focusDist != null && focusDist > 0f) {
                minFocusDist = focusDist
                supportsManualFocus = true
            }
        }

        val supportedQualities = queryValidatedVideoQualities(info)
            .mapNotNull { it.toVideoQualityOption() }
            .distinct()
            .ifEmpty { listOf(VideoQualityOption.HD_720P, VideoQualityOption.FHD_1080P) }

        return CameraCapabilities(
            minZoom = zoom?.minZoomRatio ?: 1f,
            maxZoom = (zoom?.maxZoomRatio ?: 5f).coerceAtLeast(1f),
            exposureMin = expRange?.lower ?: -6,
            exposureMax = expRange?.upper ?: 6,
            exposureStep = if (expStep > 0f) expStep else 0.33f,
            hasFlash = info.hasFlashUnit(),
            supportsManualSensor = supportsManualSensor,
            supportsManualFocus = supportsManualFocus,
            isoMin = isoMin,
            isoMax = isoMax,
            minFocusDistance = minFocusDist,
            hasNightExtension = hasNightExt,
            hasPortraitExtension = hasPortraitExt,
            hasHdrExtension = hasHdrExt,
            supportedVideoQualities = supportedQualities
        )
    }

    fun setZoomRatio(ratio: Float) {
        val camera = activeCamera ?: return
        val zoomState = camera.cameraInfo.zoomState.value
        val minZ = zoomState?.minZoomRatio ?: 1f
        val maxZ = zoomState?.maxZoomRatio ?: 10f
        camera.cameraControl.setZoomRatio(ratio.coerceIn(minZ, maxZ))
    }

    fun setExposureIndex(index: Int) {
        val camera = activeCamera ?: return
        val state = camera.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) return
        val clamped = index.coerceIn(
            state.exposureCompensationRange.lower,
            state.exposureCompensationRange.upper
        )
        camera.cameraControl.setExposureCompensationIndex(clamped)
    }

    fun updateFlash(option: FlashOption, mode: CameraMode) {
        imageCapture?.flashMode = option.toCameraX()
        val camera = activeCamera ?: return
        if (mode == CameraMode.VIDEO && camera.cameraInfo.hasFlashUnit()) {
            camera.cameraControl.enableTorch(option == FlashOption.ON)
        } else if (mode != CameraMode.SCAN) {
            camera.cameraControl.enableTorch(false)
        }
    }

    fun setTorchEnabled(enabled: Boolean) {
        val camera = activeCamera ?: return
        if (camera.cameraInfo.hasFlashUnit()) {
            camera.cameraControl.enableTorch(enabled)
        }
    }

    fun resetBarcodeDebounce() {
        lastBarcodeValue = ""
        lastBarcodeEmitMs = 0L
    }

    @androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
    private fun analyzeBarcodeFrame(imageProxy: ImageProxy, onBarcodeDetected: (ScanResult) -> Unit) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        barcodeScanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() } ?: return@addOnSuccessListener
                val raw = match.rawValue.orEmpty().trim()
                val now = System.currentTimeMillis()
                if (raw == lastBarcodeValue && now - lastBarcodeEmitMs < 1600L) return@addOnSuccessListener
                lastBarcodeValue = raw
                lastBarcodeEmitMs = now
                val urlCandidate = match.valueType == Barcode.TYPE_URL ||
                    raw.startsWith("http://", ignoreCase = true) ||
                    raw.startsWith("https://", ignoreCase = true) ||
                    raw.startsWith("www.", ignoreCase = true)
                val normalizedDisplay = match.displayValue?.takeIf { it.isNotBlank() } ?: raw
                val result = ScanResult(
                    rawValue = raw,
                    displayValue = normalizedDisplay,
                    formatLabel = match.format.toReadableFormat(),
                    isUrl = urlCandidate,
                    detectedAtMs = now
                )
                ContextCompat.getMainExecutor(context).execute {
                    onBarcodeDetected(result)
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun Int.toReadableFormat(): String = when (this) {
        Barcode.FORMAT_QR_CODE -> "QR Code"
        Barcode.FORMAT_EAN_13 -> "EAN-13"
        Barcode.FORMAT_EAN_8 -> "EAN-8"
        Barcode.FORMAT_UPC_A -> "UPC-A"
        Barcode.FORMAT_UPC_E -> "UPC-E"
        Barcode.FORMAT_CODE_128 -> "Code 128"
        Barcode.FORMAT_CODE_39 -> "Code 39"
        Barcode.FORMAT_CODE_93 -> "Code 93"
        Barcode.FORMAT_ITF -> "ITF"
        Barcode.FORMAT_CODABAR -> "Codabar"
        Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
        Barcode.FORMAT_PDF417 -> "PDF417"
        Barcode.FORMAT_AZTEC -> "Aztec"
        else -> "Barcode"
    }

    fun tapToFocus(x: Float, y: Float, onComplete: (Boolean) -> Unit) {
        val view = boundPreviewView ?: return
        val camera = activeCamera ?: return
        val factory = view.meteringPointFactory
        val point = factory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .setAutoCancelDuration(4, TimeUnit.SECONDS)
            .build()
        val future = camera.cameraControl.startFocusAndMetering(action)
        future.addListener({
            val locked = runCatching { future.get().isFocusSuccessful }.getOrDefault(false)
            onComplete(locked)
        }, ContextCompat.getMainExecutor(context))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    fun applyProManualControls(manual: ProManualState, capabilities: CameraCapabilities) {
        val camera = activeCamera ?: return
        runCatching {
            val c2Control = Camera2CameraControl.from(camera.cameraControl)
            val builder = CaptureRequestOptions.Builder()

            val awbMode = when (manual.whiteBalance) {
                WhiteBalancePreset.AUTO -> CaptureRequest.CONTROL_AWB_MODE_AUTO
                WhiteBalancePreset.DAYLIGHT -> CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT
                WhiteBalancePreset.CLOUDY -> CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT
                WhiteBalancePreset.TUNGSTEN -> CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT
                WhiteBalancePreset.FLUORESCENT -> CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT
            }
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, awbMode)

            if (capabilities.supportsManualSensor && (manual.iso != null || manual.shutterSpeedNs != null)) {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_OFF
                )
                manual.iso?.let { iso ->
                    builder.setCaptureRequestOption(
                        CaptureRequest.SENSOR_SENSITIVITY,
                        iso.coerceIn(capabilities.isoMin, capabilities.isoMax)
                    )
                }
                manual.shutterSpeedNs?.let { ss ->
                    builder.setCaptureRequestOption(
                        CaptureRequest.SENSOR_EXPOSURE_TIME,
                        ss
                    )
                }
            } else {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_MODE,
                    CaptureRequest.CONTROL_AE_MODE_ON
                )
            }

            if (capabilities.supportsManualFocus && manual.manualFocusDistance != null) {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_OFF
                )
                builder.setCaptureRequestOption(
                    CaptureRequest.LENS_FOCUS_DISTANCE,
                    manual.manualFocusDistance.coerceIn(0f, capabilities.minFocusDistance)
                )
            } else {
                builder.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AF_MODE,
                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                )
            }

            c2Control.setCaptureRequestOptions(builder.build())
        }
    }

    fun takePhoto(
        aspectRatio: AspectRatioOption,
        isFrontCamera: Boolean,
        mirrorFrontSelfie: Boolean,
        watermarkEnabled: Boolean,
        watermarkText: String,
        watermarkIncludeTimestamp: Boolean,
        watermarkPosition: WatermarkPosition,
        onSaved: (CapturedMedia) -> Unit,
        onError: (String) -> Unit
    ) {
        val ic = imageCapture ?: run {
            onError("Camera is not ready yet.")
            return
        }
        ic.targetRotation = currentDisplayRotation()
        val displayName = CameraMediaHelper.createPhotoFileName()
        val contentValues = CameraMediaHelper.createPhotoContentValues(displayName)

        if (aspectRatio == AspectRatioOption.RATIO_1_1 || watermarkEnabled) {
            ic.takePicture(
                ioExecutor,
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        val result = runCatching {
                            saveProcessedImage(
                                image = image,
                                displayName = displayName,
                                contentValues = contentValues,
                                cropSquare = aspectRatio == AspectRatioOption.RATIO_1_1,
                                mirrorHorizontal = isFrontCamera && mirrorFrontSelfie,
                                watermarkEnabled = watermarkEnabled,
                                watermarkText = watermarkText,
                                watermarkIncludeTimestamp = watermarkIncludeTimestamp,
                                watermarkPosition = watermarkPosition
                            )
                        }
                        image.close()
                        ContextCompat.getMainExecutor(context).execute {
                            result.onSuccess(onSaved).onFailure {
                                onError(it.localizedMessage ?: "Failed to save photo.")
                            }
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        ContextCompat.getMainExecutor(context).execute {
                            onError(exception.localizedMessage ?: "Capture failed.")
                        }
                    }
                }
            )
        } else {
            val metadata = ImageCapture.Metadata().apply {
                isReversedHorizontal = isFrontCamera && mirrorFrontSelfie
            }
            val outputOptions = ImageCapture.OutputFileOptions.Builder(
                context.contentResolver,
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ).setMetadata(metadata).build()

            ic.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        val uri = outputFileResults.savedUri
                        if (uri != null) {
                            onSaved(CameraMediaHelper.loadMediaMetadata(context, uri, isVideoHint = false))
                        } else {
                            onError("Photo saved but URI was unavailable.")
                        }
                    }

                    override fun onError(exception: ImageCaptureException) {
                        onError(exception.localizedMessage ?: "Photo capture failed.")
                    }
                }
            )
        }
    }

    private fun saveProcessedImage(
        image: ImageProxy,
        displayName: String,
        contentValues: android.content.ContentValues,
        cropSquare: Boolean,
        mirrorHorizontal: Boolean,
        watermarkEnabled: Boolean,
        watermarkText: String,
        watermarkIncludeTimestamp: Boolean,
        watermarkPosition: WatermarkPosition
    ): CapturedMedia {
        val buffer = image.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: error("Unable to decode captured frame.")
        val matrix = Matrix().apply {
            postRotate(image.imageInfo.rotationDegrees.toFloat())
            if (mirrorHorizontal) postScale(-1f, 1f)
        }
        val oriented = Bitmap.createBitmap(
            rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true
        )
        val framed = if (cropSquare) {
            val side = min(oriented.width, oriented.height)
            val left = (oriented.width - side) / 2
            val top = (oriented.height - side) / 2
            Bitmap.createBitmap(oriented, left, top, side, side)
        } else {
            oriented
        }

        val finalBitmap = if (watermarkEnabled) {
            WatermarkRenderer.applyWatermark(
                source = framed,
                signatureText = watermarkText,
                includeTimestamp = watermarkIncludeTimestamp,
                position = watermarkPosition
            )
        } else {
            framed
        }

        val uri: Uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ) ?: error("Could not create MediaStore entry.")

        context.contentResolver.openOutputStream(uri)?.use { out ->
            if (!finalBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                error("Failed to compress JPEG.")
            }
        } ?: error("Could not open output stream.")

        val outW = finalBitmap.width
        val outH = finalBitmap.height
        if (oriented !== rawBitmap) rawBitmap.recycle()
        if (framed !== oriented) oriented.recycle()
        if (finalBitmap !== framed) finalBitmap.recycle()

        return CameraMediaHelper.loadMediaMetadata(context, uri, isVideoHint = false).copy(
            displayName = displayName,
            width = outW,
            height = outH
        )
    }

    @SuppressLint("MissingPermission")
    fun startRecording(
        enableAudio: Boolean,
        onStarted: () -> Unit,
        onStatus: (elapsedMs: Long, audioAmplitude: Float, isAudioActive: Boolean) -> Unit,
        onFinished: (CapturedMedia) -> Unit,
        onError: (String) -> Unit
    ) {
        val vc = videoCapture ?: run {
            onError("Video recording profile unavailable on this camera lens.")
            return
        }
        if (activeRecording != null) return
        vc.targetRotation = currentDisplayRotation()

        val displayName = CameraMediaHelper.createVideoFileName()
        val outputOptions = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(CameraMediaHelper.createVideoContentValues(displayName)).build()

        var pending = vc.output.prepareRecording(context, outputOptions)
        if (enableAudio) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> onStarted()
                is VideoRecordEvent.Status -> {
                    val audioStats = event.recordingStats.audioStats
                    val audioActive = audioStats.audioState == androidx.camera.video.AudioStats.AUDIO_STATE_ACTIVE
                    val rawAmp = if (audioActive) audioStats.audioAmplitude.toFloat().coerceIn(0f, 1f) else 0f
                    onStatus(
                        event.recordingStats.recordedDurationNanos / 1_000_000L,
                        rawAmp,
                        audioActive
                    )
                }
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    if (!event.hasError()) {
                        val uri = event.outputResults.outputUri
                        if (uri != Uri.EMPTY) {
                            onFinished(
                                CameraMediaHelper.loadMediaMetadata(context, uri, isVideoHint = true)
                            )
                        } else {
                            onError("Video saved without a readable URI.")
                        }
                    } else {
                        onError("Video recording stopped with error (${event.error}).")
                    }
                }
            }
        }
    }

    fun stopRecording() {
        activeRecording?.stop()
        activeRecording = null
    }

    fun release() {
        stopRecording()
        runCatching { cameraProvider?.unbindAll() }
        runCatching { barcodeScanner.close() }
        analysisExecutor.shutdown()
        ioExecutor.shutdown()
    }

    private fun FlashOption.toCameraX(): Int = when (this) {
        FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashOption.ON -> ImageCapture.FLASH_MODE_ON
        FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
    }

    private fun computeLumaHistogram(image: ImageProxy, bins: Int): List<Float> {
        val plane = image.planes.firstOrNull() ?: return List(bins) { 0f }
        val buffer = plane.buffer.duplicate()
        val counts = IntArray(bins)
        val total = buffer.remaining()
        val step = (total / 1800).coerceAtLeast(1)
        var maxCount = 1
        var idx = 0
        while (idx < total) {
            val luma = buffer.get(idx).toInt() and 0xFF
            val bin = ((luma * bins) / 256).coerceIn(0, bins - 1)
            val updated = ++counts[bin]
            if (updated > maxCount) maxCount = updated
            idx += step
        }
        return counts.map { (it.toFloat() / maxCount.toFloat()).coerceIn(0.03f, 1f) }
    }
}

private suspend fun <T> com.google.common.util.concurrent.ListenableFuture<T>.awaitCompat(
    context: Context
): T = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
    addListener(
        {
            try {
                cont.resume(get()) { _, _, _ -> }
            } catch (e: Exception) {
                cont.resumeWith(Result.failure(e))
            }
        },
        ContextCompat.getMainExecutor(context)
    )
}
