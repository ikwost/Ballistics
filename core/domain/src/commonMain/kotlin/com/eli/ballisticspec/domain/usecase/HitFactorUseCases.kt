package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import dev.zacsweers.metro.Inject

data class TacticalBreakEvenAnalysis(
    val hitFactor: Double,
    val powerFactor: ScoringPowerFactor,
    val cToABreakEvenSeconds: Double,
    val missMakeupBreakEvenSeconds: Double,
    val majorVsMinorDeltaPoints: Int,
    val majorVsMinorDeltaHitFactor: Double
)

@Inject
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

@Inject
class CalculateTacticalBreakEvenUseCase {
    operator fun invoke(score: HitFactorScore): TacticalBreakEvenAnalysis {
        val currentHf = score.hitFactor

        // Int score getters cap for display. Subtract exact Long net scores first,
        // including the floor at zero, so equal capped getters cannot hide a delta.
        val minorGross = score.aHits.toLong() * 5L + score.cHits.toLong() * 3L + score.dHits
        val majorGross = minorGross + score.cHits + score.dHits
        val penalties = (score.misses.toLong() + score.noShoots + score.procedurals) * 10L
        val minorNet = maxOf(0L, minorGross - penalties)
        val majorNet = maxOf(0L, majorGross - penalties)
        val exactDeltaPoints = maxOf(0L, majorNet - minorNet)
        val deltaPoints = exactDeltaPoints.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val deltaHf = if (score.stageTimeSeconds > 0.0) exactDeltaPoints / score.stageTimeSeconds else 0.0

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
