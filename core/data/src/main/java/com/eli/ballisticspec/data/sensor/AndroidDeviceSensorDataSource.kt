package com.eli.ballisticspec.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.hypot
import kotlin.math.atan2

/**
 * Android SensorManager implementation of DeviceSensorRepository.
 * Streams real-time station barometric pressure, pitch incline, and roll cant.
 */
class AndroidDeviceSensorDataSource(
    context: Context
) : DeviceSensorRepository {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    override fun observeSensors(): Flow<DeviceSensorSnapshot> = callbackFlow {
        if (sensorManager == null) {
            trySend(DeviceSensorSnapshot())
            close()
            return@callbackFlow
        }

        val pressureSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        var currentPressure: Float? = null
        var currentPitch = 0.0f
        var currentRoll = 0.0f
        var currentAzimuth = 0.0f

        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return

                when (event.sensor.type) {
                    Sensor.TYPE_PRESSURE -> {
                        if (event.values.isEmpty() || !event.values[0].isFinite()) return
                        currentPressure = event.values[0]
                    }
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        if (event.values.size < 3 || event.values.any { !it.isFinite() }) return
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientationAngles)
                        if (orientationAngles.any { !it.isFinite() }) return

                        // orientationAngles: [0] = azimuth (-pi to pi), [1] = pitch (-pi/2 to pi/2), [2] = roll (-pi to pi)
                        val azimuthDeg = (Math.toDegrees(orientationAngles[0].toDouble()).toFloat() + 360f) % 360f
                        val pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                        val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

                        currentAzimuth = azimuthDeg
                        currentPitch = pitchDeg
                        currentRoll = rollDeg
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (rotationSensor == null) {
                            if (event.values.size < 3) return
                            val ax = event.values[0]
                            val ay = event.values[1]
                            val az = event.values[2]
                            if (!ax.isFinite() || !ay.isFinite() || !az.isFinite() ||
                                (ax == 0f && ay == 0f && az == 0f)) return

                            // Match getOrientation pitch: top edge toward ground is positive.
                            val pitchDeg = Math.toDegrees(
                                atan2(-ay.toDouble(), hypot(ax.toDouble(), az.toDouble()))
                            ).toFloat()
                            val rollDeg = Math.toDegrees(atan2(-ax.toDouble(), az.toDouble())).toFloat()

                            currentPitch = pitchDeg
                            currentRoll = rollDeg
                        }
                    }
                }

                trySend(
                    DeviceSensorSnapshot(
                        stationPressureHpa = currentPressure,
                        pitchInclineDegrees = currentPitch,
                        rollCantDegrees = currentRoll,
                        azimuthHeadingDegrees = currentAzimuth,
                        isBarometerAvailable = pressureSensor != null,
                        isOrientationAvailable = rotationSensor != null || gravitySensor != null
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // No-op
            }
        }

        pressureSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        rotationSensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        } ?: gravitySensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }

        // Emit initial snapshot immediately
        trySend(
            DeviceSensorSnapshot(
                stationPressureHpa = currentPressure,
                pitchInclineDegrees = currentPitch,
                rollCantDegrees = currentRoll,
                azimuthHeadingDegrees = currentAzimuth,
                isBarometerAvailable = pressureSensor != null,
                isOrientationAvailable = rotationSensor != null || gravitySensor != null
            )
        )

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
