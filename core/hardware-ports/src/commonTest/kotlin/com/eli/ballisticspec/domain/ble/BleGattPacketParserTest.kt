package com.eli.ballisticspec.domain.ble

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BleGattPacketParserTest {
    @Test
    fun parsesPressureTemperatureHumidityWindAndRangeWithFullAndShortUuids() {
        val afterPressure = BleGattPacketParser.parse(
            previous = null,
            deviceName = "Kestrel",
            characteristicUuid = BleGattUuids.PRESSURE_CHARACTERISTIC,
            data = byteArrayOf(0x38, 0x7A, 0x0F, 0x00) // 1014328 * 0.1 Pa = 1014.328 hPa
        )
        assertEquals(1014.328f, afterPressure.stationPressureHpa!!, 0.001f)

        val afterNegativeTemp = BleGattPacketParser.parse(
            previous = afterPressure,
            deviceName = "Kestrel",
            characteristicUuid = "2A6E",
            data = byteArrayOf(0x94.toByte(), 0xFB.toByte()) // -1132 -> -11.32 C
        )
        assertEquals(-11.32f, afterNegativeTemp.temperatureCelsius!!, 0.001f)

        val afterSentinelTemp = BleGattPacketParser.parse(
            previous = afterNegativeTemp,
            deviceName = "Kestrel",
            characteristicUuid = "2a6e",
            data = byteArrayOf(0x00, 0x80.toByte()) // Short.MIN_VALUE sentinel ignored
        )
        assertEquals(-11.32f, afterSentinelTemp.temperatureCelsius!!, 0.001f)

        val afterHumidity = BleGattPacketParser.parse(
            previous = afterSentinelTemp,
            deviceName = "Kestrel",
            characteristicUuid = "2A6F",
            data = byteArrayOf(0x88.toByte(), 0x13) // 5000 -> 50.00%
        )
        assertEquals(50.0f, afterHumidity.humidityPercent!!, 0.001f)

        val afterSentinelHumidity = BleGattPacketParser.parse(
            previous = afterHumidity,
            deviceName = "Kestrel",
            characteristicUuid = BleGattUuids.HUMIDITY_CHARACTERISTIC,
            data = byteArrayOf(0xFF.toByte(), 0xFF.toByte()) // 0xFFFF sentinel ignored
        )
        assertEquals(50.0f, afterSentinelHumidity.humidityPercent!!, 0.001f)

        val afterWind = BleGattPacketParser.parse(
            previous = afterSentinelHumidity,
            deviceName = "Kestrel",
            characteristicUuid = "2a70",
            data = byteArrayOf(0xF4.toByte(), 0x01) // 500 -> 5.00 m/s
        )
        assertEquals(5.0f, afterWind.windSpeedMps!!, 0.001f)

        val afterRange16 = BleGattPacketParser.parse(
            previous = afterWind,
            deviceName = "LRF",
            characteristicUuid = "2A6C",
            data = byteArrayOf(0x88.toByte(), 0x13) // 5000 * 0.1m = 500.0 m
        )
        assertEquals(500.0f, afterRange16.targetRangeMeters!!, 0.001f)

        val afterRange32 = BleGattPacketParser.parse(
            previous = afterRange16,
            deviceName = "LRF",
            characteristicUuid = BleGattUuids.TARGET_RANGE_CHARACTERISTIC,
            data = byteArrayOf(0x40, 0x9C.toByte(), 0x00, 0x00) // 40000 * 0.1m = 4000.0 m
        )
        assertEquals(4000.0f, afterRange32.targetRangeMeters!!, 0.001f)
    }

    @Test
    fun ignoresTruncatedPayloadsAndUnknownUuids() {
        val result = BleGattPacketParser.parse(
            previous = null,
            deviceName = "Unknown",
            characteristicUuid = "9999",
            data = byteArrayOf(0x01)
        )
        assertEquals("Unknown", result.deviceName)
        assertNull(result.stationPressureHpa)
        assertNull(result.temperatureCelsius)
    }
}
