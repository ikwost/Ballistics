package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ShotDetectorPortableContractTest {
    private fun createImpulseChunk(onsetIndex: Int = 96): FloatArray {
        val positiveSamples = 12
        val rarefactionSamples = 20
        return FloatArray(256) { i ->
            val k = i - onsetIndex
            when {
                k < 0 -> 0f
                k < positiveSamples -> cos((PI / 2.0) * (k.toDouble() / positiveSamples)).toFloat()
                k < positiveSamples + rarefactionSamples -> {
                    val rIdx = k - positiveSamples + 1
                    (-0.65 * sin(PI * (rIdx.toDouble() / (rarefactionSamples + 1)))).toFloat()
                }
                else -> 0f
            }
        }
    }

    @Test
    fun detectsLoudTransientImpulseAfterAmbientBaselineAndEnforcesLockout() = runTest(UnconfinedTestDispatcher()) {
        val detector = ShotDetector().apply {
            sensitivityThreshold = 0.80f
            echoLockoutMs = 100
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            operatingMode = TimerOperatingMode.LIVE_FIRE
        }
        val events = mutableListOf<ShotDetectionEvent>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            detector.shotEvents.collect { events.add(it) }
        }

        val quiet = FloatArray(256) { 0.001f }
        repeat(6) { idx ->
            detector.processChunk(
                samples = quiet,
                count = quiet.size,
                chunkNanoTime = (idx + 1) * 5_333_333L,
                sampleRate = 48_000
            )
        }

        val chunkStart = 1_000_000_000L
        detector.armDetection(minNanoTime = chunkStart)

        val shot = createImpulseChunk(onsetIndex = 96)
        detector.processChunk(
            samples = shot,
            count = shot.size,
            chunkNanoTime = chunkStart,
            sampleRate = 48_000
        )

        // Immediate echo inside 100 ms lockout must be suppressed.
        detector.processChunk(
            samples = shot,
            count = shot.size,
            chunkNanoTime = chunkStart + 30_000_000L,
            sampleRate = 48_000
        )

        assertEquals(1, events.size)
        assertEquals(chunkStart + 96L * 1_000_000_000L / 48_000L, events.single().timestampNanos)
        job.cancel()
    }
}
