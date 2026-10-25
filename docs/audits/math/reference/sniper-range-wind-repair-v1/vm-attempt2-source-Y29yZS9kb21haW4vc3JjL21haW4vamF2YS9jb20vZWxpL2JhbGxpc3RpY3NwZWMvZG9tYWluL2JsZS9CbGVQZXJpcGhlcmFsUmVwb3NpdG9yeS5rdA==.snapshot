package com.eli.ballisticspec.domain.ble

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class BleConnectionState {
    DISCONNECTED,
    SCANNING,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class BleDeviceScanResult(
    val name: String,
    val address: String,
    val rssi: Int
)

data class BlePeripheralData(
    val deviceName: String,
    val stationPressureHpa: Float? = null,
    val temperatureCelsius: Float? = null,
    val humidityPercent: Float? = null,
    val windSpeedMps: Float? = null,
    val targetRangeMeters: Float? = null,
    val lookAngleDegrees: Float? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

/**
 * Tactical hardware peripheral repository for Kestrel weather meters and Laser Rangefinders (LRF).
 */
interface BlePeripheralRepository {
    val connectionState: StateFlow<BleConnectionState>
    val liveData: StateFlow<BlePeripheralData?>

    fun startScan(): Flow<BleDeviceScanResult>
    fun stopScan()
    fun connect(deviceAddress: String)
    fun disconnect()
}
