package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

internal fun ShotDetector.effectiveLiveTriggerThreshold(): Float {
    val userSens = sensitivityThreshold.coerceIn(0.15f, 0.98f)
    return if (rangeEnvironment == RangeEnvironment.SUPPRESSED_22LR) {
        minOf(userSens, 0.35f).coerceIn(0.15f, 0.35f)
    } else {
        userSens
    }
}

internal fun ShotDetector.liveClippingRailThreshold(effectiveTriggerMag: Float): Float =
    (effectiveTriggerMag * 0.95f).coerceIn(0.14f, 0.96f)

internal fun ShotDetector.liveHighEnergyThreshold(effectiveTriggerMag: Float): Float =
    (effectiveTriggerMag * 0.55f).coerceIn(0.12f, 0.45f)

internal fun ShotDetector.evaluateTransientSample(
    currentSample: Float,
    previousSample: Float,
    sampleEnergy: Float,
    currentMag: Float,
    sharpness: Float,
    lockoutTotalSamples: Long
) {
    val idx = evalSampleIdx
    if (idx < evalWindowMags.size) {
        evalWindowMags[idx] = currentMag
    }
    evalSampleIdx++
    evalSamplesRemaining--
    evalMaxSharpness = max(evalMaxSharpness, sharpness)
    evalMaxMagnitude = max(evalMaxMagnitude, currentMag)
    evalIntegratedEnergy += sampleEnergy
    if (previousSample * currentSample < 0f) {
        evalZeroCrossingCount++
        if (idx < cachedLiveLateStartIdx) {
            evalEarlyZeroCrossingCount++
        }
        if (evalHalfCycleCount < evalHalfCyclePeaks.size) {
            evalHalfCyclePeaks[evalHalfCycleCount++] = evalCurrentHalfCyclePeak
        }
        val halfCycleThreshold = maxOf(evalMaxMagnitude * 0.25f, effectiveLiveTriggerThreshold() * 0.35f)
        if (evalCurrentHalfCyclePeak >= halfCycleThreshold) {
            evalSignificantHalfCycles++
        }
        evalCurrentHalfCyclePeak = currentMag
    } else {
        evalCurrentHalfCyclePeak = max(evalCurrentHalfCyclePeak, currentMag)
    }

    if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
        val diffL = currentSample - getFilteredSampleAtLag(cachedHfDiffLag)
        evalDiffLEnergySum += diffL * diffL
        if (idx in 1 until cachedLiveLateStartIdx) {
            evalEarlyBodyDiffLEnergySum += diffL * diffL
            evalEarlyBodyEnergySum += sampleEnergy
        }

        if (idx < cachedLiveEarlySamples) {
            evalEarlyMaxMag = max(evalEarlyMaxMag, currentMag)
            evalEarlyEnergySum += sampleEnergy
        }
        if (idx >= cachedLiveLateStartIdx) {
            evalLateMaxMag = max(evalLateMaxMag, currentMag)
            evalLateEnergySum += sampleEnergy
        }

        val sign = if (currentSample >= 0f) 1 else -1
        if (sign == evalFirstSign) {
            evalSameSignPeak = max(evalSameSignPeak, currentMag)
        } else {
            evalOppositeSignPeak = max(evalOppositeSignPeak, currentMag)
        }

        val effectiveTriggerMag = effectiveLiveTriggerThreshold()
        val highEnergyThreshold = liveHighEnergyThreshold(effectiveTriggerMag)
        if (currentMag >= highEnergyThreshold) evalHighEnergySampleCount++
        if (currentMag >= evalMaxMagnitude * 0.25f) evalActiveSampleCount++

        val plateauThresh = maxOf(liveClippingRailThreshold(effectiveTriggerMag), evalMaxMagnitude * 0.88f)
        val lagFlat = getFilteredSampleAtLag(cachedHfDiffLag)
        val isFlat = abs(currentSample - lagFlat) <= evalMaxMagnitude * 0.04f
        if (currentSample >= plateauThresh && isFlat) {
            evalConsecutivePosPlateau++
            evalConsecutiveNegPlateau = 0
        } else if (currentSample <= -plateauThresh && isFlat) {
            evalConsecutiveNegPlateau++
            evalConsecutivePosPlateau = 0
        } else {
            evalConsecutivePosPlateau = 0
            evalConsecutiveNegPlateau = 0
        }
        evalMaxSameSignPlateauRun = maxOf(
            evalMaxSameSignPlateauRun,
            evalConsecutivePosPlateau,
            evalConsecutiveNegPlateau
        )
    } else {
        // Dry Fire rejects loud gunshot-level rail clipping (>= 0.75f)
        if (currentMag >= 0.75f) evalExplosionSampleCount++
    }

    if (evalSamplesRemaining <= 0) {
        if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
            val effectiveTriggerMag = effectiveLiveTriggerThreshold()
            val earlyCount = minOf(cachedLiveEarlySamples, evalWindowTotalSamples).coerceAtLeast(1)
            val lateCount = (evalWindowTotalSamples - cachedLiveLateStartIdx).coerceAtLeast(1)
            val earlyMeanEnergy = evalEarlyEnergySum / earlyCount
            val lateMeanEnergy = evalLateEnergySum / lateCount

            val minRequiredBurstEnergy = (0.08f * effectiveTriggerMag * effectiveTriggerMag).coerceAtLeast(0.002f)
            val isEnergySufficient = earlyMeanEnergy >= minRequiredBurstEnergy

            val halfCycleThreshold = maxOf(evalMaxMagnitude * 0.25f, effectiveTriggerMag * 0.35f)
            val totalSignificantHalfCycles = evalSignificantHalfCycles +
                if (evalCurrentHalfCyclePeak >= halfCycleThreshold) 1 else 0

            val winCount = minOf(evalWindowTotalSamples, evalWindowMags.size)
            val strongThreshold = evalMaxMagnitude * 0.60f
            val quietThreshold = evalMaxMagnitude * 0.15f
            val activePeakThresh = evalMaxMagnitude * 0.38f
            var strongSampleCount = 0
            var maxQuietGapBetweenPeaks = 0
            var currentQuietRun = 0
            var seenInitialPeak = false
            for (k in 0 until winCount) {
                val m = evalWindowMags[k]
                if (m >= strongThreshold) strongSampleCount++
                if (m < quietThreshold) {
                    if (seenInitialPeak) currentQuietRun++
                } else {
                    if (seenInitialPeak && m >= activePeakThresh && currentQuietRun > maxQuietGapBetweenPeaks) {
                        maxQuietGapBetweenPeaks = currentQuietRun
                    }
                    if (m >= activePeakThresh) seenInitialPeak = true
                    currentQuietRun = 0
                }
            }
            val effectiveWidth = evalIntegratedEnergy / maxOf(evalMaxMagnitude * evalMaxMagnitude, 1e-9f)
            var highHalfCycles62Pct = if (evalCurrentHalfCyclePeak >= evalMaxMagnitude * 0.62f) 1 else 0
            var highHalfCycles52Pct = if (evalCurrentHalfCyclePeak >= evalMaxMagnitude * 0.52f) 1 else 0
            for (k in 0 until evalHalfCycleCount) {
                if (evalHalfCyclePeaks[k] >= evalMaxMagnitude * 0.62f) highHalfCycles62Pct++
                if (evalHalfCyclePeaks[k] >= evalMaxMagnitude * 0.52f) highHalfCycles52Pct++
            }

            val isSuppAmbientSettled =
                rangeEnvironment == RangeEnvironment.SUPPRESSED_22LR &&
                    evalPreOnsetPeak in 0.04f..0.30f &&
                    evalEarlyMaxMag >= evalPreOnsetPeak * 1.45f &&
                    evalLateMaxMag <= evalPreOnsetPeak * 1.25f &&
                    evalLateMaxMag <= evalEarlyMaxMag * 0.70f

            val hasSilentInterBounceGap =
                maxQuietGapBetweenPeaks >= cachedQuietValleySamples && evalZeroCrossingCount <= 4

            val hfRatio = evalDiffLEnergySum / maxOf(evalIntegratedEnergy, 1e-9f)
            val earlyBodyHfRatio = evalEarlyBodyDiffLEnergySum / maxOf(evalEarlyBodyEnergySum, 1e-9f)

            val isPreOnsetContinuation =
                (!isSuppAmbientSettled &&
                    (evalPreOnsetPeak >= evalMaxMagnitude * 0.42f ||
                        evalPreOnsetPeak >= evalSameSignPeak * 0.42f ||
                        (evalPreOnsetPeak >= evalMaxMagnitude * 0.28f && hfRatio < 0.65f))) ||
                    (isSuppAmbientSettled &&
                        (evalPreOnsetPeak >= evalMaxMagnitude * 0.58f || earlyBodyHfRatio < 0.55f))

            val isExtremeRampOppositeDominant =
                !isSuppAmbientSettled &&
                    evalOppositeSignPeak > evalSameSignPeak * 1.85f &&
                    hfRatio < 0.70f

            val isClippedShockwaveWithDecay =
                evalMaxSameSignPlateauRun >= cachedMinPlateauRunSamples &&
                    evalEarlyMaxMag >= evalMaxMagnitude * 0.85f &&
                    evalPreOnsetPeak < evalMaxMagnitude * 0.12f &&
                    evalSameSignPeak >= evalOppositeSignPeak * 1.05f &&
                    evalMaxSharpness >= 1.05f &&
                    hfRatio >= 0.18f &&
                    lateMeanEnergy <= earlyMeanEnergy * 0.30f &&
                    evalLateMaxMag <= evalEarlyMaxMag * 0.86f

            val isUnipolarClippedPlateau =
                evalMaxSameSignPlateauRun >= cachedMinPlateauRunSamples &&
                    evalEarlyMaxMag >= evalMaxMagnitude * 0.85f &&
                    evalPreOnsetPeak < evalMaxMagnitude * 0.12f &&
                    evalZeroCrossingCount == 0 &&
                    evalLateMaxMag < evalEarlyMaxMag * 0.20f &&
                    evalMaxSharpness >= 1.05f &&
                    hfRatio >= 0.18f

            val isSustainedPeriodicTone =
                !isSuppAmbientSettled &&
                    !isClippedShockwaveWithDecay &&
                    !hasSilentInterBounceGap &&
                    evalZeroCrossingCount >= 3 &&
                    totalSignificantHalfCycles >= 3 &&
                    (evalZeroCrossingCount >= 5 || evalOppositeSignPeak >= evalSameSignPeak * 0.72f) &&
                    evalLateMaxMag >= evalEarlyMaxMag * 0.62f &&
                    lateMeanEnergy >= earlyMeanEnergy * 0.15f

            val isDecayingPeriodicTone =
                !isSuppAmbientSettled &&
                    !isClippedShockwaveWithDecay &&
                    evalZeroCrossingCount >= 5 &&
                    totalSignificantHalfCycles >= 5 &&
                    evalLateMaxMag >= evalEarlyMaxMag * 0.25f &&
                    (evalLateMaxMag >= evalEarlyMaxMag * 0.62f ||
                        (highHalfCycles62Pct >= 3 && evalOppositeSignPeak >= evalSameSignPeak * 0.80f) ||
                        (rangeEnvironment == RangeEnvironment.SUPPRESSED_22LR &&
                            evalPreOnsetPeak >= 0.05f &&
                            highHalfCycles52Pct >= 3 &&
                            evalLateMaxMag >= evalPreOnsetPeak * 1.40f))

            val isNearNyquistBeatingTone =
                !isSuppAmbientSettled &&
                    evalZeroCrossingCount >= (evalWindowTotalSamples * 5) / 8 &&
                    evalLateMaxMag >= evalEarlyMaxMag * 0.25f

            val isSustainedLowFreqPlosive =
                !isSuppAmbientSettled &&
                    !isClippedShockwaveWithDecay &&
                    !hasSilentInterBounceGap &&
                    evalZeroCrossingCount >= 1 &&
                    evalLateMaxMag >= evalEarlyMaxMag * 0.62f &&
                    lateMeanEnergy >= earlyMeanEnergy * 0.20f &&
                    hfRatio < 0.85f &&
                    (evalOppositeSignPeak >= evalSameSignPeak * 0.60f || hfRatio < 0.72f)

            val isDecayingLowFreqPlosive =
                !isSuppAmbientSettled &&
                    !isClippedShockwaveWithDecay &&
                    !hasSilentInterBounceGap &&
                    evalLateMaxMag >= evalEarlyMaxMag * 0.35f &&
                    evalZeroCrossingCount >= 2 &&
                    (hfRatio < 0.48f ||
                        (earlyBodyHfRatio < 0.54f && evalMaxSameSignPlateauRun < cachedMinPlateauRunSamples) ||
                        (hfRatio < 1.18f && evalZeroCrossingCount >= 3 && evalOppositeSignPeak >= evalSameSignPeak * 0.84f))

            val isSuppAmbientBurstToneOrPlosive =
                (rangeEnvironment == RangeEnvironment.SUPPRESSED_22LR &&
                    ((evalZeroCrossingCount >= (evalWindowTotalSamples / 4) && earlyBodyHfRatio < 0.92f) ||
                        (evalZeroCrossingCount > (evalWindowTotalSamples / 4) && earlyBodyHfRatio < 1.15f))) ||
                    if (!isSuppAmbientSettled) {
                        false
                    } else {
                        val excessThresh = maxOf(evalPreOnsetPeak * 1.35f, evalMaxMagnitude * 0.48f)
                        var excessHalfCycles = if (evalCurrentHalfCyclePeak >= excessThresh) 1 else 0
                        for (k in 0 until evalHalfCycleCount) {
                            if (evalHalfCyclePeaks[k] >= excessThresh) excessHalfCycles++
                        }
                        earlyBodyHfRatio < 0.68f ||
                            (excessHalfCycles >= 3 && earlyBodyHfRatio < 1.35f) ||
                            excessHalfCycles >= 4
                    }

            val isLowFreqNoImpulse =
                !isClippedShockwaveWithDecay &&
                    !isUnipolarClippedPlateau &&
                    ((hfRatio < 0.26f && (evalMaxSameSignPlateauRun < cachedMinPlateauRunSamples || evalLateMaxMag >= evalEarlyMaxMag * 0.20f)) ||
                        (hfRatio < 0.35f && (evalMaxSameSignPlateauRun < cachedMinPlateauRunSamples || evalMaxSharpness < 1.30f)))

            val isNotToneOrPlosive =
                !isPreOnsetContinuation &&
                    !isExtremeRampOppositeDominant &&
                    !isSustainedPeriodicTone &&
                    !isDecayingPeriodicTone &&
                    !isNearNyquistBeatingTone &&
                    !isSustainedLowFreqPlosive &&
                    !isDecayingLowFreqPlosive &&
                    !isSuppAmbientBurstToneOrPlosive &&
                    !isLowFreqNoImpulse

            val hasBipolarNWaveShape =
                evalHighEnergySampleCount >= cachedMinHighEnergySamples &&
                    evalOppositeSignPeak >= evalMaxMagnitude * 0.18f &&
                    evalActiveSampleCount >= cachedMinActiveBipolarSamples &&
                    strongSampleCount >= 2 &&
                    effectiveWidth >= cachedMinEffectiveWidth

            val isClippedPlateau =
                isNotToneOrPlosive &&
                    ((evalMaxSameSignPlateauRun >= cachedMinPlateauRunSamples &&
                        evalEarlyMaxMag >= evalMaxMagnitude * 0.85f &&
                        evalMaxSharpness >= 1.25f &&
                        hfRatio >= 0.28f) ||
                        isClippedShockwaveWithDecay ||
                        isUnipolarClippedPlateau)

            val isSuppressedShapeValid =
                rangeEnvironment == RangeEnvironment.SUPPRESSED_22LR &&
                    evalHighEnergySampleCount >= cachedMinHighEnergySamples &&
                    evalActiveSampleCount >= cachedMinActiveBipolarSamples &&
                    (evalOppositeSignPeak >= evalMaxMagnitude * 0.15f ||
                        (evalMaxSameSignPlateauRun >= cachedMinPlateauRunSamples &&
                            evalEarlyMaxMag >= evalMaxMagnitude * 0.85f &&
                            hfRatio >= 0.18f)) &&
                    strongSampleCount >= 2 &&
                    effectiveWidth >= cachedMinEffectiveWidth

            val isBlastGeometryValid = hasBipolarNWaveShape || isClippedPlateau || isSuppressedShapeValid

            val minSharpness = if (rangeEnvironment == RangeEnvironment.INDOOR_REVERB) 0.60f else 0.50f
            val isSharpnessValid = (evalMaxSharpness >= minSharpness && isNotToneOrPlosive) || isClippedPlateau

            if (evalMaxMagnitude >= effectiveTriggerMag * 0.975f &&
                isEnergySufficient &&
                isNotToneOrPlosive &&
                isBlastGeometryValid &&
                isSharpnessValid &&
                evalMaxMagnitude >= dynamicThreshold
            ) {
                // Valid ballistic live-fire gunshot confirmed!
                emitConfirmedShot(candidateShotNanoTime, evalMaxMagnitude, lockoutTotalSamples)
            } else {
                // Rejected: Finger snap, hand clap, slide racking, tone, plosive, or non-shot glitch
                if (evalMaxMagnitude >= effectiveTriggerMag * 0.75f) {
                    rejectedTransientEnvelope = maxOf(rejectedTransientEnvelope, evalMaxMagnitude)
                }
                currentState = DetectorState.ARMED
            }
        } else {
            // Dry Fire Mode: TKEO Mechanical Click Verification
            val userSens = sensitivityThreshold.coerceIn(0.15f, 0.98f)
            val minDryMag = (0.20f * userSens).coerceAtLeast(0.08f)
            val isSharpnessValid = evalMaxSharpness >= 0.75f
            val isNotExplosion = evalExplosionSampleCount <= cachedMinClippedSamples

            if (evalMaxMagnitude >= minDryMag &&
                isSharpnessValid &&
                isNotExplosion &&
                evalMaxMagnitude >= dynamicThreshold
            ) {
                emitConfirmedShot(candidateShotNanoTime, evalMaxMagnitude, lockoutTotalSamples)
            } else {
                currentState = DetectorState.ARMED
            }
        }
    }
}

