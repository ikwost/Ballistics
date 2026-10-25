package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ScoringPowerFactor
import org.junit.Assert.assertEquals
import org.junit.Test

class HitFactorUseCasesTest {
    private val calculate = CalculateHitFactorUseCase()
    private val tactical = CalculateTacticalBreakEvenUseCase()

    @Test
    fun `tactical delta retains exact point difference when public totals cap`() {
        val minor = calculate(
            powerFactor = ScoringPowerFactor.MINOR,
            aHits = 500_000_000,
            cHits = 1,
            stageTimeSeconds = 2.0
        )
        val major = minor.copy(powerFactor = ScoringPowerFactor.MAJOR)
        assertEquals(Int.MAX_VALUE, minor.rawPoints)
        assertEquals(Int.MAX_VALUE, major.rawPoints)

        val minorAnalysis = tactical(minor)
        val majorAnalysis = tactical(major)
        assertEquals(1, minorAnalysis.majorVsMinorDeltaPoints)
        assertEquals(.5, minorAnalysis.majorVsMinorDeltaHitFactor, 1e-12)
        assertEquals(1, majorAnalysis.majorVsMinorDeltaPoints)
        assertEquals(.5, majorAnalysis.majorVsMinorDeltaHitFactor, 1e-12)
    }

    @Test
    fun `tactical delta subtracts floored net scores after penalties`() {
        val major = calculate(
            powerFactor = ScoringPowerFactor.MAJOR,
            aHits = 5, cHits = 1, dHits = 1,
            misses = 1, noShoots = 1, procedurals = 1,
            stageTimeSeconds = 2.0
        )
        assertEquals(1, major.rawPoints)
        assertEquals(0, major.copy(powerFactor = ScoringPowerFactor.MINOR).rawPoints)

        val analysis = tactical(major)
        assertEquals(1, analysis.majorVsMinorDeltaPoints)
        assertEquals(.5, analysis.majorVsMinorDeltaHitFactor, 1e-12)
    }
}
