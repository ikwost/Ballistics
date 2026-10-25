package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class ShotDetectionEvent(
    val timestampNanos: Long,
    val peakRms: Float
)

enum class DetectorState {
    ARMED,
    TRANSIENT_EVALUATION,
    LOCKOUT,
    DECAYING
}

/** Identity of one delivered-PCM capture stream; independent of timestamp estimates. */
class PcmCaptureEpoch

/**
 * Advanced Bimodal Time-Domain Digital Signal Processing (DSP) Engine.
 *
 * Implements:
 * 1. Live Fire: Steep-Gradient Wavefront Rise-Time & Hard-Clipping Analysis (N-Wave physics).
 * 2. Dry Fire: Discrete Teager-Kaiser Energy Operator (TKEO) for subtle mechanical transients.
 * 3. Dual-Window Energy Envelopes: Short-Term Energy (STE) vs Long-Term Energy (LTE) dynamic onset ratio.
 * 4. 4-Phase State Machine: ARMED -> TRANSIENT_EVALUATION -> LOCKOUT -> DECAYING.
 * 5. Transient Sharpness Metric (Î¨ / STE) to reject slide racking, cocking, and adjacent bay cross-talk.
 * 6. CFAR Adaptive Auto-Calibration for dynamic environmental noise floor tracking.
 * 7. Microsecond Sub-Sample Nanosecond Presentation Anchoring.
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
        set(value) {
            if (value.isFinite()) field = value
        }
    @Volatile var echoLockoutMs: Int = 100
        set(value) {
            if (value >= 0) field = value
        }
    @Volatile var rangeEnvironment: RangeEnvironment = RangeEnvironment.OUTDOOR_FAST
    @Volatile var operatingMode: TimerOperatingMode = TimerOperatingMode.LIVE_FIRE

    @Volatile private var currentState: DetectorState = DetectorState.ARMED
    @Volatile private var lockoutSamplesRemaining: Long = 0L
    @Volatile private var evalSamplesRemaining: Int = 0
    @Volatile private var dynamicThreshold: Float = 0.01f
    @Volatile private var ambientNoiseFloor: Float = 0.01f
    @Volatile private var lastShotNanoTime: Long = 0L
    @Volatile private var lastPeakMagnitude: Float = 0.0f
    private var rmsEmissionCounter = 0

    // Dual-Window Energy Envelopes
    @Volatile private var shortTermEnergy: Float = 0.0001f
    @Volatile private var longTermEnergy: Float = 0.0001f

    // CFAR Statistical Noise Estimators
    @Volatile private var runningMeanEnergy: Float = 0.0001f
    @Volatile private var runningVarianceEnergy: Float = 0.00001f

    // Transient Evaluation Window State
    @Volatile private var candidateShotNanoTime: Long = 0L
    @Volatile private var candidatePeakMagnitude: Float = 0.0f
    @Volatile private var evalMaxSharpness: Float = 0.0f
    @Volatile private var evalMaxMagnitude: Float = 0.0f
    @Volatile private var evalClippedSampleCount: Int = 0
    @Volatile private var evalHighEnergySampleCount: Int = 0
    @Volatile private var evalIntegratedEnergy: Float = 0.0f
    @Volatile private var evalWindowTotalSamples: Int = 24

    @Volatile private var previousRawSample: Float = 0.0f
    @Volatile private var previousFilteredSample: Float = 0.0f
    @Volatile private var previousSample: Float = 0.0f
    @Volatile private var prePreviousSample: Float = 0.0f

    fun pauseDetectionUntil(nanoTime: Long) {
        blankUntilNanoTime = maxOf(blankUntilNanoTime, nanoTime)
    }

    fun armDetection(minNanoTime: Long) {
        continuityEpoch = null
        hasPreviousSampleTime = false
        minShotNanoTime = minNanoTime
        blankUntilNanoTime = maxOf(blankUntilNanoTime, minNanoTime)
        isArmed = true
        currentState = DetectorState.ARMED
        lockoutSamplesRemaining = 0L
        evalSamplesRemaining = 0
        previousRawSample = 0f
        previousFilteredSample = 0f
        previousSample = 0f
        prePreviousSample = 0f
        shortTermEnergy = 0.0001f
        dynamicThreshold = maxOf(ambientNoiseFloor, 0.05f)
    }

    private val implicitEpoch = PcmCaptureEpoch()
    private var continuityEpoch: PcmCaptureEpoch? = null
    private var continuityRate = 0
    private var nextFramePosition = 0L
    private var previousSampleNanoTime = 0L
    private var hasPreviousSampleTime = false

    /** Same-rate calls represent adjacent delivered PCM, independently of estimated anchors. */
    fun processChunk(samples: FloatArray, count: Int, chunkNanoTime: Long, sampleRate: Int) {
        processChunkInternal(samples, count, chunkNanoTime, sampleRate, null, 0L)
    }

    /** Positions describe delivered PCM, not a guarantee that the hardware never lost frames. */
    fun processChunk(samples: FloatArray, count: Int, chunkNanoTime: Long, sampleRate: Int,
                     epoch: PcmCaptureEpoch, firstFramePosition: Long) {
        processChunkInternal(samples, count, chunkNanoTime, sampleRate, epoch, firstFramePosition)
    }

    private fun processChunkInternal(samples: FloatArray, count: Int, chunkNanoTime: Long,
                                     sampleRate: Int, explicitEpoch: PcmCaptureEpoch?, firstFramePosition: Long) {
        if (count <= 0) return
        require(count <= samples.size && sampleRate > 0)
        require(explicitEpoch == null || (firstFramePosition >= 0L && firstFramePosition <= Long.MAX_VALUE - count))
        val epoch = explicitEpoch ?: implicitEpoch
        if (continuityEpoch !== epoch || continuityRate != sampleRate ||
            (explicitEpoch != null && nextFramePosition != firstFramePosition)) clearSignalHistory()

        var sumSquare = 0.0
        var maxMagnitude = 0.0f
        var peakSampleIndex = 0

        for (i in 0 until count) {
            val sample = samples[i]
            if (!sample.isFinite()) {
                // A malformed PCM chunk is silence, never a candidate impulse. Keep the
                // armed/lockout clocks, but clear filter history so the next valid chunk
                // cannot inherit NaN or an artificial edge from this one.
                if (rmsEmissionCounter++ % 4 == 0) _liveRmsFlow.tryEmit(0f)
                clearSignalHistory()
                continuityEpoch = null
                return
            }
            val mag = abs(sample)
            if (mag > maxMagnitude) {
                maxMagnitude = mag
                peakSampleIndex = i
            }
            sumSquare += (sample * sample)
        }

        val chunkRms = if (count > 0) sqrt(sumSquare / count).toFloat() else 0.0f
        if (rmsEmissionCounter++ % 4 == 0) {
            _liveRmsFlow.tryEmit(chunkRms)
        }

        continuityEpoch = epoch
        continuityRate = sampleRate
        nextFramePosition = if (explicitEpoch != null) firstFramePosition + count else 0L

        if (!isArmed) {
            clearSignalHistory()
            // Update ambient baseline when disarmed
            if (chunkRms < (sensitivityThreshold * 0.5f)) {
                ambientNoiseFloor = (0.99f * ambientNoiseFloor) + (0.01f * chunkRms)
                longTermEnergy = (0.99f * longTermEnergy) + (0.01f * (chunkRms * chunkRms))
            }
            return
        }

        // Synchronize physical elapsed time with lockout state
        val elapsedSinceLastShotNano = chunkNanoTime - lastShotNanoTime
        val lockoutNano = echoLockoutMs * 1_000_000L
        if ((currentState == DetectorState.LOCKOUT || currentState == DetectorState.DECAYING) && elapsedSinceLastShotNano >= lockoutNano) {
            currentState = DetectorState.ARMED
            lockoutSamplesRemaining = 0L
            evalSamplesRemaining = 0
            dynamicThreshold = maxOf(ambientNoiseFloor, 0.01f)
            previousRawSample = 0f
            previousFilteredSample = 0f
            previousSample = 0f
            prePreviousSample = 0f
            shortTermEnergy = 0f
        }

        val decayFactor = when (rangeEnvironment) {
            RangeEnvironment.OUTDOOR_FAST -> 0.9995f
            RangeEnvironment.INDOOR_REVERB -> 0.9998f
            RangeEnvironment.SUPPRESSED_22LR -> 0.9996f
        }

        val lockoutTotalSamples = (echoLockoutMs.toLong() * sampleRate) / 1000L

        for (i in 0 until count) {
            val rawSample = samples[i]
            // Single-pole IIR DC-Blocker / Sub-50Hz Rumble Rejection Filter
            // y[n] = x[n] - x[n-1] + 0.995 * y[n-1]
            val currentSample = (rawSample - previousRawSample + (0.995f * previousFilteredSample)).coerceIn(-1.0f, 1.0f)
            previousRawSample = rawSample
            previousFilteredSample = currentSample

            val currentMag = abs(currentSample)
            val prevMag = abs(previousSample)
            val delta1 = currentMag - prevMag
            val delta2 = currentMag - abs(prePreviousSample)
            val delta = maxOf(delta1, delta2)
            val sampleEnergy = currentSample * currentSample

            // 1. Update Dual-Window Energy Envelopes
            // STE: 1ms window (alpha = 0.90) | LTE: 50ms window (alpha = 0.998)
            shortTermEnergy = (0.10f * sampleEnergy) + (0.90f * shortTermEnergy)
            longTermEnergy = (0.002f * sampleEnergy) + (0.998f * longTermEnergy)

            // 2. CFAR Statistical Noise Calibration
            runningMeanEnergy = (0.995f * runningMeanEnergy) + (0.005f * sampleEnergy)
            val dev = sampleEnergy - runningMeanEnergy
            runningVarianceEnergy = (0.995f * runningVarianceEnergy) + (0.005f * (dev * dev))
            val cfarStdDev = sqrt(max(0.0f, runningVarianceEnergy))
            val cfarTrigger = runningMeanEnergy + (3.0f * sensitivityThreshold * cfarStdDev)

            // 3. Teager-Kaiser Energy Operator (TKEO)
            // Ψ[x[n-1]] = x²[n-1] - (x[n-2] * x[n])
            val tkeo = (previousSample * previousSample) - (prePreviousSample * currentSample)
            val positiveTkeo = max(0f, tkeo)

            // 4. Instantaneous Transient Sharpness Metric
            val sharpness = positiveTkeo / (shortTermEnergy + 1e-6f)

            if (currentState == DetectorState.TRANSIENT_EVALUATION &&
                (candidateShotNanoTime < minShotNanoTime || candidateShotNanoTime < blankUntilNanoTime)) {
                cancelPendingCandidate()
            }
            when (currentState) {
                DetectorState.LOCKOUT -> {
                    lockoutSamplesRemaining--
                    dynamicThreshold *= decayFactor
                    if (lockoutSamplesRemaining <= 0L) {
                        currentState = DetectorState.DECAYING
                    }
                }

                DetectorState.DECAYING -> {
                    dynamicThreshold *= decayFactor
                    val isEnergySettled = shortTermEnergy <= (longTermEnergy * 2.5f) || currentMag <= (ambientNoiseFloor * 2.0f)
                    if (isEnergySettled) {
                        currentState = DetectorState.ARMED
                        dynamicThreshold = maxOf(ambientNoiseFloor, 0.01f)
                    }
                }

                DetectorState.TRANSIENT_EVALUATION -> {
                    evalSamplesRemaining--
                    evalMaxSharpness = max(evalMaxSharpness, sharpness)
                    evalMaxMagnitude = max(evalMaxMagnitude, currentMag)
                    evalIntegratedEnergy += sampleEnergy
                    val clippingRailThreshold = (sensitivityThreshold * 0.95f).coerceIn(0.75f, 0.96f)
                    if (currentMag >= clippingRailThreshold) evalClippedSampleCount++
                    if (currentMag >= 0.45f) evalHighEnergySampleCount++

                    if (evalSamplesRemaining <= 0) {
                        val averageBurstEnergy = evalIntegratedEnergy / maxOf(1, evalWindowTotalSamples)

                        if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
                            val minRequiredMag = sensitivityThreshold.coerceIn(0.70f, 0.98f)
                            val isEnergySufficient = averageBurstEnergy >= (0.18f * sensitivityThreshold).coerceAtLeast(0.10f)
                            val isPulseWideEnough = evalHighEnergySampleCount >= 4
                            val isClippingValid = if (rangeEnvironment == RangeEnvironment.SUPPRESSED_22LR) {
                                evalHighEnergySampleCount >= 5
                            } else {
                                evalClippedSampleCount >= 2
                            }
                            val isSharpnessValid = evalMaxSharpness >= 0.50f

                            if (evalMaxMagnitude >= minRequiredMag && isEnergySufficient && isPulseWideEnough && isClippingValid && isSharpnessValid && evalMaxMagnitude >= dynamicThreshold) {
                                // Valid ballistic live-fire gunshot confirmed!
                                emitConfirmedShot(candidateShotNanoTime, evalMaxMagnitude, lockoutTotalSamples)
                            } else {
                                // Rejected: Finger snap, hand clap, slide racking, or voice
                                currentState = DetectorState.ARMED
                            }
                        } else {
                            // Dry Fire Mode: TKEO Mechanical Click Verification
                            val minDryMag = (0.20f * sensitivityThreshold).coerceAtLeast(0.08f)
                            val isSharpnessValid = evalMaxSharpness >= 0.75f
                            val isNotExplosion = evalClippedSampleCount <= 2

                            if (evalMaxMagnitude >= minDryMag && isSharpnessValid && isNotExplosion && evalMaxMagnitude >= dynamicThreshold) {
                                emitConfirmedShot(candidateShotNanoTime, evalMaxMagnitude, lockoutTotalSamples)
                            } else {
                                currentState = DetectorState.ARMED
                            }
                        }
                    }
                }

                DetectorState.ARMED -> {
                    if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
                        // Live Fire: Hard-Clipping Rail & Steep-Gradient Shockwave Analysis
                        // Gunshot N-wave rises to clipping (>= sensitivityThreshold) in 1-3 samples
                        val gradientRequired = (0.75f * sensitivityThreshold).coerceIn(0.55f, 0.90f)
                        val minTriggerMag = sensitivityThreshold.coerceIn(0.70f, 0.98f)

                        val isClippedImpulse = currentMag >= minTriggerMag && delta >= gradientRequired
                        val isHighEnergyShockwave = currentMag >= minTriggerMag && delta >= (gradientRequired * 0.85f) && shortTermEnergy > (cfarTrigger * 1.5f)

                        if (isClippedImpulse || isHighEnergyShockwave) {
                            val exactShotNanoTime = chunkNanoTime + (i.toLong() * 1_000_000_000L / sampleRate)
                            if (exactShotNanoTime >= minShotNanoTime && exactShotNanoTime >= blankUntilNanoTime) {
                                candidateShotNanoTime = exactShotNanoTime
                                candidatePeakMagnitude = currentMag.coerceAtMost(1.0f)
                                evalMaxMagnitude = candidatePeakMagnitude
                                evalMaxSharpness = sharpness
                                evalClippedSampleCount = if (currentMag >= 0.94f) 1 else 0
                                evalHighEnergySampleCount = if (currentMag >= 0.45f) 1 else 0
                                evalIntegratedEnergy = sampleEnergy
                                evalWindowTotalSamples = (sampleRate * 5 / 10000).coerceIn(12, 32) // ~0.5ms window
                                evalSamplesRemaining = evalWindowTotalSamples - 1
                                currentState = DetectorState.TRANSIENT_EVALUATION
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
                        val dynamicTkeoThreshold = maxOf(tkeoFloor * (2.0f + 2.0f * sensitivityThreshold), 0.006f * sensitivityThreshold)
                        val minDryFireMag = (0.20f * sensitivityThreshold).coerceAtLeast(0.08f)

                        if (tkeo > dynamicTkeoThreshold && currentMag >= minDryFireMag && currentMag > dynamicThreshold) {
                            val exactShotNanoTime = if (i > 0) {
                                chunkNanoTime + ((i - 1).toLong() * 1_000_000_000L / sampleRate)
                            } else if (hasPreviousSampleTime) previousSampleNanoTime else chunkNanoTime

                            if (exactShotNanoTime >= minShotNanoTime && exactShotNanoTime >= blankUntilNanoTime) {
                                candidateShotNanoTime = exactShotNanoTime
                                candidatePeakMagnitude = maxOf(currentMag, sqrt(abs(tkeo)))
                                evalMaxMagnitude = candidatePeakMagnitude
                                evalMaxSharpness = sharpness
                                val clippingRailThreshold = (sensitivityThreshold * 0.95f).coerceIn(0.75f, 0.96f)
                                evalClippedSampleCount = if (currentMag >= clippingRailThreshold) 1 else 0
                                evalHighEnergySampleCount = if (currentMag >= 0.45f) 1 else 0
                                evalIntegratedEnergy = sampleEnergy
                                evalWindowTotalSamples = (sampleRate * 3 / 10000).coerceIn(8, 20) // ~0.3ms window
                                evalSamplesRemaining = evalWindowTotalSamples - 1
                                currentState = DetectorState.TRANSIENT_EVALUATION
                            }
                        } else {
                            // Continuous Adaptive Exponential Moving Average (EMA) of ambient noise
                            ambientNoiseFloor = (0.995f * ambientNoiseFloor) + (0.005f * maxOf(0f, tkeo))
                        }
                    }
                }
            }

            prePreviousSample = previousSample
            previousSample = currentSample
        }
        // Retain the actual prior sample time across estimated anchor corrections.
        previousSampleNanoTime = chunkNanoTime + ((count - 1).toLong() * 1_000_000_000L / sampleRate)
        hasPreviousSampleTime = true
    }

    private fun cancelPendingCandidate() {
        if (currentState == DetectorState.TRANSIENT_EVALUATION) currentState = DetectorState.ARMED
        evalSamplesRemaining = 0
        candidateShotNanoTime = 0L
        candidatePeakMagnitude = 0f
        evalMaxSharpness = 0f
        evalMaxMagnitude = 0f
        evalIntegratedEnergy = 0f
        evalClippedSampleCount = 0
        evalHighEnergySampleCount = 0
    }

    private fun clearSignalHistory() {
        previousRawSample = 0f
        previousFilteredSample = 0f
        previousSample = 0f
        prePreviousSample = 0f
        hasPreviousSampleTime = false
        shortTermEnergy = 0.0001f
        cancelPendingCandidate()
    }

    private fun emitConfirmedShot(shotNanoTime: Long, peakMagnitude: Float, lockoutTotalSamples: Long) {
        if (!isArmed || shotNanoTime < minShotNanoTime || shotNanoTime < blankUntilNanoTime) {
            cancelPendingCandidate()
            return
        }
        lastShotNanoTime = shotNanoTime
        lastPeakMagnitude = peakMagnitude
        _shotEvents.tryEmit(ShotDetectionEvent(shotNanoTime, peakMagnitude))

        currentState = DetectorState.LOCKOUT
        lockoutSamplesRemaining = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
            lockoutTotalSamples
        } else {
            (lockoutTotalSamples / 2).coerceAtLeast(1L)
        }
        dynamicThreshold = 1.0f // Reset dynamic threshold to maximum to swallow echoes
        ambientNoiseFloor = if (operatingMode == TimerOperatingMode.LIVE_FIRE) 0.01f else peakMagnitude
    }

    fun reset() {
        continuityEpoch = null
        hasPreviousSampleTime = false
        isArmed = false
        minShotNanoTime = 0L
        blankUntilNanoTime = 0L
        lastShotNanoTime = 0L
        lastPeakMagnitude = 0.0f
        dynamicThreshold = 0.01f
        ambientNoiseFloor = 0.01f
        shortTermEnergy = 0.0001f
        longTermEnergy = 0.0001f
        runningMeanEnergy = 0.0001f
        runningVarianceEnergy = 0.00001f
        currentState = DetectorState.ARMED
        lockoutSamplesRemaining = 0L
        evalSamplesRemaining = 0
        evalClippedSampleCount = 0
        evalHighEnergySampleCount = 0
        evalIntegratedEnergy = 0.0f
        evalWindowTotalSamples = 24
        previousRawSample = 0.0f
        previousFilteredSample = 0.0f
        previousSample = 0.0f
        prePreviousSample = 0.0f
    }
}
