package com.eli.testai.shottimer.audio

import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.TimerOperatingMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShotDetectorTest {

    private lateinit var detector: ShotDetector

    @Before
    fun setup() {
        detector = ShotDetector().apply {
            isArmed = true
            sensitivityThreshold = 0.80f
            echoLockoutMs = 100
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            operatingMode = TimerOperatingMode.LIVE_FIRE
        }
    }

    private fun createGunshotChunk(): FloatArray {
        return FloatArray(256) { i ->
            if (i % 2 == 0) 1.0f else -1.0f
        }
    }

    private fun createDryFireClickChunk(): FloatArray {
        return FloatArray(256) { i ->
            if (i in 10..30) {
                if (i % 2 == 0) 0.35f else -0.35f
            } else {
                0.001f
            }
        }
    }

    @Test
    fun testGunshotShockwaveTriggersDetection() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        val chunk = createGunshotChunk()
        val baseNanoTime = 1_000_000_000L
        detector.processChunk(chunk, chunk.size, baseNanoTime, 48000)

        assertEquals(1, events.size)
        assertTrue(events[0].peakRms >= 0.80f)
        assertEquals(baseNanoTime, events[0].timestampNanos)

        job.cancel()
    }

    @Test
    fun testReverberationEchoWithinLockoutIsDropped() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        val baseNanoTime = 1_000_000_000L
        val shotChunk = createGunshotChunk()

        // Shot 1 at t = 0ms
        detector.processChunk(shotChunk, shotChunk.size, baseNanoTime, 48000)
        assertEquals(1, events.size)

        // Echo at t = 50ms (within 100ms lockout)
        val echoNanoTime = baseNanoTime + 50_000_000L
        detector.processChunk(shotChunk, shotChunk.size, echoNanoTime, 48000)

        // Echo should be ignored due to lockout
        assertEquals(1, events.size)

        job.cancel()
    }

    @Test
    fun testRapidSplitsAfterLockoutTriggerSeparately() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        val baseNanoTime = 1_000_000_000L
        val shotChunk = createGunshotChunk()

        // Shot 1 at t = 0ms
        detector.processChunk(shotChunk, shotChunk.size, baseNanoTime, 48000)
        assertEquals(1, events.size)

        // Shot 2 at t = 120ms (after 100ms lockout)
        val shot2NanoTime = baseNanoTime + 120_000_000L
        detector.processChunk(shotChunk, shotChunk.size, shot2NanoTime, 48000)

        assertEquals(2, events.size)
        assertEquals(shot2NanoTime, events[1].timestampNanos)

        job.cancel()
    }

    @Test
    fun testAdjacentBaySlowRiseTransientIsRejected() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Simulate a slow-rise muffled audio transient (e.g. distant muzzle blast or speech swell)
        val slowRiseChunk = FloatArray(256) { i ->
            (i * 0.003f).coerceAtMost(0.95f)
        }

        val baseNanoTime = 1_000_000_000L
        detector.processChunk(slowRiseChunk, slowRiseChunk.size, baseNanoTime, 48000)

        // Max slope between consecutive samples is 0.003, well below gradient threshold
        assertEquals(0, events.size)

        job.cancel()
    }

    @Test
    fun testDryFireMetallicClickTriggersInDryMode() = runTest(UnconfinedTestDispatcher()) {
        detector.operatingMode = TimerOperatingMode.DRY_FIRE
        detector.sensitivityThreshold = 0.35f

        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        val clickChunk = createDryFireClickChunk()
        val baseNanoTime = 1_000_000_000L
        detector.processChunk(clickChunk, clickChunk.size, baseNanoTime, 48000)

        assertEquals(1, events.size)

        job.cancel()
    }

    @Test
    fun testAudioChunkBeforeMinShotNanoTimeIsIgnored() = runTest(UnconfinedTestDispatcher()) {
        val baseNanoTime = 1_000_000_000L
        val minAllowedNano = baseNanoTime + 350_000_000L // 350ms blanking window
        detector.minShotNanoTime = minAllowedNano

        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        val shotChunk = createGunshotChunk()

        // Audio chunk occurring at t = 200ms (during buzzer blanking)
        detector.processChunk(shotChunk, shotChunk.size, baseNanoTime + 200_000_000L, 48000)
        assertEquals(0, events.size)

        // Audio chunk occurring at t = 400ms (after blanking gate)
        val validShotNano = baseNanoTime + 400_000_000L
        detector.processChunk(shotChunk, shotChunk.size, validShotNano, 48000)
        assertEquals(1, events.size)
        assertEquals(validShotNano, events[0].timestampNanos)

        job.cancel()
    }

    @Test
    fun testPauseDetectionUntilBlanksParBuzzer() = runTest(UnconfinedTestDispatcher()) {
        val baseNanoTime = 1_000_000_000L
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        val shotChunk = createGunshotChunk()

        // Valid shot at t = 2.0s
        val shot1Nano = baseNanoTime + 2_000_000_000L
        detector.processChunk(shotChunk, shotChunk.size, shot1Nano, 48000)
        assertEquals(1, events.size)

        // Par buzzer at t = 5.0s pauses detection for 450ms (until t = 5.45s)
        val parBeepStartNano = baseNanoTime + 5_000_000_000L
        detector.pauseDetectionUntil(parBeepStartNano + 450_000_000L)

        // Speaker acoustic sound of par buzzer arriving at microphone at t = 5.35s
        val parBuzzerSoundNano = baseNanoTime + 5_350_000_000L
        detector.processChunk(shotChunk, shotChunk.size, parBuzzerSoundNano, 48000)

        // Must be ignored because it is within the par buzzer blanking window
        assertEquals(1, events.size)

        // Valid late shot fired at t = 5.6s (after par buzzer blanking)
        val lateShotNano = baseNanoTime + 5_600_000_000L
        detector.processChunk(shotChunk, shotChunk.size, lateShotNano, 48000)
        assertEquals(2, events.size)
        assertEquals(lateShotNano, events[1].timestampNanos)

        job.cancel()
    }

    @Test
    fun testSubSamplePeakOffsetCalculatesExactNanoseconds() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Create chunk where the shockwave peak is located at sample index 128
        val chunkWithPeakAtIndex128 = FloatArray(256) { i ->
            if (i >= 128 && (i - 128) % 2 == 0) 1.0f
            else if (i >= 128) -1.0f
            else 0.01f
        }

        val baseNanoTime = 2_000_000_000L
        val sampleRate = 48000
        detector.processChunk(chunkWithPeakAtIndex128, chunkWithPeakAtIndex128.size, baseNanoTime, sampleRate)

        assertEquals(1, events.size)
        val expectedOffsetNano = (128L * 1_000_000_000L / sampleRate)
        assertEquals(baseNanoTime + expectedOffsetNano, events[0].timestampNanos)

        job.cancel()
    }

    @Test
    fun testLiveRmsFlowEmitsEvenWhenDisarmed() = runTest(UnconfinedTestDispatcher()) {
        detector.isArmed = false
        val rmsList = mutableListOf<Float>()
        val job = launch {
            detector.liveRmsFlow.collect { rmsList.add(it) }
        }

        val chunk = createGunshotChunk()
        detector.processChunk(chunk, chunk.size, 1_000_000_000L, 48000)

        assertEquals(1, rmsList.size)
        assertTrue(rmsList[0] > 0.80f)

        job.cancel()
    }
}

