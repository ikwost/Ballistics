package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.math.exp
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
 * 5. Transient Sharpness Metric (TKEO / STE) to reject slide racking, cocking, and adjacent bay cross-talk.
 * 6. CFAR Adaptive Auto-Calibration for dynamic environmental noise floor tracking.
 * 7. Microsecond Sub-Sample Nanosecond Presentation Anchoring.
 */
class ShotDetector {
    private val stateLock = DspReentrantLock()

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

    @Volatile internal var currentState: DetectorState = DetectorState.ARMED
    @Volatile private var lockoutSamplesRemaining: Long = 0L
    @Volatile internal var evalSamplesRemaining: Int = 0
    @Volatile internal var dynamicThreshold: Float = 0.01f
    @Volatile internal var ambientAmplitudeFloor: Float = 0.01f
    @Volatile internal var ambientTkeoFloor: Float = 0.0001f
    @Volatile internal var isAmbientFloorFrozen: Boolean = false
    @Volatile private var lastShotNanoTime: Long = 0L
    @Volatile private var lastPeakMagnitude: Float = 0.0f
    private var rmsEmissionCounter = 0

    // Dual-Window Energy Envelopes
    @Volatile private var shortTermEnergy: Float = 0.0001f
    @Volatile private var longTermEnergy: Float = 0.0001f

    // Pre-onset and rejected-transient suppression envelopes
    @Volatile internal var preOnsetPeak: Float = 0.0f
    @Volatile internal var rejectedTransientEnvelope: Float = 0.0f

    // CFAR Statistical Noise Estimators (Live Fire ARMED non-blanked samples only)
    @Volatile private var runningMeanEnergy: Float = 0.0001f
    @Volatile private var runningVarianceEnergy: Float = 0.00001f

    // Decaying Envelope Tracking
    private var decayStartNanoTime: Long = 0L
    private var decaySettledSamples: Int = 0
    private var decaySamplesElapsed: Long = 0L

    // Transient Evaluation Window State
    @Volatile internal var candidateShotNanoTime: Long = 0L
    @Volatile internal var candidatePeakMagnitude: Float = 0.0f
    @Volatile internal var evalMaxSharpness: Float = 0.0f
    @Volatile internal var evalMaxMagnitude: Float = 0.0f
    @Volatile internal var evalFirstSign: Int = 1
    @Volatile internal var evalSameSignPeak: Float = 0.0f
    @Volatile internal var evalOppositeSignPeak: Float = 0.0f
    @Volatile internal var evalActiveSampleCount: Int = 0
    @Volatile internal var evalDiffLEnergySum: Float = 0.0f
    @Volatile internal var evalEarlyMaxMag: Float = 0.0f
    @Volatile internal var evalEarlyEnergySum: Float = 0.0f
    @Volatile internal var evalEarlyBodyDiffLEnergySum: Float = 0.0f
    @Volatile internal var evalEarlyBodyEnergySum: Float = 0.0f
    @Volatile internal var evalLateMaxMag: Float = 0.0f
    @Volatile internal var evalLateEnergySum: Float = 0.0f
    @Volatile internal var evalSampleIdx: Int = 0
    @Volatile internal var evalHighEnergySampleCount: Int = 0
    @Volatile internal var evalConsecutivePosPlateau: Int = 0
    @Volatile internal var evalConsecutiveNegPlateau: Int = 0
    @Volatile internal var evalMaxSameSignPlateauRun: Int = 0
    @Volatile internal var evalZeroCrossingCount: Int = 0
    @Volatile internal var evalEarlyZeroCrossingCount: Int = 0
    @Volatile internal var evalSignificantHalfCycles: Int = 0
    @Volatile internal var evalCurrentHalfCyclePeak: Float = 0.0f
    @Volatile internal var evalExplosionSampleCount: Int = 0
    @Volatile internal var evalIntegratedEnergy: Float = 0.0f
    @Volatile internal var evalWindowTotalSamples: Int = 96
    @Volatile internal var evalPreOnsetPeak: Float = 0.0f

