package com.eli.ballisticspec.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HitFactorScoreTest {

    @Test
    fun `minor power factor calculates correct hits, points and hit factor`() {
        val score = HitFactorScore(
            powerFactor = ScoringPowerFactor.MINOR,
            aHits = 16,
            cHits = 3,
            dHits = 1,
            misses = 0,
            noShoots = 0,
            procedurals = 0,
            stageTimeSeconds = 10.50
        )

        // 16*5 = 80, 3*3 = 9, 1*1 = 1 -> Gross 90 pts, Penalties 0
        assertEquals(20, score.totalHits)
        assertEquals(20, score.totalShots)
        assertEquals(90, score.grossPoints)
        assertEquals(0, score.totalPenalties)
        assertEquals(90, score.rawPoints)
        assertEquals(100, score.maxPossiblePoints)
        assertEquals(90.0 / 10.50, score.hitFactor, 0.0001)
        assertEquals(100.0, score.accuracyPercentage, 0.01)
        assertEquals(90.0, score.pointsPercentage, 0.01)

        // Break-even for Minor (C to A is +2 pts): 2.0 / HF
        val expectedBreakEven = 2.0 / (90.0 / 10.50)
        assertEquals(expectedBreakEven, score.cToABreakEvenTimeSeconds, 0.0001)
    }

    @Test
    fun `major power factor applies 4 pts for Charlie and 2 pts for Delta`() {
        val score = HitFactorScore(
            powerFactor = ScoringPowerFactor.MAJOR,
            aHits = 10,
            cHits = 4,
            dHits = 2,
            misses = 0,
            noShoots = 0,
            procedurals = 0,
            stageTimeSeconds = 8.00
        )

        // 10*5 = 50, 4*4 = 16, 2*2 = 4 -> Gross 70 pts
        assertEquals(16, score.totalHits)
        assertEquals(16, score.totalShots)
        assertEquals(70, score.grossPoints)
        assertEquals(70, score.rawPoints)
        assertEquals(70.0 / 8.00, score.hitFactor, 0.0001)

        // Break-even for Major (C to A is +1 pt): 1.0 / HF
        val expectedBreakEven = 1.0 / (70.0 / 8.00)
        assertEquals(expectedBreakEven, score.cToABreakEvenTimeSeconds, 0.0001)
    }

    @Test
    fun `penalties deduct 10 points each and raw points floor at zero`() {
        val score = HitFactorScore(
            powerFactor = ScoringPowerFactor.MINOR,
            aHits = 2,
            cHits = 0,
            dHits = 0,
            misses = 1,
            noShoots = 1,
            procedurals = 1,
            stageTimeSeconds = 5.00
        )

        // Gross: 2*5 = 10 pts
        // Penalties: 10 + 10 + 10 = 30 pts
        // Net: 10 - 30 = -20 -> Clamped to 0
        assertEquals(2, score.totalHits)
        assertEquals(3, score.totalShots) // 2 hits + 1 miss
        assertEquals(10, score.grossPoints)
        assertEquals(30, score.totalPenalties)
        assertEquals(0, score.rawPoints)
        assertEquals(0.0, score.hitFactor, 0.0001)
        assertEquals(0.0, score.cToABreakEvenTimeSeconds, 0.0001)
        assertEquals(0.0, score.missMakeupBreakEvenTimeSeconds, 0.0001)
    }

    @Test
    fun `zero or negative stage time returns zero hit factor without division by zero crash`() {
        val zeroTimeScore = HitFactorScore(
            powerFactor = ScoringPowerFactor.MINOR,
            aHits = 10,
            stageTimeSeconds = 0.0
        )
        assertEquals(0.0, zeroTimeScore.hitFactor, 0.0001)

        val negativeTimeScore = HitFactorScore(
            powerFactor = ScoringPowerFactor.MINOR,
            aHits = 10,
            stageTimeSeconds = -5.0
        )
        assertEquals(0.0, negativeTimeScore.hitFactor, 0.0001)
    }

    @Test
    fun `sprint short course high hit factor calculates accurate tactical break even`() {
        val score = HitFactorScore(
            powerFactor = ScoringPowerFactor.MINOR,
            aHits = 6,
            stageTimeSeconds = 2.15
        )
        // 30 pts / 2.15s = 13.953488...
        assertEquals(30.0 / 2.15, score.hitFactor, 0.0001)
        assertEquals(2.0 / (30.0 / 2.15), score.cToABreakEvenTimeSeconds, 0.0001)
        assertEquals(15.0 / (30.0 / 2.15), score.missMakeupBreakEvenTimeSeconds, 0.0001)
    }

    @Test
    fun `precision long course low hit factor rewards extra aiming time`() {
        val score = HitFactorScore(
            powerFactor = ScoringPowerFactor.MAJOR,
            aHits = 28,
            cHits = 4,
            stageTimeSeconds = 32.00
        )
        // 28*5 + 4*4 = 140 + 16 = 156 pts / 32.00s = 4.8750
        assertEquals(156, score.rawPoints)
        assertEquals(156.0 / 32.00, score.hitFactor, 0.0001)
        // Major C to A is 1 pt: 1.0 / 4.8750 = ~0.205s
        assertEquals(1.0 / 4.8750, score.cToABreakEvenTimeSeconds, 0.0001)
    }

    @Test
    fun `major and minor nominal hit values retain calculator penalty policy`() {
        val major = HitFactorScore(
            powerFactor = ScoringPowerFactor.MAJOR,
            aHits = 5, cHits = 1, dHits = 1,
            misses = 1, noShoots = 1, procedurals = 1,
            stageTimeSeconds = 2.0
        )
        val minor = major.copy(powerFactor = ScoringPowerFactor.MINOR)

        assertEquals(31, major.grossPoints)
        assertEquals(29, minor.grossPoints)
        assertEquals(30, major.totalPenalties)
        assertEquals(1, major.rawPoints)
        assertEquals(0, minor.rawPoints)
        assertEquals(.5, major.hitFactor, 1e-12)
        assertEquals(0.0, minor.hitFactor, 1e-12)
    }

    @Test
    fun `large miss penalty cannot wrap into positive raw points`() {
        val score = HitFactorScore(misses = 214_748_365, stageTimeSeconds = 2.0)

        // 214,748,365 × 10 exceeds Int.MAX_VALUE; the public Int display caps.
        assertEquals(Int.MAX_VALUE, score.totalPenalties)
        assertEquals(0, score.rawPoints)
        assertEquals(0.0, score.hitFactor, 0.0)
        assertEquals(0.0, score.pointsPercentage, 0.0)
        assertEquals(0.0, score.accuracyPercentage, 0.0)
    }

    @Test
    fun `large gross and penalty values subtract before public Int caps`() {
        val hits = 500_000_000
        val misses = 249_999_999
        val score = HitFactorScore(aHits = hits, misses = misses, stageTimeSeconds = 2.0)
        val exactShots = hits.toLong() + misses

        // Gross 2,500,000,000 − penalty 2,499,999,990 = 10 exact points.
        assertEquals(Int.MAX_VALUE, score.grossPoints)
        assertEquals(Int.MAX_VALUE, score.totalPenalties)
        assertEquals(10, score.rawPoints)
        assertEquals(Int.MAX_VALUE, score.maxPossiblePoints)
        assertEquals(5.0, score.hitFactor, 1e-12)
        assertEquals(hits.toDouble() / exactShots * 100.0, score.accuracyPercentage, 1e-12)
        assertEquals(10.0 / (exactShots * 5L) * 100.0, score.pointsPercentage, 1e-12)
    }

    @Test
    fun `count totals cap instead of becoming negative and factor retains full precision`() {
        val score = HitFactorScore(aHits = Int.MAX_VALUE, cHits = 1, stageTimeSeconds = 2.0)
        val exactGross = Int.MAX_VALUE.toLong() * 5L + 3L

        assertEquals(Int.MAX_VALUE, score.totalHits)
        assertEquals(Int.MAX_VALUE, score.totalShots)
        assertEquals(Int.MAX_VALUE, score.grossPoints)
        assertEquals(Int.MAX_VALUE, score.rawPoints)
        assertEquals(Int.MAX_VALUE, score.maxPossiblePoints)
        assertEquals(exactGross / 2.0, score.hitFactor, 1e-6)
        assertEquals(100.0, score.accuracyPercentage, 1e-12)
        assertTrue(score.pointsPercentage in 0.0..100.0)
    }
}
