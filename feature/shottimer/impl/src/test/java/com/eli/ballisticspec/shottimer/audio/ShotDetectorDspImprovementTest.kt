package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class ShotDetectorDspImprovementTest {

    private fun nWaveChunk(
        sampleRate: Int,
        peakAmplitude: Float,
        riseSamples: Int = 5,
        plateauSamples: Int = 0,
        onsetIndex: Int = 20,
        chunkSize: Int = 512
    ): FloatArray {
        val out = FloatArray(chunkSize)
        val rarefactionSamples = ((sampleRate * 15L) / 100_000L).toInt().coerceAtLeast(3)
        for (k in 0 until riseSamples) {
            val idx = onsetIndex + k
            if (idx < chunkSize) {
                out[idx] = peakAmplitude * ((k + 1).toFloat() / riseSamples.toFloat())
            }
        }
        var cursor = onsetIndex + riseSamples
        for (k in 0 until plateauSamples) {
            if (cursor < chunkSize) out[cursor] = peakAmplitude
            cursor++
        }
        for (k in 0 until rarefactionSamples) {
            if (cursor < chunkSize) {
                val frac = (k + 1).toFloat() / rarefactionSamples.toFloat()
                out[cursor] = peakAmplitude * (1.0f - 1.75f * frac)
            }
            cursor++
        }
        for (k in 0 until rarefactionSamples) {
            if (cursor < chunkSize) {
                val frac = 1.0f - ((k + 1).toFloat() / rarefactionSamples.toFloat())
                out[cursor] = -0.75f * peakAmplitude * frac
            }
            cursor++
        }
        return out
    }

    private fun dryFireClickChunk(peakAmplitude: Float, onsetIndex: Int = 20, chunkSize: Int = 256): FloatArray =
        FloatArray(chunkSize) { i ->
            if (i in onsetIndex until (onsetIndex + 16)) {
                if ((i - onsetIndex) % 2 == 0) peakAmplitude else -peakAmplitude
            } else {
                0.001f
            }
        }

    private fun feedContinuousSilence(
        detector: ShotDetector,
        startNanoTime: Long,
        durationMs: Long,
        sampleRate: Int,
        chunkSize: Int = 256
    ): Long {
        val totalSamples = (sampleRate.toLong() * durationMs) / 1000L
        var offset = 0L
        val silence = FloatArray(chunkSize)
        while (offset < totalSamples) {
            val count = minOf(chunkSize.toLong(), totalSamples - offset).toInt()
            val chunkTime = startNanoTime + (offset * 1_000_000_000L / sampleRate)
            detector.processChunk(silence, count, chunkTime, sampleRate)
            offset += count
        }
        return startNanoTime + (offset * 1_000_000_000L / sampleRate)
    }

    @Test
    fun c1DryFireIdenticalAndQuieterMultiShotStringTriggersWithoutThresholdRatchet() = runTest(UnconfinedTestDispatcher()) {
        val detector = ShotDetector().apply {
            operatingMode = TimerOperatingMode.DRY_FIRE
            sensitivityThreshold = 0.50f
            echoLockoutMs = 100
            armDetection(1_000_000_000L)
        }
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events.add(it) } }

        try {
            var t = 1_000_000_000L
            // Settle baseline ambient noise first
            t = feedContinuousSilence(detector, t, 50L, 48_000)
            val initialAmpFloor = detector.ambientAmplitudeFloor
            val initialTkeoFloor = detector.ambientTkeoFloor
            assertTrue("TKEO floor ($initialTkeoFloor) should stay in V^2 scale (< amp floor $initialAmpFloor)", initialTkeoFloor < initialAmpFloor)

            // Shot 1: louder 0.45f metallic dry-fire click
            val shot1 = dryFireClickChunk(0.45f)
            detector.processChunk(shot1, shot1.size, t, 48_000)
            assertEquals(1, events.size)
            assertTrue(
                "emitConfirmedShot must not overwrite ambientAmplitudeFloor with peakMagnitude",
                detector.ambientAmplitudeFloor < 0.05f
            )
            assertTrue(
                "emitConfirmedShot must not overwrite ambientTkeoFloor with peakMagnitude",
                detector.ambientTkeoFloor < 0.01f
            )

            // Feed 150ms of continuous silence so half-lockout (50ms) + decay + dynamicThreshold settle
            t += (shot1.size * 1_000_000_000L / 48_000)
            t = feedContinuousSilence(detector, t, 150L, 48_000)

            // Shot 2: identical 0.45f click triggers cleanly
            detector.processChunk(shot1, shot1.size, t, 48_000)
            assertEquals(2, events.size)

            t += (shot1.size * 1_000_000_000L / 48_000)
            t = feedContinuousSilence(detector, t, 150L, 48_000)

            // Shot 3: quieter 0.22f click still triggers cleanly (no lockout ratchet!)
            val shot3 = dryFireClickChunk(0.22f)
            detector.processChunk(shot3, shot3.size, t, 48_000)
            assertEquals(3, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun c3SampleRateInvariantDetectionAcross16k44k48k96kForFourToSixSampleNWaves() = runTest(UnconfinedTestDispatcher()) {
        for (rate in listOf(16_000, 44_100, 48_000, 96_000)) {
            val detector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val job = launch { detector.shotEvents.collect { events.add(it) } }
            try {
                // 5-sample N-wave rise at 48k/96k/44.1k, 4-sample at 16k
                val riseSamples = if (rate == 16_000) 4 else 5
                val plateau = ((rate * 15L) / 100_000L).toInt().coerceAtLeast(2)
                val chunk = nWaveChunk(
                    sampleRate = rate,
                    peakAmplitude = 0.96f,
                    riseSamples = riseSamples,
                    plateauSamples = plateau,
                    onsetIndex = 32,
                    chunkSize = maxOf(512, rate / 50)
                )
                detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                assertEquals("Expected gunshot N-wave detection at sampleRate=$rate", 1, events.size)
            } finally {
                job.cancel()
            }
        }
    }

    @Test
    fun c3ClippedPlateauNWavesConfirmAcrossRatesWhileContinuousSineRejected() = runTest(UnconfinedTestDispatcher()) {
        for (rate in listOf(16_000, 44_100, 48_000, 96_000)) {
            val detector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val job = launch { detector.shotEvents.collect { events.add(it) } }
            try {
                // 5-sample rise followed by a 0.65ms flat hard-clipped plateau at 1.0f
                val plateauSamples = ((rate * 65L) / 100_000L).toInt().coerceAtLeast(10)
                val chunk = FloatArray(maxOf(512, rate / 50))
                val onset = 32
                for (k in 0 until 5) {
                    chunk[onset + k] = (k + 1) / 5.0f
                }
                for (k in 0 until plateauSamples) {
                    chunk[onset + 5 + k] = 1.0f
                }
                detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                assertEquals("Clipped plateau N-wave must confirm at rate=$rate", 1, events.size)

                // Reset and verify continuous 2.2 kHz sine wave at 0.85 amplitude is still rejected
                detector.reset()
                detector.armDetection(2_000_000_000L)
                val sine = FloatArray(512) { i ->
                    (0.85 * sin(2.0 * PI * 2200.0 * i / rate)).toFloat()
                }
                detector.processChunk(sine, sine.size, 2_000_000_000L, rate)
                assertEquals("Continuous 2.2 kHz sine must remain rejected at rate=$rate", 1, events.size)
            } finally {
                job.cancel()
            }
        }
    }

    @Test
    fun c3FullSensitivityRangeAndSampleZeroClippingAlignmentWorkWithoutHardClamps() = runTest(UnconfinedTestDispatcher()) {
        // Low sensitivity threshold (0.25f) must detect a 0.35f peak impulse starting at sample 0
        val lowThreshDetector = ShotDetector().apply {
            operatingMode = TimerOperatingMode.LIVE_FIRE
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            sensitivityThreshold = 0.25f
            armDetection(1_000_000_000L)
        }
        val lowEvents = mutableListOf<ShotDetectionEvent>()
        val lowJob = launch { lowThreshDetector.shotEvents.collect { lowEvents.add(it) } }
        try {
            val moderateBurst = FloatArray(256) { i ->
                if (i < 16) {
                    if (i % 2 == 0) 0.35f else -0.35f
                } else 0f
            }
            lowThreshDetector.processChunk(moderateBurst, moderateBurst.size, 1_000_000_000L, 48_000)
            assertEquals("sensitivityThreshold=0.25f must detect 0.35f burst starting at sample 0", 1, lowEvents.size)
        } finally {
            lowJob.cancel()
        }

        // Higher sensitivity threshold (0.55f) must reject 0.35f but detect 0.65f
        val midThreshDetector = ShotDetector().apply {
            operatingMode = TimerOperatingMode.LIVE_FIRE
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            sensitivityThreshold = 0.55f
            armDetection(1_000_000_000L)
        }
        val midEvents = mutableListOf<ShotDetectionEvent>()
        val midJob = launch { midThreshDetector.shotEvents.collect { midEvents.add(it) } }
        try {
            val quietBurst = nWaveChunk(48_000, peakAmplitude = 0.35f, riseSamples = 4, plateauSamples = 6)
            midThreshDetector.processChunk(quietBurst, quietBurst.size, 1_000_000_000L, 48_000)
            assertEquals(0, midEvents.size)

            val mediumBurst = nWaveChunk(48_000, peakAmplitude = 0.65f, riseSamples = 4, plateauSamples = 6)
            midThreshDetector.processChunk(mediumBurst, mediumBurst.size, 1_200_000_000L, 48_000)
            assertEquals("sensitivityThreshold=0.55f must detect 0.65f burst", 1, midEvents.size)
        } finally {
            midJob.cancel()
        }
    }

    @Test
    fun c3Suppressed22LrDetectsLowPeakShotsWhileOutdoorFastRejectsThemAtDefaultSensitivity() = runTest(UnconfinedTestDispatcher()) {
        for (peak in listOf(0.42f, 0.58f)) {
            val suppressedDetector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val outdoorDetector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val suppressedEvents = mutableListOf<ShotDetectionEvent>()
            val outdoorEvents = mutableListOf<ShotDetectionEvent>()
            val j1 = launch { suppressedDetector.shotEvents.collect { suppressedEvents.add(it) } }
            val j2 = launch { outdoorDetector.shotEvents.collect { outdoorEvents.add(it) } }
            try {
                val suppressedShot = nWaveChunk(
                    sampleRate = 48_000,
                    peakAmplitude = peak,
                    riseSamples = 4,
                    plateauSamples = 8,
                    onsetIndex = 24
                )
                suppressedDetector.processChunk(suppressedShot, suppressedShot.size, 1_000_000_000L, 48_000)
                outdoorDetector.processChunk(suppressedShot, suppressedShot.size, 1_000_000_000L, 48_000)

                assertEquals("SUPPRESSED_22LR must capture $peak peak", 1, suppressedEvents.size)
                assertEquals("OUTDOOR_FAST at 0.80 must reject $peak peak", 0, outdoorEvents.size)
            } finally {
                j1.cancel()
                j2.cancel()
            }
        }
    }

    @Test
    fun h5TopOfChunkLockoutTransitionsToDecayingNotArmedAndIgnoresZeroCrossings() = runTest(UnconfinedTestDispatcher()) {
        val detector = ShotDetector().apply {
            operatingMode = TimerOperatingMode.LIVE_FIRE
            rangeEnvironment = RangeEnvironment.INDOOR_REVERB
            sensitivityThreshold = 0.80f
            echoLockoutMs = 100
            armDetection(1_000_000_000L)
        }
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events.add(it) } }
        try {
            val shot = nWaveChunk(48_000, peakAmplitude = 1.0f, riseSamples = 4, plateauSamples = 8)
            detector.processChunk(shot, shot.size, 1_000_000_000L, 48_000)
            assertEquals(1, events.size)
            assertEquals(DetectorState.LOCKOUT, detector.currentState)

            // Jump past 100ms lockout with an echoing chunk containing a zero-crossing (sample = 0f)
            // Must transition LOCKOUT -> DECAYING (never straight to ARMED) and must NOT exit DECAYING on 0f!
            val echoWithZeroCrossing = FloatArray(256) { i ->
                if (i == 10) 0.0f else if (i % 2 == 0) 0.45f else -0.45f
            }
            detector.processChunk(echoWithZeroCrossing, echoWithZeroCrossing.size, 1_105_000_000L, 48_000)
            assertEquals(DetectorState.DECAYING, detector.currentState)

            // Before 150ms INDOOR_REVERB max decay timeout (at +40ms into DECAYING), loud echo still cannot re-arm or trigger
            detector.processChunk(echoWithZeroCrossing, echoWithZeroCrossing.size, 1_140_000_000L, 48_000)
            assertEquals(DetectorState.DECAYING, detector.currentState)
            assertEquals(1, events.size)

            // After bounded 150ms INDOOR_REVERB max decay timeout, detector settles to ARMED and captures Shot 2
            detector.processChunk(shot, shot.size, 1_260_000_000L, 48_000)
            assertEquals(2, events.size)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun h6FreezeAmbientFloorAndBlankingProtectCalibrationAndRecommendedBlankingVariesByEnvironment() = runTest(UnconfinedTestDispatcher()) {
        val detector = ShotDetector()
        assertEquals(280L, detector.recommendedStartBlankingMs(RangeEnvironment.OUTDOOR_FAST))
        assertEquals(360L, detector.recommendedStartBlankingMs(RangeEnvironment.INDOOR_REVERB))
        assertEquals(260L, detector.recommendedStartBlankingMs(RangeEnvironment.SUPPRESSED_22LR))

        detector.operatingMode = TimerOperatingMode.DRY_FIRE
        detector.sensitivityThreshold = 0.50f
        detector.freezeAmbientFloor(true)

        val initialAmp = detector.ambientAmplitudeFloor
        val initialTkeo = detector.ambientTkeoFloor

        // Disarmed loud beep audio while frozen must NOT raise ambient floors
        val beepBurst = FloatArray(512) { i -> (0.20 * sin(2.0 * PI * 3200.0 * i / 48_000)).toFloat() }
        detector.processChunk(beepBurst, beepBurst.size, 1_000_000_000L, 48_000)
        assertEquals(initialAmp, detector.ambientAmplitudeFloor, 0f)
        assertEquals(initialTkeo, detector.ambientTkeoFloor, 0f)

        // Armed + blanked samples before minShotNanoTime must NOT contaminate ambient floors either
        detector.armDetection(2_000_000_000L)
        detector.processChunk(beepBurst, beepBurst.size, 1_500_000_000L, 48_000)
        assertEquals(initialAmp, detector.ambientAmplitudeFloor, 0f)
        assertEquals(initialTkeo, detector.ambientTkeoFloor, 0f)
    }

    @Test
    fun m6DryFireUsesHalfLockoutWindowAndCfarExcludesNonArmedAndBlankedSamples() = runTest(UnconfinedTestDispatcher()) {
        // 1. Dry-Fire half-lockout window (echoLockoutMs = 200 -> 100ms in DRY_FIRE)
        val dryDetector = ShotDetector().apply {
            operatingMode = TimerOperatingMode.DRY_FIRE
            sensitivityThreshold = 0.50f
            echoLockoutMs = 200
            armDetection(1_000_000_000L)
        }
        val dryEvents = mutableListOf<ShotDetectionEvent>()
        val jDry = launch { dryDetector.shotEvents.collect { dryEvents.add(it) } }
        try {
            val click = dryFireClickChunk(0.35f)
            dryDetector.processChunk(click, click.size, 1_000_000_000L, 48_000)
            assertEquals(1, dryEvents.size)

            // At +90ms (inside 100ms half-lockout): still LOCKOUT
            val quiet = FloatArray(256)
            dryDetector.processChunk(quiet, quiet.size, 1_090_000_000L, 48_000)
            assertEquals(DetectorState.LOCKOUT, dryDetector.currentState)

            // At +105ms (past 100ms half-lockout, well before 200ms full lockout): transitions LOCKOUT -> DECAYING
            dryDetector.processChunk(quiet, quiet.size, 1_105_000_000L, 48_000)
            assertTrue(
                "Expected DECAYING or ARMED after half-lockout, was ${dryDetector.currentState}",
                dryDetector.currentState == DetectorState.DECAYING || dryDetector.currentState == DetectorState.ARMED
            )
        } finally {
            jDry.cancel()
        }

        // 2. CFAR excludes blanked/non-ARMED samples: loud blanked burst must not suppress a valid shot right after blanking
        val liveDetector = ShotDetector().apply {
            operatingMode = TimerOperatingMode.LIVE_FIRE
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
            sensitivityThreshold = 0.80f
            armDetection(2_000_000_000L)
        }
        val liveEvents = mutableListOf<ShotDetectionEvent>()
        val jLive = launch { liveDetector.shotEvents.collect { liveEvents.add(it) } }
        try {
            val loudBlanked = FloatArray(512) { i -> if (i % 2 == 0) 0.90f else -0.90f }
            liveDetector.processChunk(loudBlanked, loudBlanked.size, 1_900_000_000L, 48_000)
            assertEquals(0, liveEvents.size)

            val realShot = nWaveChunk(48_000, peakAmplitude = 0.95f, riseSamples = 4, plateauSamples = 8)
            liveDetector.processChunk(realShot, realShot.size, 2_000_000_000L, 48_000)
            assertEquals("Blanked audio must not inflate CFAR and suppress post-gate shot", 1, liveEvents.size)
        } finally {
            jLive.cancel()
        }
    }

    @Test
    fun h7ConcurrentControlAndProcessingRemainsThreadSafeAndFinite() = runTest {
        val detector = ShotDetector()
        val collected = mutableListOf<ShotDetectionEvent>()
        val collectorJob = launch { detector.shotEvents.collect { synchronized(collected) { collected.add(it) } } }

        try {
            val shot = nWaveChunk(48_000, peakAmplitude = 1.0f, riseSamples = 4, plateauSamples = 8)
            val quiet = FloatArray(256)
            withContext(Dispatchers.Default) {
                coroutineScope {
                    launch {
                        repeat(150) { idx ->
                            val t = 1_000_000_000L + idx * 5_333_333L
                            val buf = if (idx % 10 == 0) shot else quiet
                            detector.processChunk(buf, buf.size, t, 48_000)
                        }
                    }
                    launch {
                        repeat(150) { idx ->
                            when (idx % 4) {
                                0 -> detector.armDetection(1_000_000_000L)
                                1 -> detector.pauseDetectionUntil(1_050_000_000L)
                                2 -> detector.freezeAmbientFloor(idx % 8 == 2)
                                else -> detector.reset()
                            }
                        }
                    }
                }
            }
            assertTrue(detector.dynamicThreshold.isFinite())
            assertTrue(detector.ambientAmplitudeFloor.isFinite())
            assertTrue(detector.ambientTkeoFloor.isFinite())
            assertFalse(detector.dynamicThreshold.isNaN())
        } finally {
            collectorJob.cancel()
        }
    }

    private fun generateRampedBuzzerWaveform(
        sampleRate: Int,
        freq1: Double,
        freq2: Double?,
        durationMs: Int,
        attackSec: Double,
        decaySec: Double,
        gain: Float
    ): FloatArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val attackSamples = (attackSec * sampleRate).toInt().coerceAtLeast(1)
        val decaySamples = (decaySec * sampleRate).toInt().coerceAtLeast(1)
        return FloatArray(numSamples) { i ->
            val t = i.toDouble() / sampleRate
            val tone = if (freq2 == null) {
                sin(2.0 * PI * freq1 * t)
            } else {
                0.5 * sin(2.0 * PI * freq1 * t) + 0.5 * sin(2.0 * PI * freq2 * t)
            }
            val envelope = when {
                i < attackSamples -> 0.5 * (1.0 - cos(PI * i / attackSamples))
                i >= numSamples - decaySamples -> 0.5 * (1.0 - cos(PI * (numSamples - i) / decaySamples))
                else -> 1.0
            }
            (tone * envelope * gain).toFloat()
        }
    }

    @Test
    fun c3AndH6ParAndStartBuzzersAndHardOnsetTonesProduceZeroFalseTriggersAcrossRatesAndSensitivities() = runTest(UnconfinedTestDispatcher()) {
        val rates = listOf(16_000, 44_100, 48_000, 96_000)
        val sensitivities = listOf(0.20f, 0.50f, 0.80f, 0.95f)
        for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)) {
            for (rate in rates) {
                for (sens in sensitivities) {
                    val detector = ShotDetector().apply {
                        operatingMode = TimerOperatingMode.LIVE_FIRE
                        rangeEnvironment = env
                        sensitivityThreshold = sens
                    }
                    val events = mutableListOf<ShotDetectionEvent>()
                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                    try {
                        // 1. BuzzerPlayer Par 2.2 kHz (12ms ramp, 20ms decay, 150ms) across gains
                        for (gain in listOf(0.35f, 0.65f, 0.95f, 1.0f)) {
                            detector.reset()
                            detector.armDetection(1_000_000_000L)
                            val parTone = generateRampedBuzzerWaveform(rate, 2200.0, null, 150, 0.012, 0.020, gain)
                            detector.processChunk(parTone, parTone.size, 1_000_000_000L, rate)
                            assertEquals("Par 2.2kHz ramped false trigger at env=$env rate=$rate sens=$sens gain=$gain", 0, events.size)
                        }

                        // 2. BuzzerPlayer Start 2.8+3.6 kHz (15ms ramp, 25ms decay, 200ms) across gains
                        for (gain in listOf(0.50f, 1.0f)) {
                            detector.reset()
                            detector.armDetection(2_000_000_000L)
                            val startTone = generateRampedBuzzerWaveform(rate, 2800.0, 3600.0, 200, 0.015, 0.025, gain)
                            detector.processChunk(startTone, startTone.size, 2_000_000_000L, rate)
                            assertEquals("Start 2.8+3.6kHz ramped false trigger at env=$env rate=$rate sens=$sens gain=$gain", 0, events.size)
                        }

                        // 3. Hard-onset 2.2 kHz and 2.8+3.6 kHz sines without attack ramp
                        for (gain in listOf(0.35f, 0.65f, 0.95f, 1.0f)) {
                            detector.reset()
                            detector.armDetection(3_000_000_000L)
                            val hardPar = FloatArray(rate / 10) { i ->
                                (gain * sin(2.0 * PI * 2200.0 * i / rate)).toFloat()
                            }
                            detector.processChunk(hardPar, hardPar.size, 3_000_000_000L, rate)
                            assertEquals("Hard-onset 2.2kHz false trigger at env=$env rate=$rate sens=$sens gain=$gain", 0, events.size)

                            detector.reset()
                            detector.armDetection(4_000_000_000L)
                            val hardStart = FloatArray(rate / 10) { i ->
                                val t = i.toDouble() / rate
                                (gain * (0.5 * sin(2.0 * PI * 2800.0 * t) + 0.5 * sin(2.0 * PI * 3600.0 * t))).toFloat()
                            }
                            detector.processChunk(hardStart, hardStart.size, 4_000_000_000L, rate)
                            assertEquals("Hard-onset 2.8+3.6kHz false trigger at env=$env rate=$rate sens=$sens gain=$gain", 0, events.size)
                        }
                    } finally {
                        job.cancel()
                    }
                }
            }
        }
    }

    @Test
    fun c3SampleRateInvariantSharpnessHandlesSuppressed96kIndoorReverbAndUnclippedNWavesWhileRejectingNonShots() = runTest(UnconfinedTestDispatcher()) {
        val rates = listOf(16_000, 44_100, 48_000, 96_000)

        // 1. SUPPRESSED_22LR at 96000 Hz across sens=0.20..0.95, peak=0.40..0.65, plat=0..16
        for (sens in listOf(0.20f, 0.50f, 0.80f, 0.90f, 0.95f)) {
            for (peak in listOf(0.40f, 0.50f, 0.65f)) {
                for (plat in listOf(0, 4, 8, 16)) {
                    val detector = ShotDetector().apply {
                        operatingMode = TimerOperatingMode.LIVE_FIRE
                        rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                        sensitivityThreshold = sens
                        armDetection(1_000_000_000L)
                    }
                    val events = mutableListOf<ShotDetectionEvent>()
                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                    try {
                        val rise = 14 // ~0.15ms at 96 kHz
                        val shot = nWaveChunk(96_000, peakAmplitude = peak, riseSamples = rise, plateauSamples = plat, onsetIndex = 32, chunkSize = 2048)
                        detector.processChunk(shot, shot.size, 1_000_000_000L, 96_000)
                        assertEquals("SUPPRESSED_22LR failed at 96kHz sens=$sens peak=$peak plat=$plat", 1, events.size)
                    } finally {
                        job.cancel()
                    }
                }
            }
        }

        // 2. Physical 0.15ms-rise 0.45f SUPPRESSED_22LR across all 4 sample rates
        for (rate in rates) {
            val detector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val job = launch { detector.shotEvents.collect { events.add(it) } }
            try {
                val rise = ((rate * 15L) / 100_000L).toInt().coerceAtLeast(3)
                val plat = ((rate * 10L) / 100_000L).toInt().coerceAtLeast(2)
                val shot = nWaveChunk(rate, peakAmplitude = 0.45f, riseSamples = rise, plateauSamples = plat, onsetIndex = 24, chunkSize = maxOf(512, rate / 50))
                detector.processChunk(shot, shot.size, 1_000_000_000L, rate)
                assertEquals("SUPPRESSED_22LR 0.15ms-rise failed at rate=$rate", 1, events.size)
            } finally {
                job.cancel()
            }
        }

        // 3. INDOOR_REVERB (0.88f, rise=5, plat=7) and unclipped 4-6 sample N-waves (0.90f, plat=0) across all 4 rates
        for (rate in rates) {
            val indoor = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.INDOOR_REVERB
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val outdoor = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val indoorEvents = mutableListOf<ShotDetectionEvent>()
            val outdoorEvents = mutableListOf<ShotDetectionEvent>()
            val jIn = launch { indoor.shotEvents.collect { indoorEvents.add(it) } }
            val jOut = launch { outdoor.shotEvents.collect { outdoorEvents.add(it) } }
            try {
                val indoorShot = nWaveChunk(rate, peakAmplitude = 0.88f, riseSamples = 5, plateauSamples = 7, onsetIndex = 32, chunkSize = maxOf(512, rate / 50))
                indoor.processChunk(indoorShot, indoorShot.size, 1_000_000_000L, rate)
                assertEquals("INDOOR_REVERB 0.88f failed at rate=$rate", 1, indoorEvents.size)

                for (rise in 4..6) {
                    outdoor.reset()
                    outdoor.armDetection(2_000_000_000L)
                    outdoorEvents.clear()
                    val unclippedShot = nWaveChunk(rate, peakAmplitude = 0.90f, riseSamples = rise, plateauSamples = 0, onsetIndex = 32, chunkSize = maxOf(512, rate / 50))
                    outdoor.processChunk(unclippedShot, unclippedShot.size, 2_000_000_000L, rate)
                    assertEquals("Unclipped $rise-sample N-wave failed at rate=$rate", 1, outdoorEvents.size)
                }

                // Slow 5ms ramp, 3ms speech plosive, and 1-sample glitch remain rejected across all 4 rates
                outdoor.reset()
                outdoor.armDetection(3_000_000_000L)
                outdoorEvents.clear()
                val slowRampSamples = (rate * 5) / 1000
                val slowRamp = FloatArray(maxOf(512, rate / 25)) { i ->
                    if (i in 10 until (10 + slowRampSamples)) (i - 10).toFloat() / slowRampSamples else 0f
                }
                outdoor.processChunk(slowRamp, slowRamp.size, 3_000_000_000L, rate)
                assertEquals("5ms slow ramp false trigger at rate=$rate", 0, outdoorEvents.size)

                outdoor.reset()
                outdoor.armDetection(4_000_000_000L)
                val plosiveSamples = (rate * 3) / 1000
                val plosive = FloatArray(maxOf(512, rate / 25)) { i ->
                    if (i in 10 until (10 + plosiveSamples)) {
                        val t = (i - 10).toDouble() / rate
                        (0.85 * (0.5 * sin(2.0 * PI * 300.0 * t) + 0.5 * sin(2.0 * PI * 700.0 * t))).toFloat()
                    } else 0f
                }
                outdoor.processChunk(plosive, plosive.size, 4_000_000_000L, rate)
                assertEquals("3ms speech plosive false trigger at rate=$rate", 0, outdoorEvents.size)

                outdoor.reset()
                outdoor.armDetection(5_000_000_000L)
                val singleGlitch = FloatArray(512).apply { this[32] = 0.99f }
                outdoor.processChunk(singleGlitch, singleGlitch.size, 5_000_000_000L, rate)
                assertEquals("1-sample glitch false trigger at rate=$rate", 0, outdoorEvents.size)
            } finally {
                jIn.cancel()
                jOut.cancel()
            }
        }
    }

    @Test
    fun c3At16kHzPreserves096fPlateauAt095SensitivityAndRejectsTwoSampleGlitches() = runTest(UnconfinedTestDispatcher()) {
        // 1. 0.96f plateau at 16 kHz with sens=0.95f must not droop below 0.95f
        for (plat in listOf(3, 12)) {
            val detector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
                sensitivityThreshold = 0.95f
                armDetection(1_000_000_000L)
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val job = launch { detector.shotEvents.collect { events.add(it) } }
            try {
                val shot = nWaveChunk(16_000, peakAmplitude = 0.96f, riseSamples = 4, plateauSamples = plat, onsetIndex = 32, chunkSize = 512)
                detector.processChunk(shot, shot.size, 1_000_000_000L, 16_000)
                assertEquals("16kHz 0.96f plateau=$plat at sens=0.95f must confirm", 1, events.size)
            } finally {
                job.cancel()
            }
        }

        // 2. 2-sample 0.99f electrical glitch at 16 kHz rejected across sens=0.20..0.95 and environments
        for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.SUPPRESSED_22LR)) {
            for (sens in listOf(0.20f, 0.50f, 0.80f, 0.95f)) {
                val detector = ShotDetector().apply {
                    operatingMode = TimerOperatingMode.LIVE_FIRE
                    rangeEnvironment = env
                    sensitivityThreshold = sens
                    armDetection(1_000_000_000L)
                }
                val events = mutableListOf<ShotDetectionEvent>()
                val job = launch { detector.shotEvents.collect { events.add(it) } }
                try {
                    val glitch = FloatArray(512).apply {
                        this[32] = 0.99f
                        this[33] = 0.99f
                    }
                    detector.processChunk(glitch, glitch.size, 1_000_000_000L, 16_000)
                    assertEquals("2-sample glitch false trigger at 16kHz env=$env sens=$sens", 0, events.size)
                } finally {
                    job.cancel()
                }
            }
        }
    }

    @Test
    fun h5DryFireSampleZeroImpulseSurvivesChunkGapExceeding20Ms() = runTest(UnconfinedTestDispatcher()) {
        val detector = ShotDetector().apply {
            operatingMode = TimerOperatingMode.DRY_FIRE
            sensitivityThreshold = 0.50f
            armDetection(1_000_000_000L)
        }
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events.add(it) } }
        try {
            val chunk1 = FloatArray(256).apply { this[255] = 0.35f }
            val chunk2 = FloatArray(256) { i ->
                if (i <= 20) { if (i % 2 == 0) -0.35f else 0.35f } else 0f
            }
            val base = 1_000_000_000L
            detector.processChunk(chunk1, chunk1.size, base, 48_000)

            // 25ms gap (> 20ms cancel threshold) must not stamp stale previousSampleNanoTime and cancel at i=1
            val chunk2Start = base + (256L * 1_000_000_000L / 48_000) + 25_000_000L
            detector.processChunk(chunk2, chunk2.size, chunk2Start, 48_000)

            assertEquals(1, events.size)
            assertEquals(chunk2Start, events.single().timestampNanos)
        } finally {
            job.cancel()
        }
    }

    @Test
    fun c3HighFrequencyContinuousAndRampedWhistlesRejectedAcrossRatesAndEnvironments() = runTest(UnconfinedTestDispatcher()) {
        val rateFreqMap = mapOf(
            16_000 to listOf(6000.0 to null, 6500.0 to null, 7000.0 to null, 7500.0 to null, 6500.0 to 7200.0),
            44_100 to listOf(16000.0 to null, 18000.0 to null, 20000.0 to null, 21000.0 to null),
            48_000 to listOf(18000.0 to null, 20000.0 to null, 22000.0 to null, 23000.0 to null),
            96_000 to listOf(35000.0 to null, 40000.0 to null, 44000.0 to null)
        )
        val amplitudes = listOf(0.45f, 0.85f, 0.95f)
        val sensitivities = listOf(0.20f, 0.50f, 0.80f, 0.95f)
        val attackTimesSec = listOf(0.0, 0.0005, 0.0020)

        for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)) {
            for ((rate, freqs) in rateFreqMap) {
                val chunkSize = maxOf(512, rate / 20)
                for (sens in sensitivities) {
                    val detector = ShotDetector().apply {
                        operatingMode = TimerOperatingMode.LIVE_FIRE
                        rangeEnvironment = env
                        sensitivityThreshold = sens
                    }
                    val events = mutableListOf<ShotDetectionEvent>()
                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                    try {
                        for ((f1, f2) in freqs) {
                            for (amp in amplitudes) {
                                for (attackSec in attackTimesSec) {
                                    detector.reset()
                                    detector.armDetection(1_000_000_000L)
                                    events.clear()
                                    val waveform = if (attackSec <= 0.0) {
                                        FloatArray(chunkSize) { i ->
                                            val t = i.toDouble() / rate
                                            val tone = if (f2 == null) {
                                                sin(2.0 * PI * f1 * t)
                                            } else {
                                                0.5 * sin(2.0 * PI * f1 * t) + 0.5 * sin(2.0 * PI * f2 * t)
                                            }
                                            (tone * amp).toFloat()
                                        }
                                    } else {
                                        generateRampedBuzzerWaveform(rate, f1, f2, 50, attackSec, 0.005, amp)
                                    }
                                    detector.processChunk(waveform, waveform.size, 1_000_000_000L, rate)
                                    assertEquals(
                                        "HF whistle false trigger env=$env rate=$rate sens=$sens f1=$f1 f2=$f2 amp=$amp attack=$attackSec",
                                        0,
                                        events.size
                                    )
                                }
                            }
                        }
                    } finally {
                        job.cancel()
                    }
                }
            }
        }
    }

    @Test
    fun c3LowMidHardOnsetTonesAndLowSensitivitySpeechPlosivesRejected() = runTest(UnconfinedTestDispatcher()) {
        val rates = listOf(16_000, 44_100, 48_000, 96_000)
        val sensitivities = listOf(0.20f, 0.50f, 0.80f, 0.95f)

        for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)) {
            for (rate in rates) {
                val chunkSize = maxOf(512, rate / 20)
                val tones = listOf(1500.0 to null, 2200.0 to null, 2800.0 to 3600.0, 4000.0 to null)
                for (sens in sensitivities) {
                    val detector = ShotDetector().apply {
                        operatingMode = TimerOperatingMode.LIVE_FIRE
                        rangeEnvironment = env
                        sensitivityThreshold = sens
                    }
                    val events = mutableListOf<ShotDetectionEvent>()
                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                    try {
                        // 1. Hard-onset sine & cosine/step phase tones
                        for ((f1, f2) in tones) {
                            for (phaseOffset in listOf(0.0, PI / 2.0)) {
                                detector.reset()
                                detector.armDetection(1_000_000_000L)
                                events.clear()
                                val hardTone = FloatArray(chunkSize) { i ->
                                    val t = i.toDouble() / rate
                                    val s = if (f2 == null) {
                                        sin(2.0 * PI * f1 * t + phaseOffset)
                                    } else {
                                        0.5 * sin(2.0 * PI * f1 * t + phaseOffset) +
                                            0.5 * sin(2.0 * PI * f2 * t + phaseOffset)
                                    }
                                    (0.90 * s).toFloat()
                                }
                                detector.processChunk(hardTone, hardTone.size, 1_000_000_000L, rate)
                                assertEquals(
                                    "Hard-onset tone false trigger env=$env rate=$rate sens=$sens f1=$f1 f2=$f2 phase=$phaseOffset",
                                    0,
                                    events.size
                                )
                            }
                        }

                        // 2. 3ms 300+700Hz speech plosive (0.85f) including at low sensitivity 0.20f
                        detector.reset()
                        detector.armDetection(2_000_000_000L)
                        events.clear()
                        val plosiveSamples = (rate * 3) / 1000
                        val plosive = FloatArray(maxOf(512, rate / 25)) { i ->
                            if (i in 10 until (10 + plosiveSamples)) {
                                val t = (i - 10).toDouble() / rate
                                (0.85 * (0.5 * sin(2.0 * PI * 300.0 * t) + 0.5 * sin(2.0 * PI * 700.0 * t))).toFloat()
                            } else {
                                0f
                            }
                        }
                        detector.processChunk(plosive, plosive.size, 2_000_000_000L, rate)
                        assertEquals(
                            "3ms speech plosive false trigger env=$env rate=$rate sens=$sens",
                            0,
                            events.size
                        )
                    } finally {
                        job.cancel()
                    }
                }
            }
        }
    }

    @Test
    fun c3SingleSpikeWithShortNonShotTailsRejectedAcrossRatesAndEnvironments() = runTest(UnconfinedTestDispatcher()) {
        val patterns = listOf(
            "A" to floatArrayOf(0.99f, 0.55f, 0.45f),
            "B" to floatArrayOf(0.99f, 0.65f, 0.55f, 0.48f, 0.40f),
            "C" to floatArrayOf(0.99f, 0.80f, 0.60f, 0.50f),
            "D" to floatArrayOf(0.85f, 0.82f, 0.78f),
            "E" to floatArrayOf(0.95f, 0.75f, 0.55f, 0.42f, 0.35f),
            "F" to floatArrayOf(0.99f, 0.50f, 0.50f, 0.50f, 0.50f, 0.50f, 0.50f)
        )
        val rates = listOf(16_000, 44_100, 48_000)
        val sensitivities = listOf(0.20f, 0.50f, 0.80f, 0.95f)

        for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)) {
            for (rate in rates) {
                for (sens in sensitivities) {
                    val detector = ShotDetector().apply {
                        operatingMode = TimerOperatingMode.LIVE_FIRE
                        rangeEnvironment = env
                        sensitivityThreshold = sens
                    }
                    val events = mutableListOf<ShotDetectionEvent>()
                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                    try {
                        for ((label, pattern) in patterns) {
                            detector.reset()
                            detector.armDetection(1_000_000_000L)
                            events.clear()
                            val glitch = FloatArray(512)
                            for (k in pattern.indices) {
                                glitch[32 + k] = pattern[k]
                            }
                            detector.processChunk(glitch, glitch.size, 1_000_000_000L, rate)
                            assertEquals(
                                "Single-spike tail pattern $label false trigger env=$env rate=$rate sens=$sens",
                                0,
                                events.size
                            )
                        }
                    } finally {
                        job.cancel()
                    }
                }
            }
        }
    }

    @Test
    fun c3IndoorReverb088At16kHzAndFastRarefactionUnclippedNWavesDetected() = runTest(UnconfinedTestDispatcher()) {
        // 1. INDOOR_REVERB 0.88f (rise=5, plat=7) @ 16 kHz at sens=0.50f and 0.80f
        for (sens in listOf(0.50f, 0.80f)) {
            val detector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = RangeEnvironment.INDOOR_REVERB
                sensitivityThreshold = sens
                armDetection(1_000_000_000L)
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val job = launch { detector.shotEvents.collect { events.add(it) } }
            try {
                val indoorShot = nWaveChunk(16_000, peakAmplitude = 0.88f, riseSamples = 5, plateauSamples = 7, onsetIndex = 32, chunkSize = 512)
                detector.processChunk(indoorShot, indoorShot.size, 1_000_000_000L, 16_000)
                assertEquals("INDOOR_REVERB 0.88f at 16kHz sens=$sens must confirm", 1, events.size)
            } finally {
                job.cancel()
            }
        }

        // 2. Fast-rarefaction unclipped N-waves (0.90f and 0.95f, rise=4..6, plat=0) across 16/44.1/48/96 kHz at sens=0.80f
        for (rate in listOf(16_000, 44_100, 48_000, 96_000)) {
            for (peak in listOf(0.90f, 0.95f)) {
                for (rise in 4..6) {
                    val detector = ShotDetector().apply {
                        operatingMode = TimerOperatingMode.LIVE_FIRE
                        rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
                        sensitivityThreshold = 0.80f
                        armDetection(1_000_000_000L)
                    }
                    val events = mutableListOf<ShotDetectionEvent>()
                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                    try {
                        val shot = nWaveChunk(
                            sampleRate = rate,
                            peakAmplitude = peak,
                            riseSamples = rise,
                            plateauSamples = 0,
                            onsetIndex = 32,
                            chunkSize = maxOf(512, rate / 50)
                        )
                        detector.processChunk(shot, shot.size, 1_000_000_000L, rate)
                        assertEquals(
                            "Fast-rarefaction unclipped N-wave failed rate=$rate peak=$peak rise=$rise",
                            1,
                            events.size
                        )
                    } finally {
                        job.cancel()
                    }
                }
            }
        }
    }

    @Test
    fun c3Suppressed22LrInAmbientNoiseAnd96kShotWithReverbTailDetected() = runTest(UnconfinedTestDispatcher()) {
        // 1. SUPPRESSED_22LR 0.40f N-wave in 0.20f/0.25f 250+600Hz continuous background noise across 44.1/48/96 kHz
        for (rate in listOf(44_100, 48_000, 96_000)) {
            for (noiseAmp in listOf(0.20f, 0.25f)) {
                val detector = ShotDetector().apply {
                    operatingMode = TimerOperatingMode.LIVE_FIRE
                    rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                    sensitivityThreshold = 0.80f
                    armDetection(1_000_000_000L)
                }
                val events = mutableListOf<ShotDetectionEvent>()
                val job = launch { detector.shotEvents.collect { events.add(it) } }
                try {
                    val chunkSize = maxOf(1024, rate / 20)
                    val rise = ((rate * 15L) / 100_000L).toInt().coerceAtLeast(3)
                    val plat = ((rate * 10L) / 100_000L).toInt().coerceAtLeast(2)
                    val shotOnly = nWaveChunk(rate, peakAmplitude = 0.40f, riseSamples = rise, plateauSamples = plat, onsetIndex = chunkSize / 2, chunkSize = chunkSize)
                    val combined = FloatArray(chunkSize) { i ->
                        val t = i.toDouble() / rate
                        val bg = noiseAmp * (0.5 * sin(2.0 * PI * 250.0 * t) + 0.5 * sin(2.0 * PI * 600.0 * t)).toFloat()
                        (bg + shotOnly[i]).coerceIn(-1.0f, 1.0f)
                    }
                    detector.processChunk(combined, combined.size, 1_000_000_000L, rate)
                    assertEquals(
                        "SUPPRESSED_22LR 0.40f in ${noiseAmp}f ambient noise failed at rate=$rate",
                        1,
                        events.size
                    )
                } finally {
                    job.cancel()
                }
            }
        }

        // 2. 96 kHz 0.98f N-wave (plat=12) followed by 0.55f 900Hz reverb tail
        for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB)) {
            val detector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = env
                sensitivityThreshold = 0.80f
                armDetection(1_000_000_000L)
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val job = launch { detector.shotEvents.collect { events.add(it) } }
            try {
                val rate = 96_000
                val chunkSize = 2048
                val onset = 32
                val shot = nWaveChunk(rate, peakAmplitude = 0.98f, riseSamples = 5, plateauSamples = 12, onsetIndex = onset, chunkSize = chunkSize)
                val rarefaction = ((rate * 15L) / 100_000L).toInt().coerceAtLeast(3)
                val tailStart = onset + 5 + 12 + rarefaction * 2
                for (i in tailStart until chunkSize) {
                    val t = (i - tailStart).toDouble() / rate
                    shot[i] = (0.55 * sin(2.0 * PI * 900.0 * t)).toFloat()
                }
                detector.processChunk(shot, shot.size, 1_000_000_000L, rate)
                assertEquals("96kHz 0.98f shot with 0.55f 900Hz reverb tail failed at env=$env", 1, events.size)
            } finally {
                job.cancel()
            }
        }
    }

    @Test
    fun h5SecondQuietShotAfterLoudShotAndReverbNotMaskedByLongTermEnergy() = runTest(UnconfinedTestDispatcher()) {
        val rate = 48_000
        for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.SUPPRESSED_22LR)) {
            val detector = ShotDetector().apply {
                operatingMode = TimerOperatingMode.LIVE_FIRE
                rangeEnvironment = env
                sensitivityThreshold = 0.40f
                echoLockoutMs = 80
                armDetection(1_000_000_000L)
            }
            val events = mutableListOf<ShotDetectionEvent>()
            val job = launch { detector.shotEvents.collect { events.add(it) } }
            try {
                // Shot #1: loud 0.98f N-wave
                val shot1 = nWaveChunk(rate, peakAmplitude = 0.98f, riseSamples = 4, plateauSamples = 8, onsetIndex = 32, chunkSize = 512)
                var timeNs = 1_000_000_000L
                detector.processChunk(shot1, shot1.size, timeNs, rate)
                assertEquals("Shot #1 should confirm for env=$env", 1, events.size)
                timeNs += (512L * 1_000_000_000L) / rate

                // 70ms of 0.78f 500Hz reverb during lockout
                val reverbSamples = (rate * 70L) / 1000L
                var samplePos = 0L
                while (samplePos < reverbSamples) {
                    val n = minOf(256L, reverbSamples - samplePos).toInt()
                    val reverbChunk = FloatArray(n) { i ->
                        val t = (samplePos + i).toDouble() / rate
                        (0.78 * sin(2.0 * PI * 500.0 * t)).toFloat()
                    }
                    detector.processChunk(reverbChunk, n, timeNs, rate)
                    timeNs += (n.toLong() * 1_000_000_000L) / rate
                    samplePos += n
                }

                // 20ms quiet settle to allow LOCKOUT -> DECAYING -> ARMED
                timeNs = feedContinuousSilence(detector, timeNs, durationMs = 20L, sampleRate = rate)
                assertEquals("Detector should settle back to ARMED after 20ms silence for env=$env", DetectorState.ARMED, detector.currentState)

                // Shot #2: quieter 0.45f N-wave must NOT be masked by inflated longTermEnergy
                val shot2 = nWaveChunk(rate, peakAmplitude = 0.45f, riseSamples = 4, plateauSamples = 8, onsetIndex = 32, chunkSize = 512)
                detector.processChunk(shot2, shot2.size, timeNs, rate)
                assertEquals("Shot #2 (0.45f) was masked after Shot #1 + 70ms reverb for env=$env", 2, events.size)
            } finally {
                job.cancel()
            }
        }
    }

    @Test
    fun c3RealisticReverbAndSuppressedNoiseRealShotsDetected() = runTest(UnconfinedTestDispatcher()) {
        // 1. 0.98f N-wave + exponentially damped (tau = 25 ms) sine reverb tails (1200-3000 Hz, 0.30-0.55f)
        for (rate in listOf(44_100, 48_000, 96_000)) {
            for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB)) {
                for (plat in listOf(6, 12)) {
                    for (freq in listOf(1200.0, 1500.0, 2000.0, 2500.0, 3000.0)) {
                        for (reverbAmp in listOf(0.30f, 0.45f, 0.55f)) {
                            val detector = ShotDetector().apply {
                                operatingMode = TimerOperatingMode.LIVE_FIRE
                                rangeEnvironment = env
                                sensitivityThreshold = 0.80f
                                armDetection(1_000_000_000L)
                            }
                            val events = mutableListOf<ShotDetectionEvent>()
                            val job = launch { detector.shotEvents.collect { events.add(it) } }
                            try {
                                val chunkSize = maxOf(2048, rate / 20)
                                val onset = 32
                                val rise = 5
                                val rarefaction = ((rate * 15L) / 100_000L).toInt().coerceAtLeast(3)
                                val shot = nWaveChunk(rate, peakAmplitude = 0.98f, riseSamples = rise, plateauSamples = plat, onsetIndex = onset, chunkSize = chunkSize)
                                val tailStart = onset + rise + plat + rarefaction * 2
                                for (i in tailStart until chunkSize) {
                                    val t = (i - tailStart).toDouble() / rate
                                    shot[i] = (reverbAmp * exp(-t / 0.025) * sin(2.0 * PI * freq * t)).toFloat()
                                }
                                detector.processChunk(shot, shot.size, 1_000_000_000L, rate)
                                assertEquals(
                                    "Real shot + damped reverb failed rate=$rate env=$env plat=$plat freq=$freq amp=$reverbAmp",
                                    1,
                                    events.size
                                )
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                }
            }
        }

        // 2. SUPPRESSED_22LR 0.40f N-wave in deterministic white noise (0.15-0.25f) and 1.5+2.5 kHz ambient noise
        for (rate in listOf(44_100, 48_000, 96_000)) {
            val chunkSize = maxOf(1024, rate / 20)
            val rise = ((rate * 15L) / 100_000L).toInt().coerceAtLeast(3)
            val plat = ((rate * 10L) / 100_000L).toInt().coerceAtLeast(2)
            val onset = chunkSize / 2
            val shotOnly = nWaveChunk(rate, peakAmplitude = 0.40f, riseSamples = rise, plateauSamples = plat, onsetIndex = onset, chunkSize = chunkSize)

            for (noiseAmp in listOf(0.15f, 0.20f, 0.25f)) {
                val rng = Random(42)
                val whiteCombined = FloatArray(chunkSize) { i ->
                    val bg = ((rng.nextFloat() * 2f) - 1f) * noiseAmp
                    (bg + shotOnly[i]).coerceIn(-1.0f, 1.0f)
                }
                val detector = ShotDetector().apply {
                    operatingMode = TimerOperatingMode.LIVE_FIRE
                    rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                    sensitivityThreshold = 0.80f
                    armDetection(1_000_000_000L)
                }
                val events = mutableListOf<ShotDetectionEvent>()
                val job = launch { detector.shotEvents.collect { events.add(it) } }
                try {
                    detector.processChunk(whiteCombined, whiteCombined.size, 1_000_000_000L, rate)
                    assertEquals(
                        "SUPPRESSED_22LR 0.40f in ${noiseAmp}f white noise failed at rate=$rate",
                        1,
                        events.size
                    )
                } finally {
                    job.cancel()
                }
            }

            for (noiseAmp in listOf(0.15f, 0.20f, 0.25f)) {
                var testedPhases = 0
                for (phase in listOf(0.0, PI / 2.0, PI, 3.0 * PI / 2.0)) {
                    val toneCombined = FloatArray(chunkSize) { i ->
                        val t = i.toDouble() / rate
                        val bg = noiseAmp * (0.5 * sin(2.0 * PI * 1500.0 * t + phase) + 0.5 * sin(2.0 * PI * 2500.0 * t + phase)).toFloat()
                        (bg + shotOnly[i]).coerceIn(-1.0f, 1.0f)
                    }
                    val compositePeak = (onset until minOf(chunkSize, onset + 30)).maxOf { toneCombined[it] }
                    if (compositePeak < 0.36f) continue
                    testedPhases++
                    val detector = ShotDetector().apply {
                        operatingMode = TimerOperatingMode.LIVE_FIRE
                        rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                        sensitivityThreshold = 0.80f
                        armDetection(1_000_000_000L)
                    }
                    val events = mutableListOf<ShotDetectionEvent>()
                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                    try {
                        detector.processChunk(toneCombined, toneCombined.size, 1_000_000_000L, rate)
                        assertEquals(
                            "SUPPRESSED_22LR 0.40f in ${noiseAmp}f 1.5+2.5kHz noise failed at rate=$rate phase=$phase peak=$compositePeak",
                            1,
                            events.size
                        )
                    } finally {
                        job.cancel()
                    }
                }
                assertTrue("Expected at least one non-cancelled phase for rate=$rate noiseAmp=$noiseAmp", testedPhases >= 1)
            }
        }
    }

    @Test
    fun c3DecayingTailTonesAtThreeAndFiveMsRejectedAcrossPhases() = runTest(UnconfinedTestDispatcher()) {
        val phases = listOf(0.0, PI / 4.0, PI / 2.0, 3.0 * PI / 4.0)
        val envs = listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)

        // 1. 5 ms cosine-decay-tail tones (hard_decay5ms and ramp2ms_decay5ms)
        for (rate in listOf(16_000, 44_100, 48_000, 96_000)) {
            val hfFreqs = when (rate) {
                16_000 -> listOf(6500.0)
                44_100, 48_000 -> listOf(18_000.0, 20_000.0, 22_000.0)
                else -> listOf(35_000.0, 44_000.0)
            }
            val chunkSize = maxOf(512, rate / 20)
            val onset = 32
            for (kind in listOf("hard_decay5ms", "ramp2ms_decay5ms")) {
                for (freq in listOf(1500.0) + hfFreqs) {
                    for (phase in phases) {
                        for (amp in listOf(0.45f, 0.90f, 0.95f)) {
                            val chunk = FloatArray(chunkSize) { i ->
                                if (i < onset) 0f else {
                                    val t = (i - onset).toDouble() / rate
                                    val envGain = if (kind == "hard_decay5ms") {
                                        if (t <= 0.005) 0.5 * (1.0 + cos(PI * t / 0.005)) else 0.0
                                    } else {
                                        when {
                                            t < 0.002 -> t / 0.002
                                            t <= 0.007 -> 0.5 * (1.0 + cos(PI * (t - 0.002) / 0.005))
                                            else -> 0.0
                                        }
                                    }
                                    (amp * envGain * sin(2.0 * PI * freq * t + phase)).toFloat()
                                }
                            }
                            for (env in envs) {
                                for (sens in listOf(0.20f, 0.50f, 0.60f, 0.80f)) {
                                    val detector = ShotDetector().apply {
                                        operatingMode = TimerOperatingMode.LIVE_FIRE
                                        rangeEnvironment = env
                                        sensitivityThreshold = sens
                                        armDetection(1_000_000_000L)
                                    }
                                    val events = mutableListOf<ShotDetectionEvent>()
                                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                                    try {
                                        detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                        assertEquals(
                                            "5ms tone false trigger kind=$kind rate=$rate freq=$freq phase=$phase amp=$amp env=$env sens=$sens",
                                            0,
                                            events.size
                                        )
                                    } finally {
                                        job.cancel()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dual-tone 2800+3600 Hz and 6500+7200 Hz 5 ms decay tones
            for (pair in listOf(2800.0 to 3600.0, 6500.0 to 7200.0)) {
                for (kind in listOf("hard_decay5ms", "ramp2ms_decay5ms")) {
                    for (phase in phases) {
                        val chunk = FloatArray(chunkSize) { i ->
                            if (i < onset) 0f else {
                                val t = (i - onset).toDouble() / rate
                                val envGain = if (kind == "hard_decay5ms") {
                                    if (t <= 0.005) 0.5 * (1.0 + cos(PI * t / 0.005)) else 0.0
                                } else {
                                    when {
                                        t < 0.002 -> t / 0.002
                                        t <= 0.007 -> 0.5 * (1.0 + cos(PI * (t - 0.002) / 0.005))
                                        else -> 0.0
                                    }
                                }
                                val tone = 0.5 * sin(2.0 * PI * pair.first * t + phase) + 0.5 * sin(2.0 * PI * pair.second * t + phase)
                                (0.90 * envGain * tone).toFloat()
                            }
                        }
                        for (env in envs) {
                            for (sens in listOf(0.20f, 0.50f, 0.80f)) {
                                val detector = ShotDetector().apply {
                                    operatingMode = TimerOperatingMode.LIVE_FIRE
                                    rangeEnvironment = env
                                    sensitivityThreshold = sens
                                    armDetection(1_000_000_000L)
                                }
                                val events = mutableListOf<ShotDetectionEvent>()
                                val job = launch { detector.shotEvents.collect { events.add(it) } }
                                try {
                                    detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                    assertEquals(
                                        "5ms dual-tone false trigger pair=$pair kind=$kind rate=$rate phase=$phase env=$env sens=$sens",
                                        0,
                                        events.size
                                    )
                                } finally {
                                    job.cancel()
                                }
                            }
                        }
                    }
                }
            }

            // 2. 3 ms cosine-decay bursts (short_decay3ms)
            val shortFreqs = when (rate) {
                16_000 -> listOf(1500.0, 2200.0, 4000.0, 6500.0)
                44_100, 48_000 -> listOf(16_000.0, 19_000.0, 22_000.0)
                else -> listOf(35_000.0, 42_000.0, 46_000.0)
            }
            for (freq in shortFreqs) {
                for (phase in listOf(0.0, PI / 4.0, PI / 2.0)) {
                    for (amp in listOf(0.45f, 0.90f)) {
                        val chunk = FloatArray(chunkSize) { i ->
                            if (i < onset) 0f else {
                                val t = (i - onset).toDouble() / rate
                                val envGain = if (t <= 0.003) 0.5 * (1.0 + cos(PI * t / 0.003)) else 0.0
                                (amp * envGain * sin(2.0 * PI * freq * t + phase)).toFloat()
                            }
                        }
                        for (env in envs) {
                            for (sens in listOf(0.20f, 0.50f, 0.80f)) {
                                val detector = ShotDetector().apply {
                                    operatingMode = TimerOperatingMode.LIVE_FIRE
                                    rangeEnvironment = env
                                    sensitivityThreshold = sens
                                    armDetection(1_000_000_000L)
                                }
                                val events = mutableListOf<ShotDetectionEvent>()
                                val job = launch { detector.shotEvents.collect { events.add(it) } }
                                try {
                                    detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                    assertEquals(
                                        "3ms decay burst false trigger rate=$rate freq=$freq phase=$phase amp=$amp env=$env sens=$sens",
                                        0,
                                        events.size
                                    )
                                } finally {
                                    job.cancel()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun c3LowMid1000To1400HzRampedAndDecayingTonesRejected() = runTest(UnconfinedTestDispatcher()) {
        val freqs = listOf(1000.0, 1100.0, 1200.0, 1300.0, 1400.0)
        val kinds = listOf("hard_onset", "ramp2ms_decay5ms", "hard_decay5ms", "short_decay3ms")
        val phases = listOf(0.0, PI / 4.0, PI / 2.0, 3.0 * PI / 4.0)
        val amps = listOf(0.45f, 0.85f, 0.95f)
        val sensList = listOf(0.20f, 0.40f, 0.60f, 0.80f, 0.95f)
        val envs = listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)

        for (rate in listOf(16_000, 44_100, 48_000, 96_000)) {
            val chunkSize = maxOf(512, rate / 20)
            val onset = 32
            for (freq in freqs) {
                for (kind in kinds) {
                    for (phase in phases) {
                        for (amp in amps) {
                            val chunk = FloatArray(chunkSize) { i ->
                                if (i < onset) 0f else {
                                    val t = (i - onset).toDouble() / rate
                                    val envGain = when (kind) {
                                        "hard_onset" -> 1.0
                                        "ramp2ms_decay5ms" -> when {
                                            t < 0.002 -> t / 0.002
                                            t <= 0.007 -> 0.5 * (1.0 + cos(PI * (t - 0.002) / 0.005))
                                            else -> 0.0
                                        }
                                        "hard_decay5ms" -> if (t <= 0.005) 0.5 * (1.0 + cos(PI * t / 0.005)) else 0.0
                                        else -> if (t <= 0.003) 0.5 * (1.0 + cos(PI * t / 0.003)) else 0.0
                                    }
                                    (amp * envGain * sin(2.0 * PI * freq * t + phase)).toFloat()
                                }
                            }
                            for (env in envs) {
                                for (sens in sensList) {
                                    val detector = ShotDetector().apply {
                                        operatingMode = TimerOperatingMode.LIVE_FIRE
                                        rangeEnvironment = env
                                        sensitivityThreshold = sens
                                        armDetection(1_000_000_000L)
                                    }
                                    val events = mutableListOf<ShotDetectionEvent>()
                                    val job = launch { detector.shotEvents.collect { events.add(it) } }
                                    try {
                                        detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                        assertEquals(
                                            "Low-mid tone false trigger rate=$rate freq=$freq kind=$kind phase=$phase amp=$amp env=$env sens=$sens",
                                            0,
                                            events.size
                                        )
                                    } finally {
                                        job.cancel()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun c3ContinuousNyquistAndClippedNearNyquistRejected() = runTest(UnconfinedTestDispatcher()) {
        val envs = listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)
        val sensList = listOf(0.20f, 0.50f, 0.80f, 0.95f)

        // 1. Continuous fs/2 in 50 ms chunks (starting at i=0 and delayed i=128) across all rates including 1.0f
        for (rate in listOf(16_000, 44_100, 48_000, 96_000)) {
            val chunkSize = rate / 20 // 50 ms
            for (startIdx in listOf(0, 128)) {
                for (amp in listOf(0.45f, 0.95f, 1.0f)) {
                    val chunk = FloatArray(chunkSize) { i ->
                        if (i < startIdx) 0f else if ((i - startIdx) % 2 == 0) amp else -amp
                    }
                    for (env in envs) {
                        for (sens in sensList) {
                            val detector = ShotDetector().apply {
                                operatingMode = TimerOperatingMode.LIVE_FIRE
                                rangeEnvironment = env
                                sensitivityThreshold = sens
                                armDetection(1_000_000_000L)
                            }
                            val events = mutableListOf<ShotDetectionEvent>()
                            val job = launch { detector.shotEvents.collect { events.add(it) } }
                            try {
                                detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                assertEquals(
                                    "50ms fs/2 chunk false trigger rate=$rate start=$startIdx amp=$amp env=$env sens=$sens",
                                    0,
                                    events.size
                                )
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                }
            }

            // Streamed consecutive fs/2 chunks across chunk sizes (128/192/240/256/288/512/2400)
            for (streamChunkSize in listOf(128, 192, 240, 256, 288, 512, 2400)) {
                for (amp in listOf(0.45f, 0.95f, 1.0f)) {
                    for (env in envs) {
                        for (sens in listOf(0.20f, 0.50f, 0.80f)) {
                            val detector = ShotDetector().apply {
                                operatingMode = TimerOperatingMode.LIVE_FIRE
                                rangeEnvironment = env
                                sensitivityThreshold = sens
                                echoLockoutMs = 50
                                armDetection(1_000_000_000L)
                            }
                            val events = mutableListOf<ShotDetectionEvent>()
                            val job = launch { detector.shotEvents.collect { events.add(it) } }
                            try {
                                val totalChunks = ((rate * 200L) / 1000L / streamChunkSize).toInt().coerceAtLeast(4)
                                var timeNs = 1_000_000_000L
                                for (c in 0 until totalChunks) {
                                    val chunk = FloatArray(streamChunkSize) { i -> if (i % 2 == 0) amp else -amp }
                                    detector.processChunk(chunk, streamChunkSize, timeNs, rate)
                                    timeNs += (streamChunkSize.toLong() * 1_000_000_000L) / rate
                                }
                                assertEquals(
                                    "Streamed $streamChunkSize-sample fs/2 false trigger rate=$rate amp=$amp env=$env sens=$sens",
                                    0,
                                    events.size
                                )
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                }
            }
        }

        // 2. Hard-clipped 7800 Hz @ 16 kHz across phases and clip rails (-0.95..0.95, -1.0..1.0)
        val rate16k = 16_000
        val chunkSize16k = 800
        for (phase in listOf(0.0, PI / 4.0, PI / 2.0)) {
            for (clipRail in listOf(0.95f, 1.0f)) {
                val chunk = FloatArray(chunkSize16k) { i ->
                    if (i < 32) 0f else {
                        val t = (i - 32).toDouble() / rate16k
                        (2.5 * sin(2.0 * PI * 7800.0 * t + phase)).toFloat().coerceIn(-clipRail, clipRail)
                    }
                }
                for (env in envs) {
                    for (sens in listOf(0.20f, 0.50f, 0.80f)) {
                        val detector = ShotDetector().apply {
                            operatingMode = TimerOperatingMode.LIVE_FIRE
                            rangeEnvironment = env
                            sensitivityThreshold = sens
                            armDetection(1_000_000_000L)
                        }
                        val events = mutableListOf<ShotDetectionEvent>()
                        val job = launch { detector.shotEvents.collect { events.add(it) } }
                        try {
                            detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate16k)
                            assertEquals(
                                "Clipped 7800Hz@16kHz false trigger phase=$phase rail=$clipRail env=$env sens=$sens",
                                0,
                                events.size
                            )
                        } finally {
                            job.cancel()
                        }
                    }
                }
            }
        }
    }

    @Test
    fun c3PatternFSubPlateauAndClippedSpeechPlosivesRejected() = runTest(UnconfinedTestDispatcher()) {
        val envs = listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)
        val sensList = listOf(0.20f, 0.50f, 0.80f, 0.95f)
        val patterns = listOf(
            "tail4" to floatArrayOf(0.95f, 0.50f, 0.50f, -0.25f),
            "tail5" to floatArrayOf(0.95f, 0.50f, 0.50f, -0.25f, -0.25f),
            "tail6" to floatArrayOf(0.95f, 0.50f, 0.50f, -0.25f, -0.25f, -0.25f)
        )

        // 1. Pattern F_sub_plateau variants
        for (rate in listOf(16_000, 44_100, 48_000, 96_000)) {
            val chunkSize = maxOf(512, rate / 20)
            for ((name, pat) in patterns) {
                for (onset in listOf(32, 128)) {
                    val chunk = FloatArray(chunkSize)
                    for (k in pat.indices) {
                        chunk[onset + k] = pat[k]
                    }
                    for (env in envs) {
                        for (sens in sensList) {
                            val detector = ShotDetector().apply {
                                operatingMode = TimerOperatingMode.LIVE_FIRE
                                rangeEnvironment = env
                                sensitivityThreshold = sens
                                armDetection(1_000_000_000L)
                            }
                            val events = mutableListOf<ShotDetectionEvent>()
                            val job = launch { detector.shotEvents.collect { events.add(it) } }
                            try {
                                detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                assertEquals(
                                    "Pattern F_sub_plateau ($name) false trigger rate=$rate onset=$onset env=$env sens=$sens",
                                    0,
                                    events.size
                                )
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                }
            }

            // 2. Clipped & unclipped 2, 3, 4, 6 ms speech plosives
            val freqPairs = listOf(200.0 to 500.0, 300.0 to 700.0, 400.0 to 900.0, 500.0 to 1200.0)
            for (durMs in listOf(2, 3, 4, 6)) {
                val durSec = durMs / 1000.0
                for ((f1, f2) in freqPairs) {
                    for (clipMode in listOf(0, 1, 2)) {
                        val chunk = FloatArray(chunkSize) { i ->
                            if (i < 32) 0f else {
                                val t = (i - 32).toDouble() / rate
                                if (t > durSec) 0f else {
                                    val envGain = 0.5 * (1.0 - cos(2.0 * PI * t / durSec))
                                    val raw = envGain * (0.55 * sin(2.0 * PI * f1 * t) + 0.45 * sin(2.0 * PI * f2 * t))
                                    when (clipMode) {
                                        0 -> (0.85 * raw).toFloat()
                                        1 -> (2.5 * raw).toFloat().coerceIn(-0.95f, 0.95f)
                                        else -> (2.5 * raw).toFloat().coerceIn(-1.0f, 1.0f)
                                    }
                                }
                            }
                        }
                        for (env in envs) {
                            for (sens in sensList) {
                                val detector = ShotDetector().apply {
                                    operatingMode = TimerOperatingMode.LIVE_FIRE
                                    rangeEnvironment = env
                                    sensitivityThreshold = sens
                                    armDetection(1_000_000_000L)
                                }
                                val events = mutableListOf<ShotDetectionEvent>()
                                val job = launch { detector.shotEvents.collect { events.add(it) } }
                                try {
                                    detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                    assertEquals(
                                        "Speech plosive false trigger rate=$rate dur=${durMs}ms f=$f1+$f2 clip=$clipMode env=$env sens=$sens",
                                        0,
                                        events.size
                                    )
                                } finally {
                                    job.cancel()
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    fun c3SixteenKhzClippedPlateausWithReverbAndNinetySixKhzShortUnclippedNWavesDetected() =
        runTest(UnconfinedTestDispatcher()) {
            // 1. 16 kHz 0.98f clipped N-wave (plateau = 2..12) + 1.2-3.0 kHz decaying reverb tail (0.30-0.55f)
            val rate16k = 16_000
            for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB)) {
                for (plateau in listOf(2, 4, 6, 8, 10, 12)) {
                    for (reverbFreq in listOf(1200.0, 2000.0, 3000.0)) {
                        for (reverbAmp in listOf(0.30f, 0.55f)) {
                            val chunk = nWaveChunk(
                                sampleRate = rate16k,
                                peakAmplitude = 0.98f,
                                riseSamples = 2,
                                plateauSamples = plateau,
                                onsetIndex = 32,
                                chunkSize = 800
                            )
                            val rarefactionSamples = ((rate16k * 15L) / 100_000L).toInt().coerceAtLeast(3)
                            val tailStart = 32 + 2 + plateau + rarefactionSamples * 2
                            for (i in tailStart until chunk.size) {
                                val tSec = (i - tailStart).toDouble() / rate16k
                                val decay = exp(-tSec / 0.025)
                                val reverb = (reverbAmp * decay * sin(2.0 * PI * reverbFreq * tSec)).toFloat()
                                chunk[i] = (chunk[i] + reverb).coerceIn(-0.98f, 0.98f)
                            }
                            for (sens in listOf(0.20f, 0.50f, 0.80f)) {
                                val detector = ShotDetector().apply {
                                    operatingMode = TimerOperatingMode.LIVE_FIRE
                                    rangeEnvironment = env
                                    sensitivityThreshold = sens
                                    armDetection(1_000_000_000L)
                                }
                                val events = mutableListOf<ShotDetectionEvent>()
                                val job = launch { detector.shotEvents.collect { events.add(it) } }
                                try {
                                    detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate16k)
                                    assertEquals(
                                        "16kHz clipped N-wave + reverb missed env=$env plat=$plateau f=$reverbFreq amp=$reverbAmp sens=$sens",
                                        1,
                                        events.size
                                    )
                                } finally {
                                    job.cancel()
                                }
                            }
                        }
                    }
                }
            }

            // 2. 96 kHz 0.90f unclipped 4-6-sample rise N-wave (plateau = 0, 1)
            val rate96k = 96_000
            for (env in listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)) {
                for (rise in listOf(4, 5, 6)) {
                    for (plateau in listOf(0, 1)) {
                        val chunk = nWaveChunk(
                            sampleRate = rate96k,
                            peakAmplitude = 0.90f,
                            riseSamples = rise,
                            plateauSamples = plateau,
                            onsetIndex = 96,
                            chunkSize = 4800
                        )
                        for (sens in listOf(0.20f, 0.50f, 0.80f)) {
                            val detector = ShotDetector().apply {
                                operatingMode = TimerOperatingMode.LIVE_FIRE
                                rangeEnvironment = env
                                sensitivityThreshold = sens
                                armDetection(1_000_000_000L)
                            }
                            val events = mutableListOf<ShotDetectionEvent>()
                            val job = launch { detector.shotEvents.collect { events.add(it) } }
                            try {
                                detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate96k)
                                assertEquals(
                                    "96kHz unclipped short N-wave missed env=$env rise=$rise plat=$plateau sens=$sens",
                                    1,
                                    events.size
                                )
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                }
            }
        }

    @Test
    fun c3AsymmetricRarefactionAndPrecursorShotsDetectedWhileHannRampPlosivesRejected() =
        runTest(UnconfinedTestDispatcher()) {
            val envs = listOf(RangeEnvironment.OUTDOOR_FAST, RangeEnvironment.INDOOR_REVERB, RangeEnvironment.SUPPRESSED_22LR)
            val rates = listOf(16_000, 44_100, 48_000, 96_000)

            for (rate in rates) {
                val chunkSize = maxOf(512, rate / 20)
                val onset = maxOf(32, rate / 1000)
                val rise = ((rate * 15L) / 100_000L).toInt().coerceIn(2, 6)
                val posHold = ((rate * 12L) / 100_000L).toInt().coerceAtLeast(2)
                val negHold = ((rate * 20L) / 100_000L).toInt().coerceAtLeast(3)

                // A. Rarefaction-dominant asymmetric N-waves (1.22x at sens <= 0.80, 1.35x at sens <= 0.70)
                val rarefCases = listOf(
                    Triple(1.22f, 0.80f, listOf(0.20f, 0.50f, 0.80f)),
                    Triple(1.35f, 0.74f, listOf(0.20f, 0.50f, 0.70f))
                )
                for ((rarefRatio, basePeak, caseSens) in rarefCases) {
                    val rarefChunk = FloatArray(chunkSize)
                    for (k in 0 until rise) {
                        rarefChunk[onset + k] = basePeak * (k + 1).toFloat() / rise.toFloat()
                    }
                    var cursor = onset + rise
                    for (k in 0 until posHold) {
                        rarefChunk[cursor++] = basePeak * cos((PI / 2.0) * (k.toDouble() / posHold)).toFloat()
                    }
                    for (k in 0 until negHold) {
                        val peakNeg = -(basePeak * rarefRatio).coerceAtMost(0.99f)
                        rarefChunk[cursor++] = peakNeg * sin(PI * ((k + 1).toDouble() / (negHold + 1))).toFloat()
                    }
                    for (env in envs) {
                        for (sens in caseSens) {
                            val detector = ShotDetector().apply {
                                operatingMode = TimerOperatingMode.LIVE_FIRE
                                rangeEnvironment = env
                                sensitivityThreshold = sens
                                armDetection(1_000_000_000L)
                            }
                            val events = mutableListOf<ShotDetectionEvent>()
                            val job = launch { detector.shotEvents.collect { events.add(it) } }
                            try {
                                detector.processChunk(rarefChunk, rarefChunk.size, 1_000_000_000L, rate)
                                assertEquals(
                                    "Asymmetric rarefaction (${rarefRatio}x) shot missed rate=$rate env=$env sens=$sens",
                                    1,
                                    events.size
                                )
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                }

                // B. Precursor-first shots (+0.82/-0.98 and +0.40/-0.55 for SUPPRESSED_22LR)
                val precursorCases = listOf(
                    Triple(0.82f, -0.98f, envs),
                    Triple(0.40f, -0.55f, listOf(RangeEnvironment.SUPPRESSED_22LR))
                )
                for ((prePeak, mainNegPeak, caseEnvs) in precursorCases) {
                    val preChunk = FloatArray(chunkSize)
                    val preLen = maxOf(2, rise)
                    for (k in 0 until preLen) {
                        preChunk[onset + k] = prePeak * (k + 1).toFloat() / preLen.toFloat()
                    }
                    var cursor = onset + preLen
                    for (k in 0 until negHold) {
                        preChunk[cursor++] = mainNegPeak * cos((PI / 2.0) * (k.toDouble() / negHold)).toFloat()
                    }
                    for (env in caseEnvs) {
                        val detector = ShotDetector().apply {
                            operatingMode = TimerOperatingMode.LIVE_FIRE
                            rangeEnvironment = env
                            sensitivityThreshold = if (prePeak < 0.5f) 0.35f else 0.80f
                            armDetection(1_000_000_000L)
                        }
                        val events = mutableListOf<ShotDetectionEvent>()
                        val job = launch { detector.shotEvents.collect { events.add(it) } }
                        try {
                            detector.processChunk(preChunk, preChunk.size, 1_000_000_000L, rate)
                            assertEquals(
                                "Precursor-first ($prePeak/$mainNegPeak) shot missed rate=$rate env=$env",
                                1,
                                events.size
                            )
                        } finally {
                            job.cancel()
                        }
                    }
                }

                // C. Hann ramp 2-3 ms plosives at low sensitivity (0.20f) must still be rejected
                for (durMs in listOf(2, 3)) {
                    val durSec = durMs / 1000.0
                    val plosiveChunk = FloatArray(chunkSize) { i ->
                        if (i < onset) 0f else {
                            val t = (i - onset).toDouble() / rate
                            if (t > durSec) 0f else {
                                val gain = 0.5 * (1.0 - cos(2.0 * PI * t / durSec))
                                (0.90 * gain * (0.55 * sin(2.0 * PI * 500.0 * t) + 0.45 * sin(2.0 * PI * 1200.0 * t))).toFloat()
                            }
                        }
                    }
                    for (env in envs) {
                        val detector = ShotDetector().apply {
                            operatingMode = TimerOperatingMode.LIVE_FIRE
                            rangeEnvironment = env
                            sensitivityThreshold = 0.20f
                            armDetection(1_000_000_000L)
                        }
                        val events = mutableListOf<ShotDetectionEvent>()
                        val job = launch { detector.shotEvents.collect { events.add(it) } }
                        try {
                            detector.processChunk(plosiveChunk, plosiveChunk.size, 1_000_000_000L, rate)
                            assertEquals(
                                "Hann ramp ${durMs}ms plosive false trigger rate=$rate env=$env sens=0.20",
                                0,
                                events.size
                            )
                        } finally {
                            job.cancel()
                        }
                    }
                }
            }
        }

    @Test
    fun c3Suppressed22LrRejectsAmbientBurstsAndWhiteNoisePlosivesWhileDetectingShots() =
        runTest(UnconfinedTestDispatcher()) {
            val rates = listOf(16_000, 44_100, 48_000, 96_000)
            for (rate in rates) {
                val chunkSize = maxOf(1024, rate / 10)
                val onset = (rate * 20L / 1000L).toInt()

                // 1. 3 ms bursts (400 / 1200 / 2200 Hz) inside 1800 / 2500 Hz @ 0.15-0.22f continuous background
                for (bgFreq in listOf(1800.0, 2500.0)) {
                    for (bgAmp in listOf(0.15f, 0.22f)) {
                        for (burstFreq in listOf(400.0, 1200.0, 2200.0)) {
                            val chunk = FloatArray(chunkSize) { i ->
                                val t = i.toDouble() / rate
                                val bg = (bgAmp * sin(2.0 * PI * bgFreq * t)).toFloat()
                                val bt = (i - onset).toDouble() / rate
                                val burst = if (bt in 0.0..0.003) {
                                    (0.50 * sin(2.0 * PI * burstFreq * bt)).toFloat()
                                } else {
                                    0f
                                }
                                (bg + burst).coerceIn(-1.0f, 1.0f)
                            }
                            val detector = ShotDetector().apply {
                                operatingMode = TimerOperatingMode.LIVE_FIRE
                                rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                                sensitivityThreshold = 0.80f
                                armDetection(1_000_000_000L)
                            }
                            val events = mutableListOf<ShotDetectionEvent>()
                            val job = launch { detector.shotEvents.collect { events.add(it) } }
                            try {
                                detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                                assertEquals(
                                    "SUPPRESSED_22LR burst exploit rate=$rate bg=${bgFreq}@$bgAmp burst=$burstFreq",
                                    0,
                                    events.size
                                )
                            } finally {
                                job.cancel()
                            }
                        }
                    }
                }

                // 2. 2-3 ms plosives (300+700 Hz and 500+1200 Hz) in 0.15f white noise
                val rng = Random(42 + rate)
                val whiteNoise = FloatArray(chunkSize) { ((rng.nextFloat() * 2f) - 1f) * 0.15f }
                for (durMs in listOf(2, 3)) {
                    val durSec = durMs / 1000.0
                    for ((f1, f2) in listOf(300.0 to 700.0, 500.0 to 1200.0)) {
                        val chunk = FloatArray(chunkSize) { i ->
                            val bt = (i - onset).toDouble() / rate
                            val plosive = if (bt in 0.0..durSec) {
                                val gain = 0.5 * (1.0 - cos(2.0 * PI * bt / durSec))
                                (0.55 * gain * (0.55 * sin(2.0 * PI * f1 * bt) + 0.45 * sin(2.0 * PI * f2 * bt))).toFloat()
                            } else {
                                0f
                            }
                            (whiteNoise[i] + plosive).coerceIn(-1.0f, 1.0f)
                        }
                        val detector = ShotDetector().apply {
                            operatingMode = TimerOperatingMode.LIVE_FIRE
                            rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                            sensitivityThreshold = 0.80f
                            armDetection(1_000_000_000L)
                        }
                        val events = mutableListOf<ShotDetectionEvent>()
                        val job = launch { detector.shotEvents.collect { events.add(it) } }
                        try {
                            detector.processChunk(chunk, chunk.size, 1_000_000_000L, rate)
                            assertEquals(
                                "SUPPRESSED_22LR white-noise plosive false trigger rate=$rate dur=${durMs}ms f=$f1+$f2",
                                0,
                                events.size
                            )
                        } finally {
                            job.cancel()
                        }
                    }
                }

                // 3. Real 0.40f suppressed .22 LR N-wave inside 0.15-0.22f background noise still triggers
                val rise = ((rate * 12L) / 100_000L).toInt().coerceIn(2, 6)
                val shotBase = nWaveChunk(
                    sampleRate = rate,
                    peakAmplitude = 0.40f,
                    riseSamples = rise,
                    plateauSamples = 0,
                    onsetIndex = onset,
                    chunkSize = chunkSize
                )
                val shotChunk = FloatArray(chunkSize) { i ->
                    val t = i.toDouble() / rate
                    val bg = (0.18 * sin(2.0 * PI * 1800.0 * t)).toFloat()
                    (shotBase[i] + bg).coerceIn(-1.0f, 1.0f)
                }
                val detector = ShotDetector().apply {
                    operatingMode = TimerOperatingMode.LIVE_FIRE
                    rangeEnvironment = RangeEnvironment.SUPPRESSED_22LR
                    sensitivityThreshold = 0.80f
                    armDetection(1_000_000_000L)
                }
                val events = mutableListOf<ShotDetectionEvent>()
                val job = launch { detector.shotEvents.collect { events.add(it) } }
                try {
                    detector.processChunk(shotChunk, shotChunk.size, 1_000_000_000L, rate)
                    assertEquals(
                        "SUPPRESSED_22LR 0.40f N-wave in 0.18f bg missed at rate=$rate",
                        1,
                        events.size
                    )
                } finally {
                    job.cancel()
                }
            }
        }

    @Test
    fun h6PostBlankingShotDetectsImmediatelyAfterBuzzerWithZeroToFiveMsDelay() =
        runTest(UnconfinedTestDispatcher()) {
            val sampleRate = 48_000
            val armNanoTime = 1_000_000_000L
            val blankMs = 150L
            val blankUntilNanoTime = armNanoTime + blankMs * 1_000_000L

            for (delayAfterBlankMs in listOf(0.0, 0.1, 0.2, 1.0, 5.0)) {
                val detector = ShotDetector().apply {
                    operatingMode = TimerOperatingMode.LIVE_FIRE
                    rangeEnvironment = RangeEnvironment.OUTDOOR_FAST
                    sensitivityThreshold = 0.80f
                    armDetection(armNanoTime)
                    pauseDetectionUntil(blankUntilNanoTime)
                }
                val events = mutableListOf<ShotDetectionEvent>()
                val job = launch { detector.shotEvents.collect { events.add(it) } }
                try {
                    // Feed 0.50f 2 kHz buzzer energy across the blanking window
                    val blankSamples = (sampleRate * blankMs / 1000L).toInt()
                    val buzzerChunk = FloatArray(blankSamples) { i ->
                        (0.50 * sin(2.0 * PI * 2000.0 * i / sampleRate)).toFloat()
                    }
                    detector.processChunk(buzzerChunk, buzzerChunk.size, armNanoTime, sampleRate)
                    assertEquals(0, events.size)

                    // Feed 0.90f N-wave at delayAfterBlankMs after blankUntilNanoTime
                    val delaySamples = ((delayAfterBlankMs * sampleRate) / 1000.0).toInt().coerceAtLeast(0)
                    val shotChunk = nWaveChunk(
                        sampleRate = sampleRate,
                        peakAmplitude = 0.90f,
                        riseSamples = 4,
                        plateauSamples = 2,
                        onsetIndex = delaySamples,
                        chunkSize = 1024
                    )
                    detector.processChunk(shotChunk, shotChunk.size, blankUntilNanoTime, sampleRate)
                    assertEquals(
                        "Post-blanking 0.90f N-wave missed at delayAfterBlankMs=$delayAfterBlankMs",
                        1,
                        events.size
                    )
                } finally {
                    job.cancel()
                }
            }
        }
}
