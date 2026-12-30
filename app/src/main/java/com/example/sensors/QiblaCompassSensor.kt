package com.example.sensors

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

data class CompassReading(
    val azimuthDegrees: Float,
    val hasSensor: Boolean,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
)

class QiblaCompassSensor(private val context: Context) {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun observeAzimuth(): Flow<CompassReading> = callbackFlow {
        val sm = sensorManager
        if (sm == null) {
            trySend(CompassReading(0f, hasSensor = false))
            close()
            return@callbackFlow
        }

        val rotationVector = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationVector == null && (accelerometer == null || magnetometer == null)) {
            trySend(CompassReading(0f, hasSensor = false))
            close()
            return@callbackFlow
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeo = false
        var lastSmoothed = 0f
        var initialized = false
        var lastAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

        val displayManager = context.getSystemService(DisplayManager::class.java)

        fun emitAzimuth(rawDeg: Float) {
            val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            val offset = when (rotation) {
                Surface.ROTATION_90 -> 90f
                Surface.ROTATION_180 -> 180f
                Surface.ROTATION_270 -> 270f
                else -> 0f
            }
            val target = ((rawDeg + offset) % 360f + 360f) % 360f
            val smoothed = if (!initialized) {
                initialized = true
                target
            } else {
                var diff = target - lastSmoothed
                if (diff > 180f) diff -= 360f
                if (diff < -180f) diff += 360f
                if (abs(diff) < 0.25f) lastSmoothed else ((lastSmoothed + diff * 0.18f) % 360f + 360f) % 360f
            }
            lastSmoothed = smoothed
            trySend(CompassReading(smoothed, hasSensor = true, accuracy = lastAccuracy))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val rotMatrix = FloatArray(9)
                        val orientation = FloatArray(3)
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        emitAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeo = true
                    }
                }
                if (rotationVector == null && hasGravity && hasGeo) {
                    val r = FloatArray(9)
                    val i = FloatArray(9)
                    if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                        val orientation = FloatArray(3)
                        SensorManager.getOrientation(r, orientation)
                        emitAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    lastAccuracy = accuracy
                }
            }
        }

        if (rotationVector != null) {
            sm.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else {
            sm.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose { sm.unregisterListener(listener) }
    }
}
