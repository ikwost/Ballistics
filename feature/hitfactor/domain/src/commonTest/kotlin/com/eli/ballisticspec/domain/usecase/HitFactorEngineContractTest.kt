package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.HitFactorTotals
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import kotlin.test.Test
import kotlin.test.assertEquals

class HitFactorEngineContractTest {
    @Test
    fun computesPointsAndRatesFromRecordedResults() {
        val minor = HitFactorTotals(aHits = 10, cHits = 4, dHits = 2, stageTimeSeconds = 8.0)
        val major = minor.copy(powerFactor = ScoringPowerFactor.MAJOR)
        assertEquals(64, minor.rawPoints)
        assertEquals(70, major.rawPoints)
        assertEquals(8.0, minor.hitFactor)
        assertEquals(100.0, minor.accuracyPercentage)
    }

    @Test
    fun capsDisplayTotalsWithoutCappingRates() {
        val score = HitFactorTotals(aHits = Int.MAX_VALUE, stageTimeSeconds = 2.0)
        assertEquals(Int.MAX_VALUE, score.rawPoints)
        assertEquals(Int.MAX_VALUE * 5.0 / 2.0, score.hitFactor)
        assertEquals(100.0, score.pointsPercentage)
    }

    @Test
    fun floorsNetScoreAndGuardsInvalidStageTimes() {
        val score = HitFactorTotals(aHits = 1, cHits = -1, misses = 1, stageTimeSeconds = 1.0)
        assertEquals(0, score.rawPoints)
        assertEquals(2, score.totalShots)
        assertEquals(50.0, score.accuracyPercentage)
        for (time in listOf(-1.0, 0.009, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(0.0, score.copy(aHits = 10, stageTimeSeconds = time).hitFactor)
        }
    }
}
