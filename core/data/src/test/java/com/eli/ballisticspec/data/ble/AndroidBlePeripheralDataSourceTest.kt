package com.eli.ballisticspec.data.ble

import android.bluetooth.BluetoothGattCharacteristic
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidBlePeripheralDataSourceTest {
    private val source = AndroidBlePeripheralDataSource(ApplicationProvider.getApplicationContext())

    private fun deliver(uuid: UUID, vararg bytes: Int) {
        val characteristic = BluetoothGattCharacteristic(uuid, 0, 0)
        characteristic.value = ByteArray(bytes.size) { bytes[it].toByte() }
        val parse = AndroidBlePeripheralDataSource::class.java.getDeclaredMethod(
            "parseCharacteristic", BluetoothGattCharacteristic::class.java, String::class.java
        )
        parse.isAccessible = true
        parse.invoke(source, characteristic, "test sensor")
    }

    @Test
    fun `pressure decodes unsigned little endian and never publishes a negative wrap`() {
        deliver(AndroidBlePeripheralDataSource.PRESSURE_CHARACTERISTIC, 0x02, 0x76, 0x0f, 0x00)
        assertEquals(1013.25f, source.liveData.value!!.stationPressureHpa!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.PRESSURE_CHARACTERISTIC, 0x00, 0x00, 0x00, 0x80)
        val pressure = source.liveData.value!!.stationPressureHpa
        assertNotNull(pressure)
        assertEquals((2147483648.0 / 1000.0).toFloat(), pressure!!, 0.25f)
    }

    @Test
    fun `humidity and temperature preserve last good values for unknown and short packets`() {
        deliver(AndroidBlePeripheralDataSource.TEMPERATURE_CHARACTERISTIC, 0x1e, 0xfb)
        assertEquals(-12.5f, source.liveData.value!!.temperatureCelsius!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.TEMPERATURE_CHARACTERISTIC, 0x00, 0x80)
        assertEquals(-12.5f, source.liveData.value!!.temperatureCelsius!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.HUMIDITY_CHARACTERISTIC, 0x88, 0x13)
        assertEquals(50f, source.liveData.value!!.humidityPercent!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.HUMIDITY_CHARACTERISTIC, 0xff, 0xff)
        assertEquals(50f, source.liveData.value!!.humidityPercent!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.HUMIDITY_CHARACTERISTIC, 0x10, 0x27)
        assertEquals(100f, source.liveData.value!!.humidityPercent!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.HUMIDITY_CHARACTERISTIC, 0x00)
        assertEquals(100f, source.liveData.value!!.humidityPercent!!, 0.001f)
    }

    @Test
    fun `wind speed uses unsigned uint16 and valid packet recovers after truncated one`() {
        deliver(AndroidBlePeripheralDataSource.WIND_SPEED_CHARACTERISTIC, 0x00, 0x80)
        assertEquals(327.68f, source.liveData.value!!.windSpeedMps!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.WIND_SPEED_CHARACTERISTIC, 0xd2)
        assertEquals(327.68f, source.liveData.value!!.windSpeedMps!!, 0.001f)
        deliver(AndroidBlePeripheralDataSource.WIND_SPEED_CHARACTERISTIC, 0xd2, 0x04)
        assertEquals(12.34f, source.liveData.value!!.windSpeedMps!!, 0.001f)
    }
}
