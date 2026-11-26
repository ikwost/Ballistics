package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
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

    private fun nWaveSample(
        k: Int,
        baseline: Float = 0f,
        positiveSamples: Int = 12,
        rarefactionSamples: Int = 20,
        peakAmplitude: Float = 1.0f,
        rarefactionRatio: Float = 0.65f
    ): Float = when {
        k < 0 -> baseline
        k < positiveSamples ->
            (peakAmplitude * kotlin.math.cos((kotlin.math.PI / 2.0) * (k.toDouble() / positiveSamples))).toFloat()
        k < positiveSamples + rarefactionSamples -> {
            val rIdx = k - positiveSamples + 1
            (-rarefactionRatio * peakAmplitude *
                kotlin.math.sin(kotlin.math.PI * (rIdx.toDouble() / (rarefactionSamples + 1)))).toFloat()
        }
        else -> baseline
    }

    private fun createGunshotChunk(
        onsetIndex: Int = 0,
        baseline: Float = 0f,
        tailBaseline: Float = baseline,
        positiveSamples: Int = 12,
        rarefactionSamples: Int = 20,
        peakAmplitude: Float = 1.0f
    ): FloatArray = FloatArray(256) { i ->
        when {
            i < onsetIndex -> baseline
            i < onsetIndex + positiveSamples + rarefactionSamples ->
                nWaveSample(
                    k = i - onsetIndex,
                    baseline = baseline,
                    positiveSamples = positiveSamples,
                    rarefactionSamples = rarefactionSamples,
                    peakAmplitude = peakAmplitude
                )
            else -> tailBaseline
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
    fun shotAfterGateInsideChunkKeepsItsSampleTimestamp() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        detector.armDetection(chunkStart + 1_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val chunk = createGunshotChunk(onsetIndex = 96)
            detector.processChunk(chunk, chunk.size, chunkStart, 48_000)
            assertEquals(1, events.size)
            assertEquals(chunkStart + 96L * 1_000_000_000L / 48_000L, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun gateBoundaryAcceptsOnsetAtExactSampleAndRejectsEarlierBurst() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val gate = chunkStart + 1_000_000L // sample 48 at 48 kHz
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            detector.armDetection(gate)
            val earlyOnly = createGunshotChunk(onsetIndex = 0)
            detector.processChunk(earlyOnly, earlyOnly.size, chunkStart, 48_000)
            assertEquals(0, events.size)

            detector.armDetection(gate)
            val atBoundary = createGunshotChunk(onsetIndex = 48)
            detector.processChunk(atBoundary, atBoundary.size, chunkStart, 48_000)
            assertEquals(1, events.size)
            assertEquals(gate, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun dryClickAtNextChunkStartKeepsPreviousSampleTimestamp() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val sampleRate = 48_000
        detector.operatingMode = TimerOperatingMode.DRY_FIRE
        detector.armDetection(chunkStart)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val first = FloatArray(256).also { it[255] = .35f }
            val second = FloatArray(256) { index ->
                if (index in 0..20) { if (index % 2 == 0) -.35f else .35f } else 0f
            }
            val secondStart = chunkStart + 256L * 1_000_000_000L / sampleRate
            detector.processChunk(first, first.size, chunkStart, sampleRate)
            detector.processChunk(second, second.size, secondStart, sampleRate)
            assertEquals(1, events.size)
            assertEquals(chunkStart + 255L * 1_000_000_000L / sampleRate, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun dryClickAfterResetEpochDoesNotBorrowOldSampleTime() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val secondStart = chunkStart + 100_000_000L
        detector.operatingMode = TimerOperatingMode.DRY_FIRE
        detector.armDetection(chunkStart)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val first = FloatArray(256).also { it[255] = .35f }
            val second = FloatArray(256) { index ->
                if (index in 0..20) { if (index % 2 == 0) -.35f else .35f } else 0f
            }
            detector.processChunk(first, first.size, chunkStart, 48_000)
            detector.reset()
            detector.operatingMode = TimerOperatingMode.DRY_FIRE
            detector.armDetection(secondStart)
            detector.processChunk(second, second.size, secondStart, 48_000)
            assertEquals(1, events.size)
            assertEquals(secondStart, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun dryClickRetainsPriorSampleTimeAcrossEstimatedAnchorShift() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val sampleRate = 48_000
        detector.operatingMode = TimerOperatingMode.DRY_FIRE
        detector.armDetection(chunkStart)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val first = FloatArray(256).also { it[255] = .35f }
            val second = FloatArray(256) { index ->
                if (index in 0..20) { if (index % 2 == 0) -.35f else .35f } else 0f
            }
            val estimatedSecondStart = chunkStart + 256L * 1_000_000_000L / sampleRate + 100L
            detector.processChunk(first, first.size, chunkStart, sampleRate)
            detector.processChunk(second, second.size, estimatedSecondStart, sampleRate)
            assertEquals(1, events.size)
            assertEquals(chunkStart + 255L * 1_000_000_000L / sampleRate, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun pauseGateInsideChunkAllowsLaterShot() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        detector.armDetection(chunkStart)
        detector.pauseDetectionUntil(chunkStart + 1_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val chunk = createGunshotChunk(onsetIndex = 96)
            detector.processChunk(chunk, chunk.size, chunkStart, 48_000)
            assertEquals(1, events.size)
            assertEquals(chunkStart + 2_000_000L, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun burstStartingBeforeArmGateIsNotRestartedAtGate() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        detector.armDetection(chunkStart + 1_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val straddlingBurst = createGunshotChunk(onsetIndex = 24, positiveSamples = 16, rarefactionSamples = 24)
            detector.processChunk(straddlingBurst, straddlingBurst.size, chunkStart, 48_000)
            assertEquals(0, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun burstStartingBeforeBlankGateIsNotRestartedAtGate() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        detector.armDetection(chunkStart)
        detector.pauseDetectionUntil(chunkStart + 1_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val straddlingBurst = createGunshotChunk(onsetIndex = 24, positiveSamples = 16, rarefactionSamples = 24)
            detector.processChunk(straddlingBurst, straddlingBurst.size, chunkStart, 48_000)
            assertEquals(0, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun splittingStraddlingBurstAtArmGateDoesNotCreateOnset() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        detector.armDetection(chunkStart + 1_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val burst = createGunshotChunk(onsetIndex = 24, positiveSamples = 16, rarefactionSamples = 24)
            val beforeGate = burst.copyOfRange(0, 48)
            val afterGate = burst.copyOfRange(48, 256)
            detector.processChunk(beforeGate, beforeGate.size, chunkStart, 48_000)
            detector.processChunk(afterGate, afterGate.size, chunkStart + 1_000_000L, 48_000)
            assertEquals(0, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun splittingStraddlingBurstAtBlankGateDoesNotCreateOnset() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        detector.armDetection(chunkStart)
        detector.pauseDetectionUntil(chunkStart + 1_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val burst = createGunshotChunk(onsetIndex = 24, positiveSamples = 16, rarefactionSamples = 24)
            val beforeGate = burst.copyOfRange(0, 48)
            val afterGate = burst.copyOfRange(48, 256)
            detector.processChunk(beforeGate, beforeGate.size, chunkStart, 48_000)
            detector.processChunk(afterGate, afterGate.size, chunkStart + 1_000_000L, 48_000)
            assertEquals(0, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun liveCandidateSpanningChunksMatchesUnsplitSampleTimestamp() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val gate = chunkStart + 1_000_000L
        val waveform = createGunshotChunk(onsetIndex = 96)
        detector.armDetection(gate)
        val split = ShotDetector().apply {
            sensitivityThreshold = .8f
            echoLockoutMs = 100
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            operatingMode = TimerOperatingMode.LIVE_FIRE
            armDetection(gate)
        }
        val wholeEvents = mutableListOf<ShotDetectionEvent>()
        val splitEvents = mutableListOf<ShotDetectionEvent>()
        val wholeJob = launch { detector.shotEvents.collect { wholeEvents += it } }
        val splitJob = launch { split.shotEvents.collect { splitEvents += it } }
        try {
            detector.processChunk(waveform, waveform.size, chunkStart, 48_000)
            val first = waveform.copyOfRange(0, 100)
            val second = waveform.copyOfRange(100, 256)
            split.processChunk(first, first.size, chunkStart, 48_000)
            split.processChunk(second, second.size, chunkStart + 100L * 1_000_000_000L / 48_000L, 48_000)
            assertEquals(1, wholeEvents.size)
            assertEquals(1, splitEvents.size)
            assertEquals(chunkStart + 2_000_000L, wholeEvents.single().timestampNanos)
            assertEquals(wholeEvents.single().timestampNanos, splitEvents.single().timestampNanos)
        } finally {
            wholeJob.cancel()
            splitJob.cancel()
        }
    }

    @Test
    fun dryClickTimestampMatchesUnsplitAndSplitWaveform() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val waveform = FloatArray(512) { index ->
            when {
                index == 255 -> .35f
                index in 256..276 -> if (index % 2 == 0) -.35f else .35f
                else -> 0f
            }
        }
        detector.operatingMode = TimerOperatingMode.DRY_FIRE
        detector.armDetection(chunkStart)
        val split = ShotDetector().apply {
            sensitivityThreshold = .8f
            echoLockoutMs = 100
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            operatingMode = TimerOperatingMode.DRY_FIRE
            armDetection(chunkStart)
        }
        val wholeEvents = mutableListOf<ShotDetectionEvent>()
        val splitEvents = mutableListOf<ShotDetectionEvent>()
        val wholeJob = launch { detector.shotEvents.collect { wholeEvents += it } }
        val splitJob = launch { split.shotEvents.collect { splitEvents += it } }
        try {
            detector.processChunk(waveform, waveform.size, chunkStart, 48_000)
            val first = waveform.copyOfRange(0, 256)
            val second = waveform.copyOfRange(256, 512)
            split.processChunk(first, first.size, chunkStart, 48_000)
            split.processChunk(second, second.size, chunkStart + 256L * 1_000_000_000L / 48_000L, 48_000)
            assertEquals(1, wholeEvents.size)
            assertEquals(1, splitEvents.size)
            assertEquals(chunkStart + 255L * 1_000_000_000L / 48_000L, wholeEvents.single().timestampNanos)
            assertEquals(wholeEvents.single().timestampNanos, splitEvents.single().timestampNanos)
        } finally {
            wholeJob.cancel()
            splitJob.cancel()
        }
    }

    @Test
    fun blankingAbortsPendingCandidateBeforeFollowingChunk() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val nextStart = chunkStart + 256L * 1_000_000_000L / 48_000L
        detector.armDetection(chunkStart)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val first = createGunshotChunk(onsetIndex = 240)
            detector.processChunk(first, first.size, chunkStart, 48_000)
            assertEquals(0, events.size)
            detector.pauseDetectionUntil(nextStart + 1_000_000L)
            val next = FloatArray(256) { index -> if (index < 16) nWaveSample(index + 16) else 0f }
            detector.processChunk(next, next.size, nextStart, 48_000)
            assertEquals(0, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun pendingCandidateBeforeGateDoesNotConfirmAtNextChunkBoundary() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val nextStart = chunkStart + 256L * 1_000_000_000L / 48_000L
        detector.armDetection(chunkStart)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val first = createGunshotChunk(onsetIndex = 240)
            val continuing = FloatArray(256) { index -> if (index < 16) nWaveSample(index + 16) else 0f }
            detector.processChunk(first, first.size, chunkStart, 48_000)
            assertEquals(0, events.size)
            detector.pauseDetectionUntil(nextStart)
            detector.processChunk(continuing, continuing.size, nextStart, 48_000)
            assertEquals(0, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun invalidChunkClearsDryHistoryBeforeNextValidAnchor() = runTest(UnconfinedTestDispatcher()) {
        val chunkStart = 1_000_000_000L
        val sampleRate = 48_000
        val invalidStart = chunkStart + 256L * 1_000_000_000L / sampleRate
        val validStart = chunkStart + 512L * 1_000_000_000L / sampleRate
        detector.operatingMode = TimerOperatingMode.DRY_FIRE
        detector.armDetection(chunkStart)
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val first = FloatArray(256).also { it[255] = .35f }
            val invalid = FloatArray(256).also { it[0] = Float.NaN }
            val valid = FloatArray(256) { index ->
                if (index in 0..20) { if (index % 2 == 0) -.35f else .35f } else 0f
            }
            detector.processChunk(first, first.size, chunkStart, sampleRate)
            detector.processChunk(invalid, invalid.size, invalidStart, sampleRate)
            detector.processChunk(valid, valid.size, validStart, sampleRate)
            assertEquals(1, events.size)
            assertEquals(validStart, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun nonfiniteNanChunkDoesNotPoisonFollowingShotOrLiveRms() = runTest(UnconfinedTestDispatcher()) {
        detector.armDetection(1_000_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val rmsValues = mutableListOf<Float>()
        val eventJob = launch { detector.shotEvents.collect { events += it } }
        val rmsJob = launch { detector.liveRmsFlow.collect { rmsValues += it } }
        try {
            val invalid = FloatArray(256) { if (it == 16) Float.NaN else 0f }
            detector.processChunk(invalid, invalid.size, 1_000_000_000L, 48000)
            detector.processChunk(createGunshotChunk(), 256, 1_100_000_000L, 48000)
            assertEquals(1, events.size)
            assertEquals(1_100_000_000L, events.single().timestampNanos)
            assertTrue(rmsValues.isNotEmpty())
            assertTrue(rmsValues.all { it.isFinite() })
        } finally {
            eventJob.cancel()
            rmsJob.cancel()
        }
    }

    @Test
    fun positiveAndNegativeInfinityDoNotCreateFalseShots() = runTest(UnconfinedTestDispatcher()) {
        detector.armDetection(1_000_000_000L)
        val events = mutableListOf<ShotDetectionEvent>()
        val rmsValues = mutableListOf<Float>()
        val eventJob = launch { detector.shotEvents.collect { events += it } }
        val rmsJob = launch { detector.liveRmsFlow.collect { rmsValues += it } }
        try {
            val invalid = FloatArray(256) { if (it % 2 == 0) Float.POSITIVE_INFINITY else Float.NEGATIVE_INFINITY }
            detector.processChunk(invalid, invalid.size, 1_000_000_000L, 48000)
            assertEquals(0, events.size)
            detector.processChunk(createGunshotChunk(), 256, 1_100_000_000L, 48000)
            assertEquals(1, events.size)
            assertEquals(1_100_000_000L, events.single().timestampNanos)
            assertTrue(rmsValues.all { it.isFinite() })
        } finally {
            eventJob.cancel()
            rmsJob.cancel()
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
        val quietChunk = FloatArray(256)

        // Shot 1 at t = 0ms
        detector.processChunk(shotChunk, shotChunk.size, baseNanoTime, 48000)
        assertEquals(1, events.size)

        // Continuous quiet PCM after 100ms lockout settles DECAYING -> ARMED before Shot 2
        for (stepMs in listOf(100L, 106L, 112L)) {
            detector.processChunk(quietChunk, quietChunk.size, baseNanoTime + stepMs * 1_000_000L, 48000)
        }

        // Shot 2 at t = 120ms (after 100ms lockout + envelope decay)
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
        val epoch = PcmCaptureEpoch()

        // Audio chunk occurring at t = 200ms (during buzzer blanking)
        detector.processChunk(shotChunk, shotChunk.size, baseNanoTime + 200_000_000L, 48000, epoch, 9600L)
        assertEquals(0, events.size)

        // Audio chunk occurring at t = 400ms (after blanking gate)
        val validShotNano = baseNanoTime + 400_000_000L
        detector.processChunk(shotChunk, shotChunk.size, validShotNano, 48000, epoch, 19200L)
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
        val epoch = PcmCaptureEpoch()

        // Valid shot at t = 2.0s
        val shot1Nano = baseNanoTime + 2_000_000_000L
        detector.processChunk(shotChunk, shotChunk.size, shot1Nano, 48000, epoch, 0L)
        assertEquals(1, events.size)

        // Par buzzer at t = 5.0s pauses detection for 450ms (until t = 5.45s)
        val parBeepStartNano = baseNanoTime + 5_000_000_000L
        detector.pauseDetectionUntil(parBeepStartNano + 450_000_000L)

        // Speaker acoustic sound of par buzzer arriving at microphone at t = 5.35s
        val parBuzzerSoundNano = baseNanoTime + 5_350_000_000L
        detector.processChunk(shotChunk, shotChunk.size, parBuzzerSoundNano, 48000, epoch, 160800L)

        // Must be ignored because it is within the par buzzer blanking window
        assertEquals(1, events.size)

        // Valid late shot fired at t = 5.6s (after par buzzer blanking)
        val lateShotNano = baseNanoTime + 5_600_000_000L
        detector.processChunk(shotChunk, shotChunk.size, lateShotNano, 48000, epoch, 172800L)
        assertEquals(2, events.size)
        assertEquals(lateShotNano, events[1].timestampNanos)

        job.cancel()
    }

    @Test
    fun testParToneBuzzerSineWaveIsDiscriminatedWithoutBlanking() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        val baseNanoTime = 1_000_000_000L
        val sampleRate = 48000
        val parToneFreq = 2200.0

        // Continuous 2.2 kHz sine wave representing high-volume par buzzer (amplitude 0.85)
        val parToneChunk = FloatArray(256) { i ->
            (0.85 * kotlin.math.sin(2.0 * Math.PI * parToneFreq * i / sampleRate)).toFloat()
        }

        // Par buzzer sounds without any blankUntilNanoTime set
        detector.processChunk(parToneChunk, parToneChunk.size, baseNanoTime, sampleRate)

        // Par tone must NOT trigger false shot detection due to slow rise gradient (< 0.25 vs required > 0.60)
        assertEquals(0, events.size)

        // Now a real gunshot fires during the 0.30s USPSA grace window
        // Realistic gunshot waveform with pre-shockwave silence jumping to peak shockwave
        val gunshotChunk = createGunshotChunk(
            onsetIndex = 10,
            baseline = 0.01f,
            tailBaseline = 0.05f,
            positiveSamples = 9,
            rarefactionSamples = 12
        )
        val shotNanoTime = baseNanoTime + 100_000_000L
        detector.processChunk(gunshotChunk, gunshotChunk.size, shotNanoTime, sampleRate)

        // Legitimate shot during par window must be captured!
        assertEquals(1, events.size)
        assertEquals(shotNanoTime + (10L * 1_000_000_000L / sampleRate), events[0].timestampNanos)

        job.cancel()
    }

    @Test
    fun testSubSamplePeakOffsetCalculatesExactNanoseconds() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Create chunk where the shockwave peak is located at sample index 128
        val chunkWithPeakAtIndex128 = createGunshotChunk(onsetIndex = 128, baseline = 0.01f)

        val baseNanoTime = 2_000_000_000L
        val sampleRate = 48000
        detector.processChunk(chunkWithPeakAtIndex128, chunkWithPeakAtIndex128.size, baseNanoTime, sampleRate)

        assertEquals(1, events.size)
        val expectedOffsetNano = (128L * 1_000_000_000L / sampleRate)
        assertEquals(baseNanoTime + expectedOffsetNano, events[0].timestampNanos)

        job.cancel()
    }

    @Test
    fun testSlideRackingMechanicalScrapeIsRejected() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Simulate multi-stage slide racking: 1000-5000us slow rise time with mid-frequency scraping
        val slideRackChunk = FloatArray(256) { i ->
            val envelope = (i / 256.0f) * 0.70f
            (kotlin.math.sin(i * 0.2) * envelope).toFloat()
        }

        val baseNanoTime = 1_000_000_000L
        detector.processChunk(slideRackChunk, slideRackChunk.size, baseNanoTime, 48000)

        // Slide racking must be completely rejected in live-fire mode
        assertEquals(0, events.size)

        job.cancel()
    }

    @Test
    fun testWeaponCockingClickIsRejectedInLiveFireMode() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Simulate hammer cocking / slide stop click (0.35 magnitude, no high-SPL clipping)
        val cockingClickChunk = createDryFireClickChunk()
        val baseNanoTime = 1_000_000_000L
        detector.processChunk(cockingClickChunk, cockingClickChunk.size, baseNanoTime, 48000)

        // In LIVE_FIRE mode, subtle cocking clicks must be ignored
        assertEquals(0, events.size)

        job.cancel()
    }

    @Test
    fun testHumanVoiceRangeCommandsAreRejected() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Simulate shouting / range commands ("Shooter ready", "Standby") with 300Hz-1kHz voice harmonics
        val voiceChunk = FloatArray(256) { i ->
            (kotlin.math.sin(i * 0.05) * 0.85f).toFloat()
        }

        val baseNanoTime = 1_000_000_000L
        detector.processChunk(voiceChunk, voiceChunk.size, baseNanoTime, 48000)

        // Voice must be rejected due to slow rise time gradient and low sharpness
        assertEquals(0, events.size)

        job.cancel()
    }

    @Test
    fun testCFARAutoCalibrationAdaptsToNoisyEnvironment() = runTest(UnconfinedTestDispatcher()) {
        // Disarmed background noise stream elevates CFAR baseline
        detector.isArmed = false
        val noisyBackgroundChunk = FloatArray(256) { (it % 2) * 0.20f }
        detector.processChunk(noisyBackgroundChunk, noisyBackgroundChunk.size, 500_000_000L, 48000)

        // Arm detection
        detector.isArmed = true
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Genuine gunshot shockwave still triggers reliably
        val gunshotChunk = createGunshotChunk()
        val baseNanoTime = 1_000_000_000L
        detector.processChunk(gunshotChunk, gunshotChunk.size, baseNanoTime, 48000)

        assertEquals(1, events.size)
        assertEquals(baseNanoTime, events[0].timestampNanos)

        job.cancel()
    }

    @Test
    fun testFingerSnapIsRejectedInLiveFireMode() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Simulate a real finger snap in a quiet room:
        // Sharp 1-sample spike peaking at 0.85, then immediately decaying within 2 samples.
        // Carries very low integrated burst energy and zero sustained clipping.
        val fingerSnapChunk = FloatArray(256) { i ->
            when (i) {
                10 -> 0.85f
                11 -> -0.30f
                12 -> 0.10f
                13 -> -0.04f
                else -> 0.005f
            }
        }

        val baseNanoTime = 1_000_000_000L
        detector.processChunk(fingerSnapChunk, fingerSnapChunk.size, baseNanoTime, 48000)

        // Finger snap MUST be 100% rejected in Live Fire mode
        assertEquals(0, events.size)

        job.cancel()
    }

    @Test
    fun testTableTapAndModerateClapRejectedInLiveFireMode() = runTest(UnconfinedTestDispatcher()) {
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch {
            detector.shotEvents.collect { events.add(it) }
        }

        // Simulate moderate ambient impulse (table tap, phone movement, moderate room noise at 0.55 magnitude)
        val moderateNoiseChunk = FloatArray(256) { i ->
            if (i in 20..40) {
                if (i % 2 == 0) 0.55f else -0.55f
            } else {
                0.01f
            }
        }

        val baseNanoTime = 1_000_000_000L
        detector.processChunk(moderateNoiseChunk, moderateNoiseChunk.size, baseNanoTime, 48000)

        // Must be rejected in Live Fire mode (which requires >= sensitivityThreshold 0.80)
        assertEquals(0, events.size)

        job.cancel()
    }

    @Test
    fun testLiveRmsFlowEmitsEvenWhenDisarmed() = runTest(UnconfinedTestDispatcher()) {
        detector.isArmed = false
        val rmsList = mutableListOf<Float>()
        val job = launch {
            detector.liveRmsFlow.collect { rmsList.add(it) }
        }

        val chunk = FloatArray(256) { i ->
            (2.5 * kotlin.math.sin(2.0 * Math.PI * 1000.0 * i / 48_000.0)).toFloat().coerceIn(-1.0f, 1.0f)
        }
        detector.processChunk(chunk, chunk.size, 1_000_000_000L, 48000)

        assertEquals(1, rmsList.size)
        assertTrue(rmsList[0] > 0.80f)

        job.cancel()
    }
}
