package com.eli.ballisticspec.shottimer.audio

import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.TimerOperatingMode
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

internal fun ShotDetector.evaluateTransientSample(
    sampleEnergy: Float,
    currentMag: Float,
    sharpness: Float,
    lockoutTotalSamples: Long
) {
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

internal fun ShotDetector.evaluateArmedSample(
    i: Int,
    chunkNanoTime: Long,
    sampleRate: Int,
    currentMag: Float,
    delta: Float,
    sampleEnergy: Float,
    shortTermEnergy: Float,
    cfarTrigger: Float,
    tkeo: Float,
    sharpness: Float
) {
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