    // Preallocated zero-alloc window buffers for exact post-hoc distribution checks (16-96 kHz 2ms <= 192)
    internal val evalWindowMags = FloatArray(192)
    internal val evalHalfCyclePeaks = FloatArray(194)
    @Volatile internal var evalHalfCycleCount: Int = 0

    @Volatile private var previousRawSample: Float = 0.0f
    @Volatile private var previousFilteredSample: Float = 0.0f
    @Volatile private var previousSample: Float = 0.0f
    @Volatile private var prePreviousSample: Float = 0.0f

    // Preallocated zero-alloc circular history for ~0.25 ms rise-time lookback
    private val magHistory = FloatArray(25)
    private var magHistoryIndex: Int = 0
    private var magHistoryCount: Int = 0

    // Separate pre-onset history that ignores samples during blanking/calibration freeze
    private val preOnsetMagHistory = FloatArray(25)
    private var preOnsetMagHistoryIndex: Int = 0
    private var preOnsetMagHistoryCount: Int = 0

    // Preallocated zero-alloc circular history for sample-rate-invariant multi-lag TKEO
    private val filteredHistory = FloatArray(33)
    private var filteredHistoryIndex: Int = 0
    private var filteredHistoryCount: Int = 0

    // Sample-rate-invariant DSP coefficients (recomputed only when sampleRate changes)
    internal var cachedSampleRate: Int = 0
    private var cachedDcAlpha: Float = 0.9979f
    private var cachedSteAlpha: Float = 0.9011f
    private var cachedLteAlpha: Float = 0.99958f
    private var cachedCfarAlpha: Float = 0.9958f
    internal var cachedLiveAmbAlpha: Float = 0.9990f
    internal var cachedDryTkeoAlpha: Float = 0.9958f
    private var cachedDecayAlphaOutdoor: Float = 0.99948f
    private var cachedDecayAlphaIndoor: Float = 0.99979f
    private var cachedDecayAlphaSuppressed: Float = 0.99958f
    private var cachedPreOnsetDecayAlpha: Float = 0.9948f
    private var cachedRejectedDecayAlpha: Float = 0.9965f
    private var cachedLookbackSamples: Int = 12
    private var cachedTkeoLag: Int = 4
    internal var cachedHfDiffLag: Int = 6
    internal var cachedLiveEvalSamples: Int = 96
    internal var cachedLiveEarlySamples: Int = 31
    internal var cachedLiveLateStartIdx: Int = 48
    internal var cachedDryEvalSamples: Int = 14
    internal var cachedMinHighEnergySamples: Int = 3
    internal var cachedMinClippedSamples: Int = 2
    internal var cachedMinActiveBipolarSamples: Int = 6
    internal var cachedMinPlateauRunSamples: Int = 12
    internal var cachedQuietValleySamples: Int = 10
    internal var cachedMinEffectiveWidth: Float = 3.12f
    private var cachedIndoorSettleSamples: Int = 384
    private var cachedDefaultSettleSamples: Int = 144

