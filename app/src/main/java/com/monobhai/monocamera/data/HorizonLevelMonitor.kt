package com.monobhai.monocamera.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class HorizonLevelMonitor(private val context: Context) {

    fun readings(): Flow<HorizonReading> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            trySend(HorizonReading())
            close()
            return@callbackFlow
        }

        var smoothRoll = 0f
        var smoothPitch = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotation = context.getSystemService(DisplayManager::class.java)
                    ?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0

                val rx: Float
                val ry: Float
                when (rotation) {
                    Surface.ROTATION_90 -> {
                        rx = -event.values[1]
                        ry = event.values[0]
                    }
                    Surface.ROTATION_180 -> {
                        rx = -event.values[0]
                        ry = -event.values[1]
                    }
                    Surface.ROTATION_270 -> {
                        rx = event.values[1]
                        ry = -event.values[0]
                    }
                    else -> {
                        rx = event.values[0]
                        ry = event.values[1]
                    }
                }
                val rz = event.values[2]
                val normXY = sqrt(rx * rx + ry * ry).coerceAtLeast(0.001f)
                val roll = Math.toDegrees(atan2(-rx.toDouble(), ry.toDouble())).toFloat()
                    .coerceIn(-45f, 45f)
                val pitch = Math.toDegrees(atan2(rz.toDouble(), normXY.toDouble())).toFloat()
                    .coerceIn(-45f, 45f)

                // Low-pass smoothing for silky 60/120Hz glass feel
                smoothRoll = smoothRoll * 0.82f + roll * 0.18f
                smoothPitch = smoothPitch * 0.82f + pitch * 0.18f

                val level = abs(smoothRoll) <= 1.2f && abs(smoothPitch) <= 2.2f
                trySend(HorizonReading(smoothRoll, smoothPitch, level))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
