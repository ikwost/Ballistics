package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShotDetectorContinuityTest {
    private val base = 1_000_000_000L
    private fun dry() = ShotDetector().apply {
        operatingMode = TimerOperatingMode.DRY_FIRE
        armDetection(base)
    }

    private fun nWaveSample(k: Int): Float = when {
        k < 0 -> 0f
        k < 12 -> kotlin.math.cos((kotlin.math.PI / 2.0) * (k.toDouble() / 12.0)).toFloat()
        k < 32 -> (-0.65 * kotlin.math.sin(kotlin.math.PI * ((k - 12 + 1).toDouble() / 21.0))).toFloat()
        else -> 0f
    }
    private fun first() = FloatArray(256).also { it[255] = .35f }
    private fun second() = FloatArray(256) { i ->
        if (i <= 20) { if (i % 2 == 0) -.35f else .35f } else 0f
    }
    private fun boundary(rate: Int = 48000, shift: Long = 100L,
                         frame: Long = 256L, newEpoch: Boolean = false,
                         secondRate: Int = rate, breakBefore: ((ShotDetector) -> Unit)? = null,
                         implicit: Boolean = false, switchMode: Boolean = false, emptyBetween: Boolean = false, invalidBetween: Boolean = false, invalidPcmBetween: Boolean = false, toImplicit: Boolean = false) = runTest(UnconfinedTestDispatcher()) {
        val detector = dry(); val epoch = PcmCaptureEpoch()
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            if (implicit) detector.processChunk(first(), 256, base, rate)
            else detector.processChunk(first(), 256, base, rate, epoch, 0L)
            if (emptyBetween) detector.processChunk(FloatArray(0), 0, base, 16000, PcmCaptureEpoch(), 900L)
            if (invalidBetween) {
                assertThrows(IllegalArgumentException::class.java) {
                    detector.processChunk(first(), 256, base, rate, epoch, Long.MAX_VALUE)
                }
                assertThrows(IllegalArgumentException::class.java) {
                    detector.processChunk(first(), 256, base, rate, epoch, -1L)
                }
            }
            if (invalidPcmBetween) detector.processChunk(floatArrayOf(Float.NaN), 1,
                base + 6_000_000L, rate, epoch, 256L)
            breakBefore?.invoke(detector)
            val nextStart = base + 256L * 1_000_000_000L / rate + shift
            if ((implicit && !switchMode) || toImplicit) detector.processChunk(second(), 256, nextStart, secondRate)
            else detector.processChunk(second(), 256, nextStart, secondRate,
                if (newEpoch) PcmCaptureEpoch() else epoch, if (invalidPcmBetween) frame + 1L else frame)
            val broken = newEpoch || frame != 256L || secondRate != rate || breakBefore != null || switchMode || invalidPcmBetween || toImplicit
            assertEquals(1, events.size)
            assertEquals(if (broken) nextStart else base + 255L * 1_000_000_000L / rate,
                events.single().timestampNanos)
        } finally { job.cancel() }
    }
    @Test fun adjacentFramesKeepStoredTimeAcrossSmallAnchorCorrection() = boundary()
    @Test fun adjacentFramesKeepStoredTimeAcrossLargeAnchorCorrection() = boundary(shift = 10_000_000L)
    @Test fun forwardGapClearsPreviousSample() = boundary(frame = 9600L)
    @Test fun overlapClearsPreviousSample() = boundary(frame = 128L)
    @Test fun newEpochClearsPreviousSample() = boundary(newEpoch = true)
    @Test fun rateChangeClearsPreviousSample() = boundary(secondRate = 44100)
    @Test fun rearmClearsPreviousSample() = boundary(breakBefore = { it.armDetection(base) })
    @Test fun resetClearsPreviousSample() = boundary(breakBefore = { it.reset(); it.armDetection(base) })
    @Test fun invalidPcmClearsPreviousSample() = boundary(invalidPcmBetween = true)
    @Test fun implicitCallsMeanAdjacentDeliveredPcm() = boundary(implicit = true)
    @Test fun switchingFromImplicitToExplicitClearsPreviousSample() = boundary(implicit = true, switchMode = true)
    @Test fun switchingFromExplicitToImplicitClearsPreviousSample() = boundary(toImplicit = true)
    @Test fun exactPreviousTimeAt16k() = boundary(rate = 16000)
    @Test fun exactPreviousTimeAt44100() = boundary(rate = 44100)
    @Test fun exactPreviousTimeAt48k() = boundary(rate = 48000)

    @Test fun discontinuityCancelsPendingCandidate() = runTest(UnconfinedTestDispatcher()) {
        val detector = ShotDetector().apply { armDetection(base) }
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val epoch = PcmCaptureEpoch()
            val onset = FloatArray(256) { if (it < 240) 0f else nWaveSample(it - 240) }
            detector.processChunk(onset, 256, base, 48000, epoch, 0L)
            assertTrue(events.isEmpty())
            // Decaying continuation can confirm the old burst, but has no fresh onset.
            val continuation = FloatArray(256) { if (it < 32) .5f else 0f }
            detector.processChunk(continuation, 256, base + 10_000_000L, 48000, epoch, 480L)
            assertTrue(events.isEmpty())
        } finally { job.cancel() }
    }

    @Test fun discontinuityDoesNotBypassEchoLockout() = runTest(UnconfinedTestDispatcher()) {
        val detector = ShotDetector().apply { armDetection(base); echoLockoutMs = 100 }
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            val shot = FloatArray(256) { nWaveSample(it) }
            detector.processChunk(shot, 256, base, 48000, PcmCaptureEpoch(), 0L)
            assertEquals(1, events.size)
            detector.processChunk(shot, 256, base + 10_000_000L, 48000, PcmCaptureEpoch(), 0L)
            assertEquals(1, events.size)
        } finally { job.cancel() }
    }

    @Test fun emptyChunkDoesNotChangeContinuity() = boundary(emptyBetween = true)
    @Test fun invalidFramePositionsRejectWithoutPoisoningContinuity() = boundary(invalidBetween = true)
    @Test fun disarmedPcmCannotRetainPreviousTime() = runTest(UnconfinedTestDispatcher()) {
        val detector = dry(); val epoch = PcmCaptureEpoch()
        val events = mutableListOf<ShotDetectionEvent>()
        val job = launch { detector.shotEvents.collect { events += it } }
        try {
            detector.processChunk(first(), 256, base, 48000, epoch, 0L)
            detector.isArmed = false
            detector.processChunk(FloatArray(64), 64, base + 6_000_000L, 48000, epoch, 256L)
            detector.isArmed = true
            val nextStart = base + 10_000_000L
            detector.processChunk(second(), 256, nextStart, 48000, epoch, 320L)
            assertEquals(1, events.size)
            assertEquals(nextStart, events.single().timestampNanos)
        } finally { job.cancel() }
    }

}
