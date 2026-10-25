package com.eli.ballisticspec.data.sensor

import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.SensorEventBuilder
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class AndroidDeviceSensorDataSourceTest {
    @Test
    fun `accelerometer fallback matches Android pitch convention and ignores invalid vectors`() = runTest {
        val manager = mockk<SensorManager>(relaxed = true)
        val accelerometer = mockk<Sensor>()
        every { accelerometer.type } returns Sensor.TYPE_ACCELEROMETER
        every { manager.getDefaultSensor(Sensor.TYPE_PRESSURE) } returns null
        every { manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) } returns null
        every { manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) } returns accelerometer
        var listener: SensorEventListener? = null
        every {
            manager.registerListener(any<SensorEventListener>(), accelerometer, SensorManager.SENSOR_DELAY_UI)
        } answers {
            listener = firstArg()
            true
        }
        val context = object : ContextWrapper(ApplicationProvider.getApplicationContext()) {
            override fun getSystemService(name: String): Any? =
                if (name == Context.SENSOR_SERVICE) manager else super.getSystemService(name)
        }
        val snapshots = mutableListOf<DeviceSensorSnapshot>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            AndroidDeviceSensorDataSource(context).observeSensors().collect { snapshots += it }
        }
        runCurrent()
        assertNotNull(listener)

        fun emit(x: Float, y: Float, z: Float) {
            val event = SensorEventBuilder.newBuilder()
                .setSensor(accelerometer)
                .setValues(floatArrayOf(x, y, z))
                .build()
            listener!!.onSensorChanged(event)
            runCurrent()
        }

        val g = 9.81f
        val diagonal = g / sqrt(2f)
        emit(0f, -diagonal, diagonal)
        assertEquals(45f, snapshots.last().pitchInclineDegrees, 0.0001f)
        emit(0f, diagonal, diagonal)
        assertEquals(-45f, snapshots.last().pitchInclineDegrees, 0.0001f)
        emit(g / 2f, -g / 2f, diagonal)
        assertEquals(30f, snapshots.last().pitchInclineDegrees, 0.0001f)
        val lastGood = snapshots.last()
        emit(Float.NaN, 0f, g)
        assertEquals(lastGood.pitchInclineDegrees, snapshots.last().pitchInclineDegrees, 0f)
        assertEquals(lastGood.rollCantDegrees, snapshots.last().rollCantDegrees, 0f)
        emit(0f, 0f, 0f)
        assertEquals(lastGood.pitchInclineDegrees, snapshots.last().pitchInclineDegrees, 0f)
        emit(Float.POSITIVE_INFINITY, 0f, g)
        assertEquals(lastGood.pitchInclineDegrees, snapshots.last().pitchInclineDegrees, 0f)
        emit(0f, 0f, g)
        assertEquals(0f, snapshots.last().pitchInclineDegrees, 0.0001f)
        assertEquals(0f, snapshots.last().rollCantDegrees, 0.0001f)
    }
}
