package com.monobhai.monocamera.data

import android.media.MediaActionSound

class CameraSoundHelper {
    private val sound = runCatching {
        MediaActionSound().apply {
            load(MediaActionSound.SHUTTER_CLICK)
            load(MediaActionSound.START_VIDEO_RECORDING)
            load(MediaActionSound.STOP_VIDEO_RECORDING)
        }
    }.getOrNull()

    fun playShutter(enabled: Boolean) {
        if (!enabled) return
        runCatching { sound?.play(MediaActionSound.SHUTTER_CLICK) }
    }

    fun playVideoStart(enabled: Boolean) {
        if (!enabled) return
        runCatching { sound?.play(MediaActionSound.START_VIDEO_RECORDING) }
    }

    fun playVideoStop(enabled: Boolean) {
        if (!enabled) return
        runCatching { sound?.play(MediaActionSound.STOP_VIDEO_RECORDING) }
    }

    fun release() {
        runCatching { sound?.release() }
    }
}
