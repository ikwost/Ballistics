package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShotDetectorLockoutBoundaryTest {
    @Test
    fun fiftySecondEchoLockoutSuppressesSecondImpulseAtFortyMilliseconds() =
        runTest(UnconfinedTestDispatcher()) {
            val detector = ShotDetector().apply {
                isArmed = true
                sensitivityThreshold = 0.80f
                operatingMode = TimerOperatingMode.LIVE_FIRE
                echoLockoutMs = 50_000
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val collector = launch { detector.shotEvents.collect { events += it } }
            try {
                val shot = FloatArray(256) { index -> if (index % 2 == 0) 1f else -1f }
                val silence = FloatArray(256)
                detector.processChunk(shot, shot.size, 1_000_000_000L, 48_000)
                assertEquals(1, events.size)

                detector.processChunk(silence, silence.size, 1_020_000_000L, 48_000)
                detector.processChunk(shot, shot.size, 1_040_000_000L, 48_000)
                assertEquals(1, events.size)
            } finally {
                collector.cancel()
            }
        }
}
