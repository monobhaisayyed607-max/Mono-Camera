package com.monobhai.monocamera.data

import android.net.Uri
import android.os.Build

enum class CameraMode(val label: String) {
    NIGHT("Night"),
    PORTRAIT("Portrait"),
    PHOTO("Photo"),
    VIDEO("Video"),
    PRO("Pro"),
    SCAN("Scan")
}

enum class WatermarkPosition(val label: String) {
    BOTTOM_LEFT("Left"),
    BOTTOM_CENTER("Center"),
    BOTTOM_RIGHT("Right")
}

data class ScanResult(
    val rawValue: String,
    val displayValue: String,
    val formatLabel: String,
    val isUrl: Boolean,
    val detectedAtMs: Long
)

enum class FlashOption(val label: String) {
    AUTO("Auto"),
    ON("On"),
    OFF("Off");

    fun next(): FlashOption = when (this) {
        AUTO -> ON
        ON -> OFF
        OFF -> AUTO
    }
}

enum class GridMode(val label: String) {
    OFF("Off"),
    THIRDS("3×3"),
    GOLDEN("Golden"),
    CROSS("Cross");

    fun next(): GridMode = when (this) {
        OFF -> THIRDS
        THIRDS -> GOLDEN
        GOLDEN -> CROSS
        CROSS -> OFF
    }
}

enum class AspectRatioOption(val label: String, val ratio: Float) {
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    RATIO_1_1("1:1", 1f)
}

enum class VideoQualityOption(val label: String, val shortLabel: String) {
    HD_720P("HD 720p", "720p"),
    FHD_1080P("FHD 1080p", "1080p"),
    UHD_4K("UHD 4K", "4K")
}

enum class WhiteBalancePreset(val label: String) {
    AUTO("AWB"),
    DAYLIGHT("5500K"),
    CLOUDY("6500K"),
    TUNGSTEN("3200K"),
    FLUORESCENT("4200K")
}

enum class NightPreset(val label: String) {
    AUTO("Auto"),
    HANDHELD("Handheld"),
    LONG_EXP("Long Exp")
}

enum class PortraitPreset(val label: String) {
    NATURAL("Natural"),
    STUDIO("Studio"),
    MONO_KEY("Mono Key")
}

enum class ProParameter(val label: String) {
    ISO("ISO"),
    SHUTTER("SS"),
    WB("WB"),
    EV("EV"),
    FOCUS("AF/MF")
}

data class ProManualState(
    val iso: Int? = null, // null = Auto
    val shutterSpeedNs: Long? = null, // null = Auto
    val whiteBalance: WhiteBalancePreset = WhiteBalancePreset.AUTO,
    val manualFocusDistance: Float? = null // null = AF, 0f = infinity, max = close
) {
    val isManualActive: Boolean
        get() = iso != null || shutterSpeedNs != null ||
            whiteBalance != WhiteBalancePreset.AUTO || manualFocusDistance != null
}

data class CapturedMedia(
    val uriString: String,
    val isVideo: Boolean,
    val displayName: String,
    val timestampMs: Long,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L
) {
    val uri: Uri get() = Uri.parse(uriString)
}

data class CameraSettings(
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD_1080P,
    val gridMode: GridMode = GridMode.OFF,
    val mirrorFrontSelfie: Boolean = true,
    val shutterSound: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showHistogram: Boolean = false,
    val showLeveler: Boolean = true,
    val watermarkEnabled: Boolean = false,
    val watermarkText: String = "Mono Camera • 2027",
    val watermarkIncludeTimestamp: Boolean = true,
    val watermarkPosition: WatermarkPosition = WatermarkPosition.BOTTOM_LEFT,
    val lastCapture: CapturedMedia? = null
)

data class CameraCapabilities(
    val minZoom: Float = 1f,
    val maxZoom: Float = 5f,
    val exposureMin: Int = -6,
    val exposureMax: Int = 6,
    val exposureStep: Float = 0.33f,
    val hasFlash: Boolean = false,
    val supportsManualSensor: Boolean = false,
    val supportsManualFocus: Boolean = false,
    val isoMin: Int = 50,
    val isoMax: Int = 3200,
    val minFocusDistance: Float = 10f,
    val hasNightExtension: Boolean = false,
    val hasPortraitExtension: Boolean = false,
    val hasHdrExtension: Boolean = false,
    val supportedVideoQualities: List<VideoQualityOption> = listOf(
        VideoQualityOption.HD_720P,
        VideoQualityOption.FHD_1080P
    ),
    val apiSupportsScopedMediaStore: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
)

data class FocusReticleState(
    val xPx: Float = 0f,
    val yPx: Float = 0f,
    val visible: Boolean = false,
    val locked: Boolean = false,
    val id: Long = 0L
)

data class HorizonReading(
    val rollDeg: Float = 0f,
    val pitchDeg: Float = 0f,
    val isLevel: Boolean = true
)

data class CameraUiState(
    val mode: CameraMode = CameraMode.PHOTO,
    val isFrontCamera: Boolean = false,
    val flashOption: FlashOption = FlashOption.AUTO,
    val hdrEnabled: Boolean = false,
    val timerSeconds: Int = 0, // 0, 3, 10
    val countdownRemaining: Int = 0,
    val zoomRatio: Float = 1f,
    val exposureIndex: Int = 0,
    val nightPreset: NightPreset = NightPreset.AUTO,
    val portraitPreset: PortraitPreset = PortraitPreset.NATURAL,
    val activeProParam: ProParameter = ProParameter.ISO,
    val proManual: ProManualState = ProManualState(),
    val isCapturing: Boolean = false,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val audioAmplitude: Float = 0f,
    val isAudioActive: Boolean = false,
    val showShutterFlash: Boolean = false,
    val scanResult: ScanResult? = null,
    val isScanTorchOn: Boolean = false,
    val focusReticle: FocusReticleState = FocusReticleState(),
    val histogramBins: List<Float> = List(48) { 0.08f },
    val horizon: HorizonReading = HorizonReading(),
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val settings: CameraSettings = CameraSettings(),
    val showSettingsSheet: Boolean = false,
    val showPreviewSheet: Boolean = false,
    val previewMedia: CapturedMedia? = null,
    val cameraReady: Boolean = false,
    val cameraError: String? = null
) {
    val activeMedia: CapturedMedia?
        get() = previewMedia ?: settings.lastCapture
}

val ShutterSpeedPresetsNs: List<Pair<String, Long?>> = listOf(
    "Auto" to null,
    "1/2000" to 500_000L,
    "1/1000" to 1_000_000L,
    "1/500" to 2_000_000L,
    "1/250" to 4_000_000L,
    "1/125" to 8_000_000L,
    "1/60" to 16_666_667L,
    "1/30" to 33_333_333L,
    "1/15" to 66_666_667L,
    "1/8" to 125_000_000L,
    "1/4" to 250_000_000L,
    "1/2" to 500_000_000L,
    "1s" to 1_000_000_000L
)

val IsoPresets: List<Int?> = listOf(null, 50, 100, 200, 400, 800, 1600, 3200)
