package com.eli.ballisticspec.shared

import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BleDeviceScanResult
import com.eli.ballisticspec.domain.ble.BleGattPacketParser
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Push-fed iOS [DeviceSensorRepository] bridged from Apple `CoreMotion` (`CMMotionManager` and
 * `CMAltimeter`) in `BallisticSpecSharedBridge`.
 */
class IosCoreMotionSensorRepository : DeviceSensorRepository {
    private val _sensors = MutableStateFlow(DeviceSensorSnapshot())

    var onStartMonitoring: (() -> Unit)? = null
    var onStopMonitoring: (() -> Unit)? = null

    override fun observeSensors(): Flow<DeviceSensorSnapshot> = _sensors.asStateFlow()

    fun beginHardwareUpdates() {
        onStartMonitoring?.invoke()
    }

    fun endHardwareUpdates() {
        onStopMonitoring?.invoke()
    }

    fun publishReading(
        hasPressure: Boolean,
        pressureHpa: Float,
        pitchDegrees: Float,
        rollDegrees: Float,
        azimuthDegrees: Float,
        isBarometerAvailable: Boolean,
        isOrientationAvailable: Boolean,
    ) {
        _sensors.value = DeviceSensorSnapshot(
            stationPressureHpa = if (hasPressure && pressureHpa.isFinite()) pressureHpa else null,
            pitchInclineDegrees = if (pitchDegrees.isFinite()) pitchDegrees else 0f,
            rollCantDegrees = if (rollDegrees.isFinite()) rollDegrees else 0f,
            azimuthHeadingDegrees = if (azimuthDegrees.isFinite()) azimuthDegrees else 0f,
            isBarometerAvailable = isBarometerAvailable,
            isOrientationAvailable = isOrientationAvailable,
        )
    }
}

/**
 * Push-fed iOS [BlePeripheralRepository] bridged from Apple `CoreBluetooth` (`CBCentralManager` +
 * `CBPeripheral`) and routing raw Environmental Sensing characteristics through shared [BleGattPacketParser].
 */
class IosCoreBluetoothBleRepository : BlePeripheralRepository {
    private val _connectionState = MutableStateFlow(BleConnectionState.DISCONNECTED)
    private val _liveData = MutableStateFlow<BlePeripheralData?>(null)
    private val _scanResults = MutableSharedFlow<BleDeviceScanResult>(extraBufferCapacity = 32)

    var onStartScanRequested: (() -> Unit)? = null
    var onStopScanRequested: (() -> Unit)? = null
    var onConnectRequested: ((String) -> Unit)? = null
    var onDisconnectRequested: (() -> Unit)? = null

    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()
    override val liveData: StateFlow<BlePeripheralData?> = _liveData.asStateFlow()

    override fun startScan(): Flow<BleDeviceScanResult> {
        _connectionState.value = BleConnectionState.SCANNING
        onStartScanRequested?.invoke()
        return _scanResults.asSharedFlow()
    }

    override fun stopScan() {
        if (_connectionState.value == BleConnectionState.SCANNING) {
            _connectionState.value = BleConnectionState.DISCONNECTED
        }
        onStopScanRequested?.invoke()
    }

    override fun connect(deviceAddress: String) {
        _connectionState.value = BleConnectionState.CONNECTING
        onConnectRequested?.invoke(deviceAddress)
    }

    override fun disconnect() {
        _connectionState.value = BleConnectionState.DISCONNECTED
        onDisconnectRequested?.invoke()
    }

    fun publishConnectionState(state: BleConnectionState) {
        _connectionState.value = state
    }

    fun publishDiscoveredDevice(name: String, address: String, rssi: Int) {
        _scanResults.tryEmit(BleDeviceScanResult(name = name, address = address, rssi = rssi))
    }

    fun publishGattPayloadHex(
        deviceName: String,
        characteristicUuid: String,
        hexPayload: String,
    ) {
        val bytes = decodeHexBytes(hexPayload) ?: return
        _liveData.value = BleGattPacketParser.parse(
            previous = _liveData.value,
            deviceName = deviceName,
            characteristicUuid = characteristicUuid,
            data = bytes,
        )
    }

    private fun decodeHexBytes(hex: String): ByteArray? {
        val clean = hex.trim().replace(" ", "")
        if (clean.isEmpty() || clean.length % 2 != 0) return null
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            val byteVal = clean.substring(i * 2, i * 2 + 2).toIntOrNull(16) ?: return null
            out[i] = byteVal.toByte()
        }
        return out
    }
}
