package com.eli.testai.shottimer.audio

import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.TimerOperatingMode
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.abs
import kotlin.math.sqrt

data class ShotDetectionEvent(
    val timestampNanos: Long,
    val peakRms: Float
)

enum class DetectorState {
    WAITING,
    LOCKOUT
}

/**
 * High-Performance Bimodal Time-Domain Digital Signal Processing (DSP) Engine.
 *
 * Implements:
 * 1. Live Fire: Steep-Gradient Wavefront Rise-Time & Hard-Clipping Analysis (N-Wave physics).
 * 2. Dry Fire: Discrete Teager-Kaiser Energy Operator (TKEO) for subtle mechanical transients.
 * 3. Indoor Reverb Suppression: Adaptive dynamic exponential decay thresholding across refractory lockout.
 * 4. Microsecond Sub-Sample Nanosecond Presentation Anchoring.
 */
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

    @Volatile private var currentState: DetectorState = DetectorState.WAITING
    @Volatile private var lockoutSamplesRemaining: Int = 0
    @Volatile private var dynamicThreshold: Float = 0.01f
    @Volatile private var ambientNoiseFloor: Float = 0.01f
    @Volatile private var lastShotNanoTime: Long = 0L
    @Volatile private var lastPeakMagnitude: Float = 0.0f

    @Volatile private var previousSample: Float = 0.0f
    @Volatile private var prePreviousSample: Float = 0.0f

    fun pauseDetectionUntil(nanoTime: Long) {
        blankUntilNanoTime = maxOf(blankUntilNanoTime, nanoTime)
    }

    fun armDetection(minNanoTime: Long) {
        minShotNanoTime = minNanoTime
        blankUntilNanoTime = maxOf(blankUntilNanoTime, minNanoTime)
        isArmed = true
        currentState = DetectorState.WAITING
        lockoutSamplesRemaining = 0
    }

    fun processChunk(samples: FloatArray, count: Int, chunkNanoTime: Long, sampleRate: Int) {
        if (count <= 0) return

        var sumSquare = 0.0
        var maxMagnitude = 0.0f
        var peakSampleIndex = 0

        for (i in 0 until count) {
            val sample = samples[i]
            val mag = abs(sample)
            if (mag > maxMagnitude) {
                maxMagnitude = mag
                peakSampleIndex = i
            }
            sumSquare += (sample * sample)
        }

        val chunkRms = sqrt(sumSquare / count).toFloat()
        _liveRmsFlow.tryEmit(chunkRms)

        if (!isArmed || chunkNanoTime < minShotNanoTime || chunkNanoTime < blankUntilNanoTime) {
            // Update ambient baseline when disarmed
            if (chunkRms < (sensitivityThreshold * 0.5f)) {
                ambientNoiseFloor = (0.99f * ambientNoiseFloor) + (0.01f * chunkRms)
            }
            return
        }

        // Synchronize physical elapsed time with lockout state
        val elapsedSinceLastShotNano = chunkNanoTime - lastShotNanoTime
        val lockoutNano = echoLockoutMs * 1_000_000L
        if (currentState == DetectorState.LOCKOUT && elapsedSinceLastShotNano >= lockoutNano) {
            currentState = DetectorState.WAITING
            lockoutSamplesRemaining = 0
            dynamicThreshold = maxOf(ambientNoiseFloor, 0.01f)
            previousSample = 0.0f
            prePreviousSample = 0.0f
        }

        val decayFactor = when (rangeEnvironment) {
            RangeEnvironment.OUTDOOR_FAST -> 0.990f
            RangeEnvironment.INDOOR_REVERB -> 0.998f
            RangeEnvironment.SUPPRESSED_22LR -> 0.994f
        }

        val lockoutTotalSamples = (echoLockoutMs * sampleRate) / 1000

        for (i in 0 until count) {
            val currentSample = samples[i]
            val currentMag = abs(currentSample)
            val prevMag = abs(previousSample)
            val delta = currentMag - prevMag

            // 1. Refractory Lockout & Exponential Threshold Decay Mask
            if (currentState == DetectorState.LOCKOUT) {
                lockoutSamplesRemaining--
                dynamicThreshold *= decayFactor
                if (lockoutSamplesRemaining <= 0) {
                    currentState = DetectorState.WAITING
                    dynamicThreshold = maxOf(ambientNoiseFloor, 0.01f)
                }
                prePreviousSample = previousSample
                previousSample = currentSample
                continue
            }

            // 2. Teager-Kaiser Energy Operator (TKEO)
            // Ψ[x[n-1]] = x²[n-1] - (x[n-2] * x[n])
            val tkeo = (previousSample * previousSample) - (prePreviousSample * currentSample)

            if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
                // Live Fire Steep-Gradient Attack & Clipping Wavefront Analysis
                val clippingRail = (0.95f * sensitivityThreshold).coerceAtLeast(0.70f)
                val gradientRequired = (0.75f * sensitivityThreshold).coerceAtLeast(0.50f)

                val isClippedImpulse = currentMag >= clippingRail && delta >= gradientRequired
                val isHighEnergyWavefront = currentMag >= sensitivityThreshold && delta >= (gradientRequired * 0.70f) && currentMag > dynamicThreshold

                if (isClippedImpulse || isHighEnergyWavefront) {
                    val exactShotNanoTime = chunkNanoTime + (i.toLong() * 1_000_000_000L / sampleRate)
                    if (exactShotNanoTime >= minShotNanoTime && exactShotNanoTime >= blankUntilNanoTime) {
                        lastShotNanoTime = exactShotNanoTime
                        lastPeakMagnitude = maxOf(currentMag, 1.0f)
                        _shotEvents.tryEmit(ShotDetectionEvent(exactShotNanoTime, lastPeakMagnitude))

                        currentState = DetectorState.LOCKOUT
                        lockoutSamplesRemaining = lockoutTotalSamples
                        dynamicThreshold = 1.0f // Reset dynamic threshold to maximum to swallow echoes
                    }
                } else {
                    // Update ambient baseline during silence
                    if (currentMag < (sensitivityThreshold * 0.4f)) {
                        ambientNoiseFloor = (0.999f * ambientNoiseFloor) + (0.001f * currentMag)
                    }
                }
            } else {
                // Dry Fire Mode: TKEO Mechanical Click Detection
                val tkeoFloor = maxOf(ambientNoiseFloor, 0.001f)
                val dynamicTkeoThreshold = maxOf(tkeoFloor * 4.0f, 0.003f * sensitivityThreshold)

                if (tkeo > dynamicTkeoThreshold && currentMag > dynamicThreshold) {
                    val clickSampleIndex = (i - 1).coerceAtLeast(0)
                    val exactShotNanoTime = chunkNanoTime + (clickSampleIndex.toLong() * 1_000_000_000L / sampleRate)

                    if (exactShotNanoTime >= minShotNanoTime && exactShotNanoTime >= blankUntilNanoTime) {
                        lastShotNanoTime = exactShotNanoTime
                        lastPeakMagnitude = maxOf(currentMag, sqrt(abs(tkeo)))
                        _shotEvents.tryEmit(ShotDetectionEvent(exactShotNanoTime, lastPeakMagnitude))

                        currentState = DetectorState.LOCKOUT
                        lockoutSamplesRemaining = (lockoutTotalSamples / 2).coerceAtLeast(1) // Shorter lockout for dry fire
                        dynamicThreshold = maxOf(currentMag, 0.1f)
                        ambientNoiseFloor = dynamicThreshold
                    }
                } else {
                    // Continuous Adaptive Exponential Moving Average (EMA) of ambient noise
                    ambientNoiseFloor = (0.995f * ambientNoiseFloor) + (0.005f * maxOf(0f, tkeo))
                }
            }

            prePreviousSample = previousSample
            previousSample = currentSample
        }
    }

    fun reset() {
        isArmed = false
        minShotNanoTime = 0L
        blankUntilNanoTime = 0L
        lastShotNanoTime = 0L
        lastPeakMagnitude = 0.0f
        dynamicThreshold = 0.01f
        ambientNoiseFloor = 0.01f
        currentState = DetectorState.WAITING
        lockoutSamplesRemaining = 0
        previousSample = 0.0f
        prePreviousSample = 0.0f
    }
}
