package com.eli.ballisticspec.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import com.eli.ballisticspec.domain.ble.BleConnectionState
import com.eli.ballisticspec.domain.ble.BleDeviceScanResult
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

/**
 * Android Bluetooth Low Energy data source for tactical weather meters (Kestrel) and LRF devices.
 */
class AndroidBlePeripheralDataSource(
    private val context: Context,
    private val externalScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : BlePeripheralRepository {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val _connectionState = MutableStateFlow(BleConnectionState.DISCONNECTED)
    override val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _liveData = MutableStateFlow<BlePeripheralData?>(null)
    override val liveData: StateFlow<BlePeripheralData?> = _liveData.asStateFlow()

    private var activeGatt: BluetoothGatt? = null

    companion object {
        // Standard Bluetooth SIG Environmental Sensing UUIDs
        val ENVIRONMENTAL_SENSING_SERVICE: UUID = UUID.fromString("0000181a-0000-1000-8000-00805f9b34fb")
        val PRESSURE_CHARACTERISTIC: UUID = UUID.fromString("00002a6d-0000-1000-8000-00805f9b34fb")
        val TEMPERATURE_CHARACTERISTIC: UUID = UUID.fromString("00002a6e-0000-1000-8000-00805f9b34fb")
        val HUMIDITY_CHARACTERISTIC: UUID = UUID.fromString("00002a6f-0000-1000-8000-00805f9b34fb")
        val WIND_SPEED_CHARACTERISTIC: UUID = UUID.fromString("00002a70-0000-1000-8000-00805f9b34fb")
        val TARGET_RANGE_CHARACTERISTIC: UUID = UUID.fromString("00002a6c-0000-1000-8000-00805f9b34fb")
    }

    @SuppressLint("MissingPermission")
    override fun startScan(): Flow<BleDeviceScanResult> = callbackFlow {
        val scanner = bluetoothAdapter?.bluetoothLeScanner
        if (scanner == null || !bluetoothAdapter.isEnabled) {
            _connectionState.value = BleConnectionState.ERROR
            channel.close()
            return@callbackFlow
        }

        _connectionState.value = BleConnectionState.SCANNING

        val scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val name = result.device.name ?: "Unknown BLE Device"
                trySend(
                    BleDeviceScanResult(
                        name = name,
                        address = result.device.address,
                        rssi = result.rssi
                    )
                )
            }

            override fun onScanFailed(errorCode: Int) {
                _connectionState.value = BleConnectionState.ERROR
            }
        }

        try {
            scanner.startScan(scanCallback)
        } catch (_: SecurityException) {
            _connectionState.value = BleConnectionState.ERROR
            channel.close()
        }

        awaitClose {
            try {
                scanner.stopScan(scanCallback)
            } catch (_: SecurityException) { }
            if (_connectionState.value == BleConnectionState.SCANNING) {
                _connectionState.value = BleConnectionState.DISCONNECTED
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun stopScan() {
        if (_connectionState.value == BleConnectionState.SCANNING) {
            _connectionState.value = BleConnectionState.DISCONNECTED
        }
    }

    @SuppressLint("MissingPermission")
    override fun connect(deviceAddress: String) {
        val adapter = bluetoothAdapter ?: return
        if (!adapter.isEnabled) return

        disconnect()
        _connectionState.value = BleConnectionState.CONNECTING

        val device = try {
            adapter.getRemoteDevice(deviceAddress)
        } catch (_: Exception) {
            _connectionState.value = BleConnectionState.ERROR
            return
        }

        val gattCallback = object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    _connectionState.value = BleConnectionState.CONNECTED
                    try {
                        gatt.discoverServices()
                    } catch (_: SecurityException) { }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    _connectionState.value = BleConnectionState.DISCONNECTED
                    activeGatt = null
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    readEnvironmentalCharacteristics(gatt)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    parseCharacteristic(characteristic, gatt.device.name ?: "BLE Sensor")
                }
            }
        }

        try {
            activeGatt = device.connectGatt(context, false, gattCallback)
        } catch (_: SecurityException) {
            _connectionState.value = BleConnectionState.ERROR
        }
    }

    @SuppressLint("MissingPermission")
    private fun readEnvironmentalCharacteristics(gatt: BluetoothGatt) {
        val service = gatt.getService(ENVIRONMENTAL_SENSING_SERVICE) ?: return
        val characteristicUuids = listOf(
            PRESSURE_CHARACTERISTIC,
            TEMPERATURE_CHARACTERISTIC,
            HUMIDITY_CHARACTERISTIC,
            WIND_SPEED_CHARACTERISTIC,
            TARGET_RANGE_CHARACTERISTIC
        )
        val characteristic = characteristicUuids.firstNotNullOfOrNull { service.getCharacteristic(it) } ?: return
        try {
            gatt.readCharacteristic(characteristic)
        } catch (_: SecurityException) { }
    }

    private fun parseCharacteristic(characteristic: BluetoothGattCharacteristic, deviceName: String) {
        val data = characteristic.value ?: return
        val current = _liveData.value ?: BlePeripheralData(deviceName = deviceName)

        when (characteristic.uuid) {
            PRESSURE_CHARACTERISTIC -> {
                // Pressure in 0.1 Pa -> hPa = val / 1000
                if (data.size >= 4) {
                    val raw = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
                    val hpa = (raw / 1000.0).toFloat()
                    _liveData.value = current.copy(stationPressureHpa = hpa)
                }
            }
            TEMPERATURE_CHARACTERISTIC -> {
                // Temp in 0.01 deg C
                if (data.size >= 2) {
                    val raw = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).short.toInt()
                    if (raw != Short.MIN_VALUE.toInt()) {
                        val celsius = raw / 100f
                        _liveData.value = current.copy(temperatureCelsius = celsius)
                    }
                }
            }
            HUMIDITY_CHARACTERISTIC -> {
                // Humidity in 0.01 %
                if (data.size >= 2) {
                    val raw = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xffff
                    if (raw != 0xffff) {
                        val humidity = raw / 100f
                        _liveData.value = current.copy(humidityPercent = humidity)
                    }
                }
            }
            WIND_SPEED_CHARACTERISTIC -> {
                // Wind speed in 0.01 m/s
                if (data.size >= 2) {
                    val raw = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xffff
                    val windMps = raw / 100f
                    _liveData.value = current.copy(windSpeedMps = windMps)
                }
            }
            TARGET_RANGE_CHARACTERISTIC -> {
                // Range in 0.1 m
                val raw = when {
                    data.size >= 4 -> ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xffffffffL
                    data.size >= 2 -> (ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xffff).toLong()
                    else -> return
                }
                val rangeMeters = (raw / 10.0).toFloat()
                _liveData.value = current.copy(targetRangeMeters = rangeMeters)
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun disconnect() {
        try {
            activeGatt?.disconnect()
            activeGatt?.close()
        } catch (_: SecurityException) { }
        activeGatt = null
        _connectionState.value = BleConnectionState.DISCONNECTED
    }
}
