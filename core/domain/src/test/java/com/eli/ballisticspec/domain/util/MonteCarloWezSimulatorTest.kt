package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.TargetGeometryType
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MonteCarloWezSimulatorTest {

    @Test
    fun `simulate executes 1000 passes and calculates higher hit probability at closer range`() {
        val closeSolution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 200f),
            windBracket = WindBracket(speedAverageMps = 2.0f)
        )

        val longRangeSolution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 900f),
            windBracket = WindBracket(speedAverageMps = 4.0f)
        )

        val target = TargetDimensions.forType(TargetGeometryType.CIRCULAR_GONG)
        val uncertainties = WezUncertainties(
            muzzleVelocitySdFps = 12.0f,
            rangeErrorSdPercent = 1.5f,
            windSpeedSdMps = 1.0f,
            riflePrecisionMoa = 0.60f
        )

        val resultClose = MonteCarloWezSimulator.simulate(
            nominalSolution = closeSolution,
            targetDistanceMeters = 200f,
            targetDimensions = target,
            uncertainties = uncertainties
        )

        val resultLongRange = MonteCarloWezSimulator.simulate(
            nominalSolution = longRangeSolution,
            targetDistanceMeters = 900f,
            targetDimensions = target,
            uncertainties = uncertainties
        )

        assertEquals(1000, resultClose.totalRounds)
        assertEquals(1000, resultLongRange.totalRounds)

        assertTrue("Close range hit probability must be higher than 900m", resultClose.hitProbabilityPercent > resultLongRange.hitProbabilityPercent)
        assertTrue("Close range hit probability on 12-inch gong should exceed 85%", resultClose.hitProbabilityPercent > 85.0f)
        assertTrue("Danger space should be positive", resultClose.dangerSpaceMeters > 0f)
        assertNotNull(resultLongRange.primaryMissFactor)
    }

    @Test
    fun `simulate identifies wind uncertainty as primary miss factor when wind SD is high`() {
        val solution = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 700f),
            windBracket = WindBracket(speedAverageMps = 5.0f)
        )

        val target = TargetDimensions.forType(TargetGeometryType.IPSC_A_ZONE)
        val highWindUncertainty = WezUncertainties(
            muzzleVelocitySdFps = 5.0f,
            rangeErrorSdPercent = 0.5f,
            windSpeedSdMps = 3.0f, // High wind call error
            riflePrecisionMoa = 0.40f
        )

        val result = MonteCarloWezSimulator.simulate(
            nominalSolution = solution,
            targetDistanceMeters = 700f,
            targetDimensions = target,
            uncertainties = highWindUncertainty
        )

        assertTrue("Wind should be identified as primary miss factor", result.primaryMissFactor.contains("Wind"))
    }
}
