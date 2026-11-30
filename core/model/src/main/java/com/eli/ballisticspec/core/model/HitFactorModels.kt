package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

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
    @Transient
    private val totals = HitFactorTotals(
        powerFactor, aHits, cHits, dHits, misses, noShoots, procedurals, stageTimeSeconds
    )

    val aPointsLong: Long
        get() = totals.aPointsLong

    val cPointsLong: Long
        get() = totals.cPointsLong

    val dPointsLong: Long
        get() = totals.dPointsLong

    val missPenaltiesLong: Long
        get() = totals.missPenaltiesLong

    val noShootPenaltiesLong: Long
        get() = totals.noShootPenaltiesLong

    val proceduralPenaltiesLong: Long
        get() = totals.proceduralPenaltiesLong

    val totalHits: Int
        get() = totals.totalHits

    val totalShots: Int
        get() = totals.totalShots

    val grossPoints: Int
        get() = totals.grossPoints

    val totalPenalties: Int
        get() = totals.totalPenalties

    val rawPoints: Int
        get() = totals.rawPoints

    val maxPossiblePoints: Int
        get() = totals.maxPossiblePoints

    val hitFactor: Double
        get() = totals.hitFactor

    val accuracyPercentage: Double
        get() = totals.accuracyPercentage

    val pointsPercentage: Double
        get() = totals.pointsPercentage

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
