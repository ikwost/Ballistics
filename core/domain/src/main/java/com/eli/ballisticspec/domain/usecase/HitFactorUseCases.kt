package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor

data class TacticalBreakEvenAnalysis(
    val hitFactor: Double,
    val powerFactor: ScoringPowerFactor,
    val cToABreakEvenSeconds: Double,
    val missMakeupBreakEvenSeconds: Double,
    val majorVsMinorDeltaPoints: Int,
    val majorVsMinorDeltaHitFactor: Double
)

class CalculateHitFactorUseCase {
    operator fun invoke(
        powerFactor: ScoringPowerFactor = ScoringPowerFactor.MINOR,
        aHits: Int = 0,
        cHits: Int = 0,
        dHits: Int = 0,
        misses: Int = 0,
        noShoots: Int = 0,
        procedurals: Int = 0,
        stageTimeSeconds: Double = 0.0
    ): HitFactorScore {
        return HitFactorScore(
            powerFactor = powerFactor,
            aHits = maxOf(0, aHits),
            cHits = maxOf(0, cHits),
            dHits = maxOf(0, dHits),
            misses = maxOf(0, misses),
            noShoots = maxOf(0, noShoots),
            procedurals = maxOf(0, procedurals),
            stageTimeSeconds = maxOf(0.0, stageTimeSeconds)
        )
    }
}

class CalculateTacticalBreakEvenUseCase {
    operator fun invoke(score: HitFactorScore): TacticalBreakEvenAnalysis {
        val currentHf = score.hitFactor

        // Calculate delta if power factor were changed
        val alternatePowerFactor = if (score.powerFactor == ScoringPowerFactor.MINOR) ScoringPowerFactor.MAJOR else ScoringPowerFactor.MINOR
        val alternateScore = score.copy(powerFactor = alternatePowerFactor)
        val deltaPoints = if (score.powerFactor == ScoringPowerFactor.MINOR) {
            alternateScore.rawPoints - score.rawPoints
        } else {
            score.rawPoints - alternateScore.rawPoints
        }
        val deltaHf = if (score.stageTimeSeconds > 0.0) deltaPoints / score.stageTimeSeconds else 0.0

        return TacticalBreakEvenAnalysis(
            hitFactor = currentHf,
            powerFactor = score.powerFactor,
            cToABreakEvenSeconds = score.cToABreakEvenTimeSeconds,
            missMakeupBreakEvenSeconds = score.missMakeupBreakEvenTimeSeconds,
            majorVsMinorDeltaPoints = deltaPoints,
            majorVsMinorDeltaHitFactor = deltaHf
        )
    }
}
