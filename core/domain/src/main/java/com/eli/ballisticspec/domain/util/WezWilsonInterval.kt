package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.WilsonConfidenceInterval
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Existing Float Wilson block; caller owns count/input policy. */
internal fun calculateWezWilsonInterval(hitsCount: Int, totalRounds: Int, pointEstimatePercent: Float): WilsonConfidenceInterval {
    val z = 1.96f
    val pHat = hitsCount.toFloat() / totalRounds
    val n = totalRounds.toFloat()
    val denom = 1.0f + (z * z) / n
    val center = (pHat + (z * z) / (2f * n)) / denom
    val margin = (z * sqrt((pHat * (1.0f - pHat) / n) + (z * z) / (4f * n * n))) / denom
    val lowerBound = max(0f, (center - margin) * 100f)
    val upperBound = min(100f, (center + margin) * 100f)
    return WilsonConfidenceInterval(
        pointEstimatePercent = pointEstimatePercent,
        lowerBoundPercent = lowerBound,
        upperBoundPercent = upperBound,
        marginOfErrorPercent = ((upperBound - lowerBound) / 2f)
    )
}
