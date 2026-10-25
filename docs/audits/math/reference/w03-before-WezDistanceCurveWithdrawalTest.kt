package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.CalculateWezDistanceCurveUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class WezDistanceCurveWithdrawalTest {
    private fun nominal(range: Float, velocity: Float, bc: Float) = SniperBallisticsSolver.solve(
        dragModel = DragModel.G7, ballisticCoefficient = bc, bulletWeightGrains = 175f,
        calibratedMuzzleVelocityMps = velocity, powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = 1.5f, zeroConditions = ZeroConditions(100f),
        currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
        targetInput = SniperTargetInput(distanceMeters = range), windBracket = WindBracket(speedAverageMps = 4f))

    @Test fun publicCurveDoesNotPublishUnsupportedPhysicalPredictions() = runTest {
        val useCase = CalculateWezDistanceCurveUseCase(StandardTestDispatcher(testScheduler))
        for (solution in listOf(nominal(200f, 800f, .243f), nominal(900f, 650f, .18f))) {
            assertTrue(MonteCarloWezSimulator.calculateDistanceCurve(solution, TargetDimensions.GONG_12_INCH, WezUncertainties()).isEmpty())
            assertTrue(useCase(solution, TargetDimensions.GONG_12_INCH).isEmpty())
        }
    }

    @Test fun simulationAndPublicUseCaseKeepScatterAndStatisticsWithoutCurve() = runTest {
        val solution = nominal(500f, 800f, .243f)
        val direct = MonteCarloWezSimulator.simulate(solution, 500f, TargetDimensions.GONG_12_INCH, WezUncertainties())
        val routed = SimulateWezHitProbabilityUseCase(StandardTestDispatcher(testScheduler))(solution, 500f, TargetDimensions.GONG_12_INCH)
        for (result in listOf(direct, routed)) {
            assertEquals(1000, result.totalRounds)
            assertEquals(2000, result.impactCoordinatesPacked.size)
            assertTrue(result.impactCoordinatesPacked.all { it.isFinite() })
            assertTrue(result.hitProbabilityPercent.isFinite())
            assertTrue(result.elevationSpreadCm > 0f)
            assertTrue(result.windageSpreadCm > 0f)
            assertTrue(result.distanceCurve.isEmpty())
        }
    }
}
