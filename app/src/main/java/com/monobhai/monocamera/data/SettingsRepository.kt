package com.monobhai.monocamera.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.monoCameraDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mono_camera_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
        val VIDEO_QUALITY = stringPreferencesKey("video_quality")
        val GRID_MODE = stringPreferencesKey("grid_mode")
        val MIRROR_SELFIE = booleanPreferencesKey("mirror_selfie")
        val SHUTTER_SOUND = booleanPreferencesKey("shutter_sound")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SHOW_HISTOGRAM = booleanPreferencesKey("show_histogram")
        val SHOW_LEVELER = booleanPreferencesKey("show_leveler")
        val WATERMARK_ENABLED = booleanPreferencesKey("watermark_enabled")
        val WATERMARK_TEXT = stringPreferencesKey("watermark_text")
        val WATERMARK_TIMESTAMP = booleanPreferencesKey("watermark_timestamp")
        val WATERMARK_POSITION = stringPreferencesKey("watermark_position")
        val LAST_URI = stringPreferencesKey("last_capture_uri")
        val LAST_IS_VIDEO = booleanPreferencesKey("last_capture_is_video")
        val LAST_NAME = stringPreferencesKey("last_capture_name")
        val LAST_TIME = longPreferencesKey("last_capture_time")
        val LAST_WIDTH = intPreferencesKey("last_capture_width")
        val LAST_HEIGHT = intPreferencesKey("last_capture_height")
        val LAST_SIZE = longPreferencesKey("last_capture_size")
    }

    val settingsFlow: Flow<CameraSettings> = context.monoCameraDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            val ratio = prefs[Keys.ASPECT_RATIO]
                ?.let { runCatching { AspectRatioOption.valueOf(it) }.getOrNull() }
                ?: AspectRatioOption.RATIO_4_3
            val quality = prefs[Keys.VIDEO_QUALITY]
                ?.let { runCatching { VideoQualityOption.valueOf(it) }.getOrNull() }
                ?: VideoQualityOption.FHD_1080P
            val grid = prefs[Keys.GRID_MODE]
                ?.let { runCatching { GridMode.valueOf(it) }.getOrNull() }
                ?: GridMode.OFF
            val lastUri = prefs[Keys.LAST_URI]
            val lastCapture = if (!lastUri.isNullOrBlank()) {
                CapturedMedia(
                    uriString = lastUri,
                    isVideo = prefs[Keys.LAST_IS_VIDEO] ?: false,
                    displayName = prefs[Keys.LAST_NAME] ?: "MonoCapture",
                    timestampMs = prefs[Keys.LAST_TIME] ?: 0L,
                    width = prefs[Keys.LAST_WIDTH] ?: 0,
                    height = prefs[Keys.LAST_HEIGHT] ?: 0,
                    sizeBytes = prefs[Keys.LAST_SIZE] ?: 0L
                )
            } else null

            val watermarkPos = prefs[Keys.WATERMARK_POSITION]
                ?.let { runCatching { WatermarkPosition.valueOf(it) }.getOrNull() }
                ?: WatermarkPosition.BOTTOM_LEFT

            CameraSettings(
                aspectRatio = ratio,
                videoQuality = quality,
                gridMode = grid,
                mirrorFrontSelfie = prefs[Keys.MIRROR_SELFIE] ?: true,
                shutterSound = prefs[Keys.SHUTTER_SOUND] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                showHistogram = prefs[Keys.SHOW_HISTOGRAM] ?: false,
                showLeveler = prefs[Keys.SHOW_LEVELER] ?: true,
                watermarkEnabled = prefs[Keys.WATERMARK_ENABLED] ?: false,
                watermarkText = prefs[Keys.WATERMARK_TEXT] ?: "Mono Camera • 2027",
                watermarkIncludeTimestamp = prefs[Keys.WATERMARK_TIMESTAMP] ?: true,
                watermarkPosition = watermarkPos,
                lastCapture = lastCapture
            )
        }

    suspend fun setAspectRatio(option: AspectRatioOption) {
        context.monoCameraDataStore.edit { it[Keys.ASPECT_RATIO] = option.name }
    }

    suspend fun setVideoQuality(option: VideoQualityOption) {
        context.monoCameraDataStore.edit { it[Keys.VIDEO_QUALITY] = option.name }
    }

    suspend fun setGridMode(mode: GridMode) {
        context.monoCameraDataStore.edit { it[Keys.GRID_MODE] = mode.name }
    }

    suspend fun setMirrorFrontSelfie(enabled: Boolean) {
        context.monoCameraDataStore.edit { it[Keys.MIRROR_SELFIE] = enabled }
    }

    suspend fun setShutterSound(enabled: Boolean) {
        context.monoCameraDataStore.edit { it[Keys.SHUTTER_SOUND] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.monoCameraDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setShowHistogram(enabled: Boolean) {
        context.monoCameraDataStore.edit { it[Keys.SHOW_HISTOGRAM] = enabled }
    }

    suspend fun setShowLeveler(enabled: Boolean) {
        context.monoCameraDataStore.edit { it[Keys.SHOW_LEVELER] = enabled }
    }

    suspend fun setWatermarkEnabled(enabled: Boolean) {
        context.monoCameraDataStore.edit { it[Keys.WATERMARK_ENABLED] = enabled }
    }

    suspend fun setWatermarkText(text: String) {
        context.monoCameraDataStore.edit { it[Keys.WATERMARK_TEXT] = text.take(40) }
    }

    suspend fun setWatermarkIncludeTimestamp(enabled: Boolean) {
        context.monoCameraDataStore.edit { it[Keys.WATERMARK_TIMESTAMP] = enabled }
    }

    suspend fun setWatermarkPosition(position: WatermarkPosition) {
        context.monoCameraDataStore.edit { it[Keys.WATERMARK_POSITION] = position.name }
    }

    suspend fun saveLastCapture(media: CapturedMedia?) {
        context.monoCameraDataStore.edit { prefs ->
            if (media == null) {
                prefs.remove(Keys.LAST_URI)
                prefs.remove(Keys.LAST_IS_VIDEO)
                prefs.remove(Keys.LAST_NAME)
                prefs.remove(Keys.LAST_TIME)
                prefs.remove(Keys.LAST_WIDTH)
                prefs.remove(Keys.LAST_HEIGHT)
                prefs.remove(Keys.LAST_SIZE)
            } else {
                prefs[Keys.LAST_URI] = media.uriString
                prefs[Keys.LAST_IS_VIDEO] = media.isVideo
                prefs[Keys.LAST_NAME] = media.displayName
                prefs[Keys.LAST_TIME] = media.timestampMs
                prefs[Keys.LAST_WIDTH] = media.width
                prefs[Keys.LAST_HEIGHT] = media.height
                prefs[Keys.LAST_SIZE] = media.sizeBytes
            }
        }
    }

    suspend fun resetDefaults() {
        context.monoCameraDataStore.edit { prefs ->
            prefs[Keys.ASPECT_RATIO] = AspectRatioOption.RATIO_4_3.name
            prefs[Keys.VIDEO_QUALITY] = VideoQualityOption.FHD_1080P.name
            prefs[Keys.GRID_MODE] = GridMode.OFF.name
            prefs[Keys.MIRROR_SELFIE] = true
            prefs[Keys.SHUTTER_SOUND] = true
            prefs[Keys.HAPTICS] = true
            prefs[Keys.SHOW_HISTOGRAM] = false
            prefs[Keys.SHOW_LEVELER] = true
            prefs[Keys.WATERMARK_ENABLED] = false
            prefs[Keys.WATERMARK_TEXT] = "Mono Camera • 2027"
            prefs[Keys.WATERMARK_TIMESTAMP] = true
            prefs[Keys.WATERMARK_POSITION] = WatermarkPosition.BOTTOM_LEFT.name
        }
    }
}