internal fun ShotDetector.evaluateArmedSample(
    samples: FloatArray,
    count: Int,
    i: Int,
    chunkNanoTime: Long,
    sampleRate: Int,
    currentSample: Float,
    currentMag: Float,
    delta: Float,
    sampleEnergy: Float,
    shortTermEnergy: Float,
    longTermEnergy: Float,
    cfarTrigger: Float,
    tkeo: Float,
    sharpness: Float,
    isCalibrationFrozen: Boolean
) {
    if (operatingMode == TimerOperatingMode.LIVE_FIRE) {
        // Live Fire: Steep-Gradient Shockwave & Rail Analysis (N-Wave physics)
        val effectiveTriggerMag = effectiveLiveTriggerThreshold()
        val gradientRequired = (0.75f * effectiveTriggerMag).coerceIn(0.11f, 0.90f)
        val cfarShockwaveMultiplier = if (rangeEnvironment == RangeEnvironment.INDOOR_REVERB) 2.0f else 1.5f
        val plateauThresh = liveClippingRailThreshold(effectiveTriggerMag)
        val highEnergyThreshold = liveHighEnergyThreshold(effectiveTriggerMag)

        val isNotRejectedTail = currentMag > rejectedTransientEnvelope * 1.12f
        val isShockwaveOnset = maxOf(shortTermEnergy, sampleEnergy) > (longTermEnergy * 1.5f)
        val isClippedImpulse =
            isNotRejectedTail &&
                isShockwaveOnset &&
                currentMag >= effectiveTriggerMag * 0.975f &&
                delta >= gradientRequired &&
                maxOf(shortTermEnergy, sampleEnergy) > cfarTrigger
        val isHighEnergyShockwave =
            isNotRejectedTail &&
                isShockwaveOnset &&
                currentMag >= effectiveTriggerMag * 0.975f &&
                delta >= (gradientRequired * 0.85f) &&
                shortTermEnergy > (cfarTrigger * cfarShockwaveMultiplier)

        if (isClippedImpulse || isHighEnergyShockwave) {
            val exactShotNanoTime = chunkNanoTime + (i.toLong() * 1_000_000_000L / sampleRate)
            if (exactShotNanoTime >= minShotNanoTime && exactShotNanoTime >= blankUntilNanoTime) {
                candidateShotNanoTime = exactShotNanoTime
                candidatePeakMagnitude = currentMag.coerceAtMost(1.0f)
                evalMaxMagnitude = candidatePeakMagnitude
                evalMaxSharpness = sharpness
                evalFirstSign = if (currentSample >= 0f) 1 else -1
                evalSameSignPeak = currentMag
                evalOppositeSignPeak = 0f
                evalHighEnergySampleCount = (if (currentMag >= highEnergyThreshold) 1 else 0) +
                    countActiveInLookback(highEnergyThreshold)
                evalActiveSampleCount = 1 + countActiveInLookback(effectiveTriggerMag * 0.25f)
                evalConsecutivePosPlateau = if (currentSample >= plateauThresh) 1 else 0
                evalConsecutiveNegPlateau = if (currentSample <= -plateauThresh) 1 else 0
                evalMaxSameSignPlateauRun = maxOf(evalConsecutivePosPlateau, evalConsecutiveNegPlateau)
                evalDiffLEnergySum = 0f
                evalEarlyMaxMag = currentMag
                evalEarlyEnergySum = sampleEnergy
                evalEarlyBodyDiffLEnergySum = 0f
                evalEarlyBodyEnergySum = 0f
                evalLateMaxMag = 0f
                evalLateEnergySum = 0f
                evalSampleIdx = 1
                evalZeroCrossingCount = 0
                evalEarlyZeroCrossingCount = 0
                evalSignificantHalfCycles = 0
                evalCurrentHalfCyclePeak = currentMag
                evalExplosionSampleCount = 0
                evalIntegratedEnergy = sampleEnergy
                evalWindowTotalSamples = cachedLiveEvalSamples
                evalSamplesRemaining = evalWindowTotalSamples - 1
                evalPreOnsetPeak = preOnsetPeak
                evalHalfCycleCount = 0
                evalWindowMags[0] = currentMag
                currentState = DetectorState.TRANSIENT_EVALUATION
                return
            }
        }

        // Only update CFAR and ambient amplitude floor on quiet, non-blanked ARMED samples
        if (!isCalibrationFrozen) {
            if (currentMag < maxOf(effectiveTriggerMag * 0.55f, 0.20f)) {
                updateLiveCfar(sampleEnergy)
            }
            if (currentMag < (effectiveTriggerMag * 0.4f)) {
                ambientAmplitudeFloor = (cachedLiveAmbAlpha * ambientAmplitudeFloor) +
                    ((1f - cachedLiveAmbAlpha) * currentMag)
            }
        }
    } else {
        // Dry Fire Mode: TKEO Mechanical Click Detection (unit-clean V^2 floor)
        val userSens = sensitivityThreshold.coerceIn(0.15f, 0.98f)
        val tkeoFloor = maxOf(ambientTkeoFloor, 0.0001f)
        val dynamicTkeoThreshold = maxOf(
            tkeoFloor * (2.0f + 2.0f * userSens),
            0.006f * userSens
        )
        val minDryFireMag = (0.20f * userSens).coerceAtLeast(0.08f)

        if (tkeo > dynamicTkeoThreshold && currentMag >= minDryFireMag && currentMag >= dynamicThreshold) {
            val exactShotNanoTime = if (i > 0) {
                chunkNanoTime + ((i - 1).toLong() * 1_000_000_000L / sampleRate)
            } else if (hasPreviousSampleTime && (chunkNanoTime - previousSampleNanoTime) <= 19_000_000L) {
                previousSampleNanoTime
            } else {
                chunkNanoTime
            }

            if (exactShotNanoTime >= minShotNanoTime && exactShotNanoTime >= blankUntilNanoTime) {
                candidateShotNanoTime = exactShotNanoTime
                candidatePeakMagnitude = maxOf(currentMag, sqrt(abs(tkeo)))
                evalMaxMagnitude = candidatePeakMagnitude
                evalMaxSharpness = sharpness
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
                evalHighEnergySampleCount = 0
                evalConsecutivePosPlateau = 0
                evalConsecutiveNegPlateau = 0
                evalMaxSameSignPlateauRun = 0
                evalZeroCrossingCount = 0
                evalEarlyZeroCrossingCount = 0
                evalSignificantHalfCycles = 0
                evalCurrentHalfCyclePeak = currentMag
                evalExplosionSampleCount = if (currentMag >= 0.75f) 1 else 0
                evalIntegratedEnergy = sampleEnergy
                evalWindowTotalSamples = cachedDryEvalSamples
                evalSamplesRemaining = evalWindowTotalSamples - 1
                evalPreOnsetPeak = 0f
                evalHalfCycleCount = 0
                currentState = DetectorState.TRANSIENT_EVALUATION
                return
            }
        }

        // Continuous Adaptive EMA of ambient noise on quiet, non-blanked samples only
        if (!isCalibrationFrozen && currentMag < minDryFireMag) {
            ambientTkeoFloor = (cachedDryTkeoAlpha * ambientTkeoFloor) +
                ((1f - cachedDryTkeoAlpha) * maxOf(0f, tkeo))
            ambientAmplitudeFloor = (cachedLiveAmbAlpha * ambientAmplitudeFloor) +
                ((1f - cachedLiveAmbAlpha) * currentMag)
        }
    }
}
