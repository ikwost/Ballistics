package com.eli.ballisticspec.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class ScoringPowerFactor {
    MAJOR,
    MINOR
}

// The existing score API exposes Int totals. Cap only their presentation values;
// calculate points and ratios from Long intermediates before narrowing.
private fun Long.toScoreInt(): Int = coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()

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
    val aPointsLong: Long
        get() = aHits.toLong().coerceAtLeast(0L) * 5L

    val cPointsLong: Long
        get() = cHits.toLong().coerceAtLeast(0L) * (if (powerFactor == ScoringPowerFactor.MAJOR) 4L else 3L)

    val dPointsLong: Long
        get() = dHits.toLong().coerceAtLeast(0L) * (if (powerFactor == ScoringPowerFactor.MAJOR) 2L else 1L)

    val missPenaltiesLong: Long
        get() = misses.toLong().coerceAtLeast(0L) * 10L

    val noShootPenaltiesLong: Long
        get() = noShoots.toLong().coerceAtLeast(0L) * 10L

    val proceduralPenaltiesLong: Long
        get() = procedurals.toLong().coerceAtLeast(0L) * 10L

    private val totalHitsLong: Long
        get() = aHits.toLong().coerceAtLeast(0L) + cHits.toLong().coerceAtLeast(0L) + dHits.toLong().coerceAtLeast(0L)

    private val totalShotsLong: Long
        get() = totalHitsLong + misses.toLong().coerceAtLeast(0L)

    private val grossPointsLong: Long
        get() = aPointsLong + cPointsLong + dPointsLong

    private val totalPenaltiesLong: Long
        get() = missPenaltiesLong + noShootPenaltiesLong + proceduralPenaltiesLong

    private val rawPointsLong: Long
        get() = maxOf(0L, grossPointsLong - totalPenaltiesLong)

    private val maxPossiblePointsLong: Long
        get() = totalShotsLong * 5L

    val totalHits: Int
        get() = totalHitsLong.toScoreInt()

    val totalShots: Int
        get() = totalShotsLong.toScoreInt()

    val grossPoints: Int
        get() = grossPointsLong.toScoreInt()

    val totalPenalties: Int
        get() = totalPenaltiesLong.toScoreInt()

    val rawPoints: Int
        get() = rawPointsLong.toScoreInt()

    val maxPossiblePoints: Int
        get() = maxPossiblePointsLong.toScoreInt()

    val hitFactor: Double
        get() = if (stageTimeSeconds.isFinite() && stageTimeSeconds >= 0.01) rawPointsLong / stageTimeSeconds else 0.0

    val accuracyPercentage: Double
        get() = if (totalShotsLong > 0L) (totalHitsLong.toDouble() / totalShotsLong) * 100.0 else 0.0

    val pointsPercentage: Double
        get() = if (maxPossiblePointsLong > 0L) (rawPointsLong.toDouble() / maxPossiblePointsLong) * 100.0 else 0.0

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