    private fun updateSampleRateConstantsIfNeeded(sampleRate: Int) {
        if (cachedSampleRate == sampleRate) return
        cachedSampleRate = sampleRate
        val fs = sampleRate.toDouble()
        cachedDcAlpha = exp(-1.0 / (0.010 * fs)).toFloat()
        cachedSteAlpha = exp(-1.0 / (0.0002 * fs)).toFloat()
        cachedLteAlpha = exp(-1.0 / (0.050 * fs)).toFloat()
        cachedCfarAlpha = exp(-1.0 / (0.005 * fs)).toFloat()
        cachedLiveAmbAlpha = exp(-1.0 / (0.020 * fs)).toFloat()
        cachedDryTkeoAlpha = exp(-1.0 / (0.005 * fs)).toFloat()
        cachedDecayAlphaOutdoor = exp(-1.0 / (0.040 * fs)).toFloat()
        cachedDecayAlphaIndoor = exp(-1.0 / (0.100 * fs)).toFloat()
        cachedDecayAlphaSuppressed = exp(-1.0 / (0.050 * fs)).toFloat()
        cachedPreOnsetDecayAlpha = exp(-1.0 / (0.004 * fs)).toFloat()
        cachedRejectedDecayAlpha = exp(-1.0 / (0.005 * fs)).toFloat()
        cachedLookbackSamples = ((sampleRate * 25L) / 100_000L).toInt().coerceIn(4, 24)
        cachedTkeoLag = ((sampleRate + 6_000) / 12_000).coerceIn(2, 16)
        cachedHfDiffLag = ((sampleRate * 125L + 500_000L) / 1_000_000L).toInt().coerceIn(2, 12)
        cachedLiveEvalSamples = ((sampleRate * 2L) / 1000L).toInt().coerceIn(32, 192)
        cachedLiveEarlySamples = ((sampleRate * 65L) / 100_000L).toInt().coerceIn(11, 64)
        cachedLiveLateStartIdx = cachedLiveEvalSamples / 2
        cachedDryEvalSamples = ((sampleRate * 3L) / 10_000L).toInt().coerceIn(5, 40)
        cachedMinHighEnergySamples = 3
        cachedMinClippedSamples = ((sampleRate * 4L + 50_000L) / 100_000L).toInt().coerceAtLeast(1)
        cachedMinActiveBipolarSamples = ((sampleRate * 12L + 50_000L) / 100_000L).toInt().coerceIn(5, 14)
        cachedMinPlateauRunSamples = ((sampleRate * 25L) / 100_000L).toInt().coerceIn(4, 24)
        cachedQuietValleySamples = ((sampleRate * 38L) / 100_000L).toInt().coerceIn(6, 36)
        cachedMinEffectiveWidth = (sampleRate * 0.000065f).coerceIn(1.95f, 4.0f)
        cachedIndoorSettleSamples = ((sampleRate * 8L) / 1000L).toInt().coerceAtLeast(32)
        cachedDefaultSettleSamples = ((sampleRate * 3L) / 1000L).toInt().coerceAtLeast(16)
    }

    internal fun updateLiveCfar(sampleEnergy: Float) {
        val alpha = cachedCfarAlpha
        val oneMinus = 1.0f - alpha
        runningMeanEnergy = (alpha * runningMeanEnergy) + (oneMinus * sampleEnergy)
        val dev = sampleEnergy - runningMeanEnergy
        runningVarianceEnergy = (alpha * runningVarianceEnergy) + (oneMinus * (dev * dev))
    }

    private fun minMagInLookback(): Float {
        val count = minOf(cachedLookbackSamples, magHistoryCount)
        if (count <= 0) return 0.0f
        var minMag = Float.MAX_VALUE
        var idx = magHistoryIndex - 1
        if (idx < 0) idx += magHistory.size
        for (k in 0 until count) {
            val v = magHistory[idx]
            if (v < minMag) minMag = v
            idx--
            if (idx < 0) idx += magHistory.size
        }
        return minMag
    }

    private fun delayedMagForPreOnset(): Float {
        val lag = cachedLookbackSamples
        if (preOnsetMagHistoryCount < lag) return 0.0f
        var idx = preOnsetMagHistoryIndex - lag
        if (idx < 0) idx += preOnsetMagHistory.size
        return preOnsetMagHistory[idx]
    }

    private fun pushPreOnsetMagHistory(mag: Float) {
        preOnsetMagHistory[preOnsetMagHistoryIndex] = mag
        preOnsetMagHistoryIndex = (preOnsetMagHistoryIndex + 1) % preOnsetMagHistory.size
        if (preOnsetMagHistoryCount < preOnsetMagHistory.size) preOnsetMagHistoryCount++
    }

