package com.eli.testai.shottimer.audio

import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.TimerOperatingMode
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

data class ShotDetectionEvent(
    val timestampNanos: Long,
    val peakRms: Float
)

class ShotDetector {
    private val _shotEvents = MutableSharedFlow<ShotDetectionEvent>(
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val shotEvents: SharedFlow<ShotDetectionEvent> = _shotEvents

    private val _liveRmsFlow = MutableSharedFlow<Float>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val liveRmsFlow: SharedFlow<Float> = _liveRmsFlow

    @Volatile var isArmed: Boolean = false
    @Volatile var minShotNanoTime: Long = 0L
    @Volatile var blankUntilNanoTime: Long = 0L
    @Volatile var sensitivityThreshold: Float = 0.80f
    @Volatile var echoLockoutMs: Int = 100
    @Volatile var rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST
    @Volatile var operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE

    @Volatile private var lastDcSample = 0.0
    @Volatile private var lastDcOutput = 0.0
    @Volatile private var noiseFloorRms = 0.01
    @Volatile private var lastShotNanoTime = 0L
    @Volatile private var lastPeakRms = 0.0f

    fun pauseDetectionUntil(nanoTime: Long) {
        blankUntilNanoTime = maxOf(blankUntilNanoTime, nanoTime)
    }

    fun armDetection(minNanoTime: Long) {
        minShotNanoTime = minNanoTime
        blankUntilNanoTime = maxOf(blankUntilNanoTime, minNanoTime)
        isArmed = true
    }

    fun processChunk(samples: ShortArray, count: Int, chunkNanoTime: Long, sampleRate: Int) {
        if (count == 0) return

        var sumSquare = 0.0
        var maxSlope = 0.0
        var peakSampleIndex = 0
        var maxSampleMagnitude = 0.0
        var hasHardClipping = false

        for (i in 0 until count) {
            val raw = samples[i] / 32768.0
            val absRaw = abs(raw)
            if (absRaw > maxSampleMagnitude) {
                maxSampleMagnitude = absRaw
                peakSampleIndex = i
            }
            if (abs(samples[i].toInt()) >= 31000) {
                hasHardClipping = true
            }

            // 50Hz DC Blocker: y[n] = x[n] - x[n-1] + 0.995 * y[n-1]
            val filtered = raw - lastDcSample + 0.995 * lastDcOutput
            sumSquare += filtered * filtered

            val slope = abs(filtered - lastDcOutput)
            if (slope > maxSlope) {
                maxSlope = slope
            }

            lastDcSample = raw
            lastDcOutput = filtered
        }

        val chunkRms = sqrt(sumSquare / count).toFloat()

        // Expose live RMS for VU calibration meter (even when disarmed)
        _liveRmsFlow.tryEmit(chunkRms)

        if (!isArmed || chunkNanoTime < minShotNanoTime || chunkNanoTime < blankUntilNanoTime) {
            return
        }

        // Continuous Dynamic Noise Floor Tracking (Gated so gunshots never elevate baseline)
        if (chunkRms < (sensitivityThreshold * 0.5f)) {
            noiseFloorRms = 0.999 * noiseFloorRms + 0.001 * chunkRms
        }

        // Sub-sample nanosecond mapping: map peak sample index k to exact time
        val exactShotNanoTime = chunkNanoTime + (peakSampleIndex.toLong() * 1_000_000_000L / sampleRate)
        val elapsedSinceLastShotNano = exactShotNanoTime - lastShotNanoTime
        val elapsedSinceLastShotMs = elapsedSinceLastShotNano / 1_000_000L

        // Adaptive Exponential Decay Threshold
        val decayTau = when (rangeEnvironment) {
            RangeEnvironment.OUTDOOR_FAST -> 35.0
            RangeEnvironment.INDOOR_REVERB -> 75.0
            RangeEnvironment.SUPPRESSED_22LR -> 45.0
        }
        val dynamicDecayThreshold = if (lastPeakRms > sensitivityThreshold && elapsedSinceLastShotMs < echoLockoutMs * 2) {
            val delta = lastPeakRms - sensitivityThreshold
            sensitivityThreshold + (delta * exp(-elapsedSinceLastShotMs / decayTau)).toFloat()
        } else {
            sensitivityThreshold
        }

        val noiseFloorLimit = (noiseFloorRms * 4.0).toFloat().coerceAtMost(sensitivityThreshold * 1.2f)
        val requiredThreshold = maxOf(dynamicDecayThreshold, noiseFloorLimit)

        // Detection condition: RMS threshold or hard clipping rail + steep rise-time slope
        val isTransientSlopeValid = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
            maxSlope >= 0.12f || (hasHardClipping && maxSlope >= 0.08f)
        } else {
            maxSlope >= 0.03f // Dry fire striker/hammer click
        }

        val isEnergySufficient = chunkRms >= requiredThreshold || (hasHardClipping && chunkRms >= (requiredThreshold * 0.75f))

        if (elapsedSinceLastShotMs >= echoLockoutMs && isEnergySufficient && isTransientSlopeValid) {
            lastShotNanoTime = exactShotNanoTime
            lastPeakRms = maxOf(chunkRms, maxSampleMagnitude.toFloat())
            _shotEvents.tryEmit(ShotDetectionEvent(exactShotNanoTime, lastPeakRms))
        }
    }

    fun reset() {
        isArmed = false
        minShotNanoTime = 0L
        blankUntilNanoTime = 0L
        lastShotNanoTime = 0L
        lastPeakRms = 0.0f
        lastDcSample = 0.0
        lastDcOutput = 0.0
        noiseFloorRms = 0.01
    }
}
