package com.eli.ballisticspec.domain.sensor

import kotlinx.coroutines.flow.Flow

/**
 * Snapshot of real-time physical device orientation and atmospheric sensors.
 */
data class DeviceSensorSnapshot(
    val stationPressureHpa: Float? = null,
    val pitchInclineDegrees: Float = 0.0f,
    val rollCantDegrees: Float = 0.0f,
    val azimuthHeadingDegrees: Float = 0.0f,
    val isBarometerAvailable: Boolean = false,
    val isOrientationAvailable: Boolean = false
)

/**
 * Domain boundary contract for device sensor acquisition.
 */
interface DeviceSensorRepository {
    fun observeSensors(): Flow<DeviceSensorSnapshot>
}