    internal fun countActiveInLookback(threshold: Float): Int {
        val count = minOf(cachedLookbackSamples, magHistoryCount)
        var hits = 0
        var idx = magHistoryIndex - 1
        if (idx < 0) idx += magHistory.size
        for (k in 0 until count) {
            if (magHistory[idx] >= threshold) hits++
            idx--
            if (idx < 0) idx += magHistory.size
        }
        return hits
    }

    private fun pushMagHistory(mag: Float) {
        magHistory[magHistoryIndex] = mag
        magHistoryIndex++
        if (magHistoryIndex >= magHistory.size) magHistoryIndex = 0
        if (magHistoryCount < magHistory.size) magHistoryCount++
    }

    private fun pushFilteredHistory(sample: Float) {
        filteredHistory[filteredHistoryIndex] = sample
        filteredHistoryIndex++
        if (filteredHistoryIndex >= filteredHistory.size) filteredHistoryIndex = 0
        if (filteredHistoryCount < filteredHistory.size) filteredHistoryCount++
    }

    internal fun getFilteredSampleAtLag(lag: Int): Float {
        if (lag <= 0 || lag > filteredHistoryCount) return 0.0f
        var idx = filteredHistoryIndex - lag
        if (idx < 0) idx += filteredHistory.size
        return filteredHistory[idx]
    }

    fun freezeAmbientFloor(frozen: Boolean) = stateLock.withLock {
        isAmbientFloorFrozen = frozen
    }

    fun recommendedStartBlankingMs(environment: RangeEnvironment = rangeEnvironment): Long = when (environment) {
        RangeEnvironment.OUTDOOR_FAST -> 280L
        RangeEnvironment.INDOOR_REVERB -> 360L
        RangeEnvironment.SUPPRESSED_22LR -> 260L
    }

    fun pauseDetectionUntil(nanoTime: Long) = stateLock.withLock {
        blankUntilNanoTime = maxOf(blankUntilNanoTime, nanoTime)
    }

    fun armDetection(minNanoTime: Long) = stateLock.withLock {
        continuityEpoch = null
        hasPreviousSampleTime = false
        minShotNanoTime = minNanoTime
        blankUntilNanoTime = maxOf(blankUntilNanoTime, minNanoTime)
        isArmed = true
        isAmbientFloorFrozen = false
        currentState = DetectorState.ARMED
        lockoutSamplesRemaining = 0L
        evalSamplesRemaining = 0
        decayStartNanoTime = 0L
        decaySettledSamples = 0
        decaySamplesElapsed = 0L
        clearSignalHistory()
        dynamicThreshold = maxOf(ambientAmplitudeFloor * 1.5f, 0.05f)
    }

