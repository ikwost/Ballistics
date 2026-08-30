package com.eli.testai.shottimer.audio

import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.TimerOperatingMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

data class ShotDetectionEvent(
    val timestampNanos: Long,
    val peakRms: Float
)

class ShotDetector {
    private val _shotEvents = MutableSharedFlow<ShotDetectionEvent>(extraBufferCapacity = 64)
    val shotEvents: SharedFlow<ShotDetectionEvent> = _shotEvents.asSharedFlow()

    @Volatile var isArmed: Boolean = false
    @Volatile var minShotNanoTime: Long = 0L
    @Volatile var blankUntilNanoTime: Long = 0L
    @Volatile var sensitivityThreshold: Float = 0.80f
    @Volatile var echoLockoutMs: Int = 100
    @Volatile var rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST
    @Volatile var operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE

    private var lastDcSample = 0.0
    private var lastDcOutput = 0.0
    private var noiseFloorRms = 0.01
    private var lastShotNanoTime = 0L
    private var lastPeakRms = 0.0f

    fun pauseDetectionUntil(nanoTime: Long) {
        blankUntilNanoTime = maxOf(blankUntilNanoTime, nanoTime)
    }

    fun processChunk(samples: ShortArray, count: Int, chunkNanoTime: Long, sampleRate: Int) {
        if (!isArmed || count == 0 || chunkNanoTime < minShotNanoTime || chunkNanoTime < blankUntilNanoTime) return

        var sumSquare = 0.0
        var maxSlope = 0.0

        for (i in 0 until count) {
            val raw = samples[i] / 32768.0
            // 50Hz DC Blocker: y[n] = x[n] - x[n-1] + 0.995 * y[n-1]
            val filtered = raw - lastDcSample + 0.995 * lastDcOutput
            lastDcSample = raw
            lastDcOutput = filtered

            sumSquare += filtered * filtered
            if (i > 0) {
                val slope = abs(filtered - (samples[i - 1] / 32768.0))
                if (slope > maxSlope) maxSlope = slope
            }
        }

        val chunkRms = sqrt(sumSquare / count).toFloat()

        // Continuous Dynamic Noise Floor Tracking (CNFT)
        noiseFloorRms = 0.999 * noiseFloorRms + 0.001 * chunkRms

        val elapsedSinceLastShotMs = (chunkNanoTime - lastShotNanoTime) / 1_000_000L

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

        val requiredThreshold = maxOf(dynamicDecayThreshold, (noiseFloorRms * 4.0).toFloat())

        // Detection condition: RMS threshold + steep rise-time slope (>0.12 for live fire, >0.03 for dry fire)
        val isTransientSlopeValid = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
            maxSlope >= 0.12f
        } else {
            maxSlope >= 0.03f // Dry fire striker/hammer click
        }

        if (elapsedSinceLastShotMs >= echoLockoutMs && chunkRms >= requiredThreshold && isTransientSlopeValid) {
            lastShotNanoTime = chunkNanoTime
            lastPeakRms = chunkRms
            _shotEvents.tryEmit(ShotDetectionEvent(chunkNanoTime, chunkRms))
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
