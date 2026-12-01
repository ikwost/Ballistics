package com.eli.ballisticspec.domain.ble

object BleGattUuids {
    const val ENVIRONMENTAL_SENSING_SERVICE = "0000181a-0000-1000-8000-00805f9b34fb"
    const val PRESSURE_CHARACTERISTIC = "00002a6d-0000-1000-8000-00805f9b34fb"
    const val TEMPERATURE_CHARACTERISTIC = "00002a6e-0000-1000-8000-00805f9b34fb"
    const val HUMIDITY_CHARACTERISTIC = "00002a6f-0000-1000-8000-00805f9b34fb"
    const val WIND_SPEED_CHARACTERISTIC = "00002a70-0000-1000-8000-00805f9b34fb"
    const val TARGET_RANGE_CHARACTERISTIC = "00002a6c-0000-1000-8000-00805f9b34fb"
}

object BleGattPacketParser {
    private fun normalizeUuid(raw: String): String {
        val trimmed = raw.trim().lowercase()
        return if (trimmed.length == 4 && trimmed.all { it in '0'..'9' || it in 'a'..'f' }) {
            "0000$trimmed-0000-1000-8000-00805f9b34fb"
        } else {
            trimmed
        }
    }

    private fun readUint16Le(data: ByteArray): Int =
        (data[0].toInt() and 0xff) or ((data[1].toInt() and 0xff) shl 8)

    private fun readInt16Le(data: ByteArray): Int = readUint16Le(data).toShort().toInt()

    private fun readUint32Le(data: ByteArray): Long =
        (data[0].toLong() and 0xffL) or
            ((data[1].toLong() and 0xffL) shl 8) or
            ((data[2].toLong() and 0xffL) shl 16) or
            ((data[3].toLong() and 0xffL) shl 24)

    fun parse(
        previous: BlePeripheralData?,
        deviceName: String,
        characteristicUuid: String,
        data: ByteArray
    ): BlePeripheralData {
        val current = previous ?: BlePeripheralData(deviceName = deviceName)
        return when (normalizeUuid(characteristicUuid)) {
            BleGattUuids.PRESSURE_CHARACTERISTIC -> if (data.size >= 4) {
                current.copy(stationPressureHpa = (readUint32Le(data) / 1000.0).toFloat())
            } else {
                current
            }
            BleGattUuids.TEMPERATURE_CHARACTERISTIC -> if (data.size >= 2) {
                val raw = readInt16Le(data)
                if (raw != Short.MIN_VALUE.toInt()) {
                    current.copy(temperatureCelsius = raw / 100f)
                } else {
                    current
                }
            } else {
                current
            }
            BleGattUuids.HUMIDITY_CHARACTERISTIC -> if (data.size >= 2) {
                val raw = readUint16Le(data)
                if (raw != 0xffff) {
                    current.copy(humidityPercent = raw / 100f)
                } else {
                    current
                }
            } else {
                current
            }
            BleGattUuids.WIND_SPEED_CHARACTERISTIC -> if (data.size >= 2) {
                current.copy(windSpeedMps = readUint16Le(data) / 100f)
            } else {
                current
            }
            BleGattUuids.TARGET_RANGE_CHARACTERISTIC -> {
                val raw = when {
                    data.size >= 4 -> readUint32Le(data)
                    data.size >= 2 -> readUint16Le(data).toLong()
                    else -> return current
                }
                current.copy(targetRangeMeters = (raw / 10.0).toFloat())
            }
            else -> current
        }
    }
}