    private val implicitEpoch = PcmCaptureEpoch()
    private var continuityEpoch: PcmCaptureEpoch? = null
    private var continuityRate = 0
    private var nextFramePosition = 0L
    internal var previousSampleNanoTime = 0L
    internal var hasPreviousSampleTime = false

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
                                     sampleRate: Int, explicitEpoch: PcmCaptureEpoch?, firstFramePosition: Long) = stateLock.withLock {
        if (count <= 0) return@withLock
        require(count <= samples.size && sampleRate > 0)
        require(explicitEpoch == null || (firstFramePosition >= 0L && firstFramePosition <= Long.MAX_VALUE - count))
        updateSampleRateConstantsIfNeeded(sampleRate)

        val epoch = explicitEpoch ?: implicitEpoch
        if (continuityEpoch !== epoch || continuityRate != sampleRate ||
            (explicitEpoch != null && nextFramePosition != firstFramePosition)) clearSignalHistory()

        var sumSquare = 0.0
        for (i in 0 until count) {
            val sample = samples[i]
            if (!sample.isFinite()) {
                // A malformed PCM chunk is silence, never a candidate impulse. Keep the
                // armed/lockout clocks, but clear filter history so the next valid chunk
                // cannot inherit NaN or an artificial edge from this one.
                if (rmsEmissionCounter++ % 4 == 0) _liveRmsFlow.tryEmit(0f)
                clearSignalHistory()
                continuityEpoch = null
                return@withLock
            }
            sumSquare += (sample * sample)
        }

        val chunkRms = sqrt(sumSquare / count).toFloat()
        if (rmsEmissionCounter++ % 4 == 0) {
            _liveRmsFlow.tryEmit(chunkRms)
        }

        continuityEpoch = epoch
        continuityRate = sampleRate
        nextFramePosition = if (explicitEpoch != null) firstFramePosition + count else 0L

        if (!isArmed) {
            clearSignalHistory()
            val clampedSens = sensitivityThreshold.coerceIn(0.15f, 0.98f)
            if (!isAmbientFloorFrozen && chunkRms < (clampedSens * 0.5f)) {
                val alphaChunk = exp(-count.toDouble() / (0.50 * sampleRate)).toFloat()
                val oneMinus = 1.0f - alphaChunk
                ambientAmplitudeFloor = (alphaChunk * ambientAmplitudeFloor) + (oneMinus * chunkRms)
                val chunkEnergy = chunkRms * chunkRms
                ambientTkeoFloor = (alphaChunk * ambientTkeoFloor) + (oneMinus * chunkEnergy)
                longTermEnergy = (alphaChunk * longTermEnergy) + (oneMinus * chunkEnergy)
            }
            return@withLock
        }

        // Top-of-chunk timeout fallback: ONLY LOCKOUT -> DECAYING (never skip DECAYING, never zero filter history)
        val effectiveLockoutNano = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
            echoLockoutMs * 1_000_000L
        } else {
            (echoLockoutMs * 1_000_000L) / 2L
        }
        val elapsedSinceLastShotNano = chunkNanoTime - lastShotNanoTime
        if (currentState == DetectorState.LOCKOUT && elapsedSinceLastShotNano >= effectiveLockoutNano) {
            currentState = DetectorState.DECAYING
            lockoutSamplesRemaining = 0L
            decayStartNanoTime = lastShotNanoTime + effectiveLockoutNano
            decaySettledSamples = 0
            decaySamplesElapsed = 0L
        }

        if (explicitEpoch == null && hasPreviousSampleTime) {
            val expectedNextNano = previousSampleNanoTime + (1_000_000_000L / sampleRate)
            val gapNano = chunkNanoTime - expectedNextNano
            if (gapNano > 1_000_000L) {
                val gapSec = gapNano / 1_000_000_000.0
                preOnsetPeak *= exp(-gapSec / 0.004).toFloat()
                rejectedTransientEnvelope *= exp(-gapSec / 0.005).toFloat()
                magHistory.fill(0f)
                magHistoryIndex = 0
                magHistoryCount = 0
                preOnsetMagHistory.fill(0f)
                preOnsetMagHistoryIndex = 0
                preOnsetMagHistoryCount = 0
            }
        }

        val decayFactor = when (rangeEnvironment) {
            RangeEnvironment.OUTDOOR_FAST -> cachedDecayAlphaOutdoor
            RangeEnvironment.INDOOR_REVERB -> cachedDecayAlphaIndoor
            RangeEnvironment.SUPPRESSED_22LR -> cachedDecayAlphaSuppressed
        }
        val dcAlpha = cachedDcAlpha
        val steAlpha = cachedSteAlpha
        val steOneMinus = 1.0f - steAlpha
        val lteAlpha = cachedLteAlpha
        val lteOneMinus = 1.0f - lteAlpha
        val effectiveSens = effectiveLiveTriggerThreshold()
        val lockoutTotalSamples = (echoLockoutMs.toLong() * sampleRate) / 1000L

        for (i in 0 until count) {
            val rawSample = samples[i]
            val sampleNanoTime = chunkNanoTime + (i.toLong() * 1_000_000_000L / sampleRate)
            val isCalibrationFrozen =
                isAmbientFloorFrozen || sampleNanoTime < minShotNanoTime || sampleNanoTime < blankUntilNanoTime

            // Single-pole IIR DC-Blocker / Sub-50Hz Rumble Rejection Filter (unclamped feedback)
            val currentSample = rawSample - previousRawSample + (dcAlpha * previousFilteredSample)
            previousRawSample = rawSample
            previousFilteredSample = currentSample

            val currentMag = abs(currentSample)
            val delta = currentMag - minMagInLookback()
            val sampleEnergy = currentSample * currentSample

            // 1. Update Dual-Window Energy Envelopes (freeze LTE outside ARMED so reverb cannot mask Shot #2)
            shortTermEnergy = (steOneMinus * sampleEnergy) + (steAlpha * shortTermEnergy)
            if (currentState == DetectorState.ARMED && !isCalibrationFrozen) {
                longTermEnergy = (lteOneMinus * sampleEnergy) + (lteAlpha * longTermEnergy)
            }

            // 2. CFAR Trigger Threshold (statistics updated only on non-blanked ARMED Live-Fire samples)
            val cfarStdDev = sqrt(max(0.0f, runningVarianceEnergy))
            val cfarTrigger = runningMeanEnergy + (3.0f * effectiveSens * cfarStdDev)

            // 3. Teager-Kaiser Energy Operator (TKEO)
            //    Lag-1 tracks sub-sample mechanical clicks in Dry Fire and 1-sample shockwaves;
            //    physical-time Lag-L (~83-125 us) keeps Live Fire sharpness invariant across 16-96 kHz.
            val tkeoLag1 = (previousSample * previousSample) - (prePreviousSample * currentSample)
            val lagMid = getFilteredSampleAtLag(cachedTkeoLag)
            val lagOld = getFilteredSampleAtLag(cachedTkeoLag * 2)
            val tkeoLagL = (lagMid * lagMid) - (lagOld * currentSample)
            val tkeo = tkeoLag1
            val positiveTkeo = if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
                max(0f, maxOf(tkeoLag1, tkeoLagL))
            } else {
                max(0f, tkeoLag1)
            }

            // 4. Instantaneous Transient Sharpness Metric (denominator includes instantaneous energy)
            val sharpness = positiveTkeo / maxOf(shortTermEnergy, sampleEnergy, 1e-6f)

            if (currentState == DetectorState.TRANSIENT_EVALUATION &&
                (candidateShotNanoTime < minShotNanoTime ||
                    candidateShotNanoTime < blankUntilNanoTime ||
                    (sampleNanoTime - candidateShotNanoTime) > 20_000_000L)
            ) {
                cancelPendingCandidate()
            }

            rejectedTransientEnvelope *= cachedRejectedDecayAlpha

            when (currentState) {
                DetectorState.LOCKOUT -> {
                    lockoutSamplesRemaining--
                    dynamicThreshold *= decayFactor
                    if (lockoutSamplesRemaining <= 0L) {
                        currentState = DetectorState.DECAYING
                        decayStartNanoTime = sampleNanoTime
                        decaySettledSamples = 0
                        decaySamplesElapsed = 0L
                    }
                }

                DetectorState.DECAYING -> {
                    dynamicThreshold *= decayFactor
                    decaySamplesElapsed++
                    val isIndoor = rangeEnvironment == RangeEnvironment.INDOOR_REVERB
                    val settleRatio = if (isIndoor) 1.6f else 2.5f
                    val requiredSettledSamples = if (isIndoor) cachedIndoorSettleSamples else cachedDefaultSettleSamples
                    val maxDecayNano = if (isIndoor) 150_000_000L else 60_000_000L
                    val maxDecaySamples = (sampleRate.toLong() * (maxDecayNano / 1_000_000L)) / 1000L

                    val isEnvelopeQuiet = shortTermEnergy <= (longTermEnergy * settleRatio) + 1e-6f
                    if (isEnvelopeQuiet) {
                        decaySettledSamples++
                    } else {
                        decaySettledSamples = 0
                    }

                    val isDecayTimedOut =
                        decaySamplesElapsed >= maxDecaySamples || (sampleNanoTime - decayStartNanoTime) >= maxDecayNano
                    if (decaySettledSamples >= requiredSettledSamples || isDecayTimedOut) {
                        currentState = DetectorState.ARMED
                        dynamicThreshold = maxOf(ambientAmplitudeFloor * 1.5f, 0.01f)
                        evaluateArmedSample(
                            samples, count, i, chunkNanoTime, sampleRate, currentSample, currentMag, delta,
                            sampleEnergy, shortTermEnergy, longTermEnergy, cfarTrigger, tkeo, sharpness, isCalibrationFrozen
                        )
                    }
                }

                DetectorState.TRANSIENT_EVALUATION -> {
                    evaluateTransientSample(
                        currentSample, previousSample,
                        sampleEnergy, currentMag, sharpness, lockoutTotalSamples
                    )
                }

                DetectorState.ARMED -> {
                    val baselineDynamicThreshold = maxOf(ambientAmplitudeFloor * 1.5f, 0.01f)
                    dynamicThreshold = maxOf(baselineDynamicThreshold, dynamicThreshold * decayFactor)
                    evaluateArmedSample(
                        samples, count, i, chunkNanoTime, sampleRate, currentSample, currentMag, delta,
                        sampleEnergy, shortTermEnergy, longTermEnergy, cfarTrigger, tkeo, sharpness, isCalibrationFrozen
                    )
                }
            }

            if (isCalibrationFrozen) {
                preOnsetPeak = 0.0f
                pushPreOnsetMagHistory(0.0f)
            } else {
                preOnsetPeak = maxOf(delayedMagForPreOnset(), preOnsetPeak * cachedPreOnsetDecayAlpha)
                pushPreOnsetMagHistory(currentMag)
            }
            pushMagHistory(currentMag)
            pushFilteredHistory(currentSample)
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
        evalFirstSign = 1
        evalSameSignPeak = 0f
        evalOppositeSignPeak = 0f
        evalActiveSampleCount = 0
        evalDiffLEnergySum = 0f
        evalEarlyMaxMag = 0f
        evalEarlyEnergySum = 0f
        evalEarlyBodyDiffLEnergySum = 0f
        evalEarlyBodyEnergySum = 0f
        evalLateMaxMag = 0f
        evalLateEnergySum = 0f
        evalSampleIdx = 0
        evalIntegratedEnergy = 0f
        evalHighEnergySampleCount = 0
        evalConsecutivePosPlateau = 0
        evalConsecutiveNegPlateau = 0
        evalMaxSameSignPlateauRun = 0
        evalZeroCrossingCount = 0
        evalEarlyZeroCrossingCount = 0
        evalSignificantHalfCycles = 0
        evalCurrentHalfCyclePeak = 0f
        evalExplosionSampleCount = 0
        evalPreOnsetPeak = 0f
        evalHalfCycleCount = 0
    }

    private fun clearSignalHistory() {
        previousRawSample = 0f
        previousFilteredSample = 0f
        previousSample = 0f
        prePreviousSample = 0f
        preOnsetPeak = 0f
        rejectedTransientEnvelope = 0f
        magHistory.fill(0f)
        magHistoryIndex = 0
        magHistoryCount = 0
        preOnsetMagHistory.fill(0f)
        preOnsetMagHistoryIndex = 0
        preOnsetMagHistoryCount = 0
        filteredHistory.fill(0f)
        filteredHistoryIndex = 0
        filteredHistoryCount = 0
        hasPreviousSampleTime = false
        shortTermEnergy = 0.0001f
        cancelPendingCandidate()
    }

    internal fun emitConfirmedShot(shotNanoTime: Long, peakMagnitude: Float, lockoutTotalSamples: Long) {
        if (!isArmed || shotNanoTime < minShotNanoTime || shotNanoTime < blankUntilNanoTime) {
            cancelPendingCandidate()
            return
        }
        val normalizedPeak = peakMagnitude.coerceIn(0.0f, 1.0f)
        lastShotNanoTime = shotNanoTime
        lastPeakMagnitude = normalizedPeak
        rejectedTransientEnvelope = 0f
        _shotEvents.tryEmit(ShotDetectionEvent(shotNanoTime, normalizedPeak))

        currentState = DetectorState.LOCKOUT
        lockoutSamplesRemaining = if (lockoutTotalSamples <= 0L) {
            0L
        } else if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
            lockoutTotalSamples
        } else {
            (lockoutTotalSamples / 2L).coerceAtLeast(1L)
        }
        dynamicThreshold = 1.0f // Reset dynamic threshold to maximum to swallow echoes
    }

    fun reset() = stateLock.withLock {
        continuityEpoch = null
        hasPreviousSampleTime = false
        isArmed = false
        isAmbientFloorFrozen = false
        minShotNanoTime = 0L
        blankUntilNanoTime = 0L
        lastShotNanoTime = 0L
        lastPeakMagnitude = 0.0f
        dynamicThreshold = 0.01f
        ambientAmplitudeFloor = 0.01f
        ambientTkeoFloor = 0.0001f
        shortTermEnergy = 0.0001f
        longTermEnergy = 0.0001f
        preOnsetPeak = 0.0f
        rejectedTransientEnvelope = 0.0f
        runningMeanEnergy = 0.0001f
        runningVarianceEnergy = 0.00001f
        currentState = DetectorState.ARMED
        lockoutSamplesRemaining = 0L
        evalSamplesRemaining = 0
        candidateShotNanoTime = 0L
        candidatePeakMagnitude = 0.0f
        evalMaxSharpness = 0.0f
        evalMaxMagnitude = 0.0f
        evalFirstSign = 1
        evalSameSignPeak = 0.0f
        evalOppositeSignPeak = 0.0f
        evalActiveSampleCount = 0
        evalDiffLEnergySum = 0.0f
        evalEarlyMaxMag = 0.0f
        evalEarlyEnergySum = 0.0f
        evalEarlyBodyDiffLEnergySum = 0.0f
        evalEarlyBodyEnergySum = 0.0f
        evalLateMaxMag = 0.0f
        evalLateEnergySum = 0.0f
        evalSampleIdx = 0
        evalHighEnergySampleCount = 0
        evalConsecutivePosPlateau = 0
        evalConsecutiveNegPlateau = 0
        evalMaxSameSignPlateauRun = 0
        evalZeroCrossingCount = 0
        evalEarlyZeroCrossingCount = 0
        evalSignificantHalfCycles = 0
        evalCurrentHalfCyclePeak = 0.0f
        evalExplosionSampleCount = 0
        evalIntegratedEnergy = 0.0f
        evalWindowTotalSamples = 96
        evalPreOnsetPeak = 0f
        evalHalfCycleCount = 0
        decayStartNanoTime = 0L
        decaySettledSamples = 0
        decaySamplesElapsed = 0L
        previousRawSample = 0.0f
        previousFilteredSample = 0.0f
        previousSample = 0.0f
        prePreviousSample = 0.0f
        magHistory.fill(0f)
        magHistoryIndex = 0
        magHistoryCount = 0
        preOnsetMagHistory.fill(0f)
        preOnsetMagHistoryIndex = 0
        preOnsetMagHistoryCount = 0
        filteredHistory.fill(0f)
        filteredHistoryIndex = 0
        filteredHistoryCount = 0
    }
}
