package com.eli.ballisticspec.domain.sensor

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceSensorRepositoryContractTest {
    @Test
    fun emitsSensorSnapshotsWithDefaultsAndMeasurements() = runTest {
        val defaultSnapshot = DeviceSensorSnapshot()
        val measured = DeviceSensorSnapshot(
            stationPressureHpa = 1005.5f,
            pitchInclineDegrees = 3.25f,
            rollCantDegrees = -1.5f,
            azimuthHeadingDegrees = 185.0f,
            isBarometerAvailable = true,
            isOrientationAvailable = true
        )
        val repository: DeviceSensorRepository = object : DeviceSensorRepository {
            override fun observeSensors(): Flow<DeviceSensorSnapshot> =
                flowOf(defaultSnapshot, measured)
        }

        val collected = repository.observeSensors().toList()
        assertEquals(listOf(defaultSnapshot, measured), collected)
    }
}
