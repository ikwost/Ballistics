package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BallisticsCrossTargetParityTest {

    @Test
    fun sniperSolver308And65CreedmoorAreDeterministicAndPhysical() {
        val zero = ZeroConditions(zeroDistanceMeters = 91.44f, temperatureCelsius = 15f, stationPressureHpa = 1013.25f)
        val atm = AtmosphericConditions.standardSeaLevel()
        val wind = WindBracket(speedAverageMps = 4.47f, speedGustMps = 6.70f, directionClockHour = 3.0f, directionDegrees = 90.0f)

        val sol308A = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 792.48f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = zero,
            currentAtmosphere = atm,
            targetInput = SniperTargetInput(distanceMeters = 731.52f),
            windBracket = wind,
            barrelTwistInches = 10.0f,
            bulletLengthInches = 1.24f,
            caliberDiameterInches = 0.308f,
            turretIncrement = TurretIncrement.MIL_TENTH
        )
        val sol308B = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 792.48f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = zero,
            currentAtmosphere = atm,
            targetInput = SniperTargetInput(distanceMeters = 731.52f),
            windBracket = wind,
            barrelTwistInches = 10.0f,
            bulletLengthInches = 1.24f,
            caliberDiameterInches = 0.308f,
            turretIncrement = TurretIncrement.MIL_TENTH
        )
        assertEquals(sol308A.elevationMil, sol308B.elevationMil)
        assertEquals(sol308A.windageMilAvg, sol308B.windageMilAvg)
        assertTrue(sol308A.elevationMil in 5.0f..12.0f)
        assertTrue(sol308A.flightTimeSeconds > 0.8f)

        val sol65 = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.326f,
            bulletWeightGrains = 140f,
            calibratedMuzzleVelocityMps = 825.0f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = zero,
            currentAtmosphere = atm,
            targetInput = SniperTargetInput(distanceMeters = 914.4f),
            windBracket = wind,
            barrelTwistInches = 8.0f,
            bulletLengthInches = 1.385f,
            caliberDiameterInches = 0.264f,
            turretIncrement = TurretIncrement.MIL_TENTH
        )
        assertTrue(sol65.elevationMil in 5.0f..12.0f)
        assertTrue(sol65.gyroscopicStabilityFactorSg > 1.2f)
    }

    @Test
    fun trajectoryMathAndBallisticMathPreservePortableValues() {
        val result = BallisticTrajectoryMath.calculateTrajectory(
            BallisticTrajectoryParams(ammoPreset = AmmoTrajectoryPreset.WIN_308_M118LR)
        )
        assertTrue(result.points.isNotEmpty())
        assertTrue(result.denseCurvePoints.isNotEmpty())
        assertTrue(VectorBallisticsEngine.getDragCoefficient(1.5f, DragModel.G7) > 0f)

        val spread = BallisticMath.calculateExtremeSpread(
            impacts = listOf(
                BulletImpact("1", PointF(0f, 0f)),
                BulletImpact("2", PointF(104.719755f, 0f))
            ),
            pixelsPerInch = 100f,
            distanceYards = 100f
        )
        assertTrue(abs(spread.extremeSpreadMOA - 1.0f) < 0.005f)
        assertEquals("12.35", 12.345f.roundToDecimals(2))

        val g0 = ShotGroupDomainFactory.createInitialGroup()
        val g1 = assertNotNull(ShotGroupDomainFactory.createNextGroup(1))
        assertTrue(g0.id.isNotBlank() && g1.id.isNotBlank())
        assertNotEquals(g0.id, g1.id)
        assertEquals("A", g0.name)
        assertEquals("B", g1.name)
    }

    @Test
    fun wezSimulationIsBitExactForSeed42() {
        val nominal = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 792.48f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 731.52f),
            windBracket = WindBracket(),
            barrelTwistInches = 10.0f,
            bulletLengthInches = 1.24f,
            caliberDiameterInches = 0.308f
        )

        val run1 = MonteCarloWezSimulator.simulate(
            nominalSolution = nominal,
            targetDistanceMeters = 731.52f,
            targetDimensions = TargetDimensions.NATO_E,
            uncertainties = WezUncertainties(),
            randomSeed = 42L
        )
        val run2 = MonteCarloWezSimulator.simulate(
            nominalSolution = nominal,
            targetDistanceMeters = 731.52f,
            targetDimensions = TargetDimensions.NATO_E,
            uncertainties = WezUncertainties(),
            randomSeed = 42L
        )
        assertEquals(run1.hitsCount, run2.hitsCount)
        assertEquals(run1.hitProbabilityPercent, run2.hitProbabilityPercent)
        assertEquals(run1.ellipse50, run2.ellipse50)
        assertEquals(run1.ellipse90, run2.ellipse90)
        assertTrue(run1.hitsCount in 1..1000)
    }

    @Test
    fun portableCancellationPropagatesFromSniperAndWezUseCases() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val sniperUseCase = CalculateSniperSolutionUseCase(dispatcher)
        val wezUseCase = SimulateWezHitProbabilityUseCase(dispatcher)

        val cancelledJob = Job().apply { cancel() }
        var sniperCancelled = false
        val t1 = launch(cancelledJob, start = CoroutineStart.UNDISPATCHED) {
            try {
                sniperUseCase(
                    dragModel = DragModel.G7,
                    ballisticCoefficient = 0.243f,
                    bulletWeightGrains = 175f,
                    calibratedMuzzleVelocityMps = 792.48f,
                    powderTempSensitivityFpsPerF = 0f,
                    totalSightHeightInches = 1.5f,
                    zeroConditions = ZeroConditions(),
                    currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
                    targetInput = SniperTargetInput(distanceMeters = 731.52f),
                    windBracket = WindBracket()
                )
            } catch (_: CancellationException) {
                sniperCancelled = true
            }
        }
        t1.join()
        assertTrue(sniperCancelled)

        val nominal = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 792.48f,
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f,
            zeroConditions = ZeroConditions(),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 731.52f),
            windBracket = WindBracket()
        )
        var wezCancelled = false
        val t2 = launch(Job().apply { cancel() }, start = CoroutineStart.UNDISPATCHED) {
            try {
                wezUseCase(nominal, 731.52f, TargetDimensions.NATO_E)
            } catch (_: CancellationException) {
                wezCancelled = true
            }
        }
        t2.join()
        assertTrue(wezCancelled)
    }
}
