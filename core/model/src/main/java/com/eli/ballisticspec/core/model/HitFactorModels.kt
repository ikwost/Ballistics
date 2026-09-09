package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScoringPowerFactor {
    MAJOR,
    MINOR
}

@Serializable
data class HitFactorScore(
    val powerFactor: ScoringPowerFactor = ScoringPowerFactor.MINOR,
    val aHits: Int = 0,
    val cHits: Int = 0,
    val dHits: Int = 0,
    val misses: Int = 0,
    val noShoots: Int = 0,
    val procedurals: Int = 0,
    val stageTimeSeconds: Double = 0.0
) {
    val totalHits: Int
        get() = aHits + cHits + dHits

    val totalShots: Int
        get() = aHits + cHits + dHits + misses

    val grossPoints: Int
        get() {
            val aPoints = aHits * 5
            val cPoints = cHits * (if (powerFactor == ScoringPowerFactor.MAJOR) 4 else 3)
            val dPoints = dHits * (if (powerFactor == ScoringPowerFactor.MAJOR) 2 else 1)
            return aPoints + cPoints + dPoints
        }

    val totalPenalties: Int
        get() = (misses * 10) + (noShoots * 10) + (procedurals * 10)

    val rawPoints: Int
        get() = maxOf(0, grossPoints - totalPenalties)

    val maxPossiblePoints: Int
        get() = totalShots * 5

    val hitFactor: Double
        get() = if (stageTimeSeconds > 0.0) rawPoints / stageTimeSeconds else 0.0

    val accuracyPercentage: Double
        get() = if (totalShots > 0) (totalHits.toDouble() / totalShots) * 100.0 else 0.0

    val pointsPercentage: Double
        get() = if (maxPossiblePoints > 0) (rawPoints.toDouble() / maxPossiblePoints) * 100.0 else 0.0

    val cToABreakEvenTimeSeconds: Double
        get() {
            val currentHf = hitFactor
            if (currentHf <= 0.0) return 0.0
            val pointDelta = if (powerFactor == ScoringPowerFactor.MAJOR) 1.0 else 2.0
            return pointDelta / currentHf
        }

    val missMakeupBreakEvenTimeSeconds: Double
        get() {
            val currentHf = hitFactor
            if (currentHf <= 0.0) return 0.0
            return 15.0 / currentHf
        }
}
