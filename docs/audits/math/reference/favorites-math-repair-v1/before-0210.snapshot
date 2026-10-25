package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import org.junit.Assert.*
import org.junit.Test

/** Independent Rayleigh/Binomial software-model check; no field accuracy claim. */
class WezRayleighReferenceTest {
    @Test fun pureMechanicalCircularHitsMatchPredeclaredRayleighBandAndRepeatSeed() {
        val nominal = SniperBallisticsSolver.solve(
            dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.5f, zeroConditions = ZeroConditions(100f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 1000f),
            windBracket = WindBracket(speedAverageMps = 4f)
        ).copy(remainingVelocityMach = 2f, gyroscopicStabilityFactorSg = 1.5f)
        val uncertainty = WezUncertainties(
            muzzleVelocitySdFps = 0f, rangeErrorSdPercent = 0f, windSpeedSdMps = 0f,
            windAngleSdDegrees = 0f, riflePrecisionMoa = 3.02f, cantErrorSdDegrees = 0f,
            downrangeWindSdMps = 0f, ballisticCoefficientSdPercent = 0f,
            powderTempSdFahrenheit = 0f, stationPressureSdHpa = 0f,
            inclinationSdDegrees = 0f, azimuthSdDegrees = 0f,
            precisionBasis = PrecisionInputBasis.EXTREME_SPREAD_5_SHOT,
            aimingMethod = AimingMethod.RETICLE_HOLD, targetAspectAngleDegrees = 0f,
            terrainClutterEnabled = false
        )
        // Per-coordinate sigma=29.0888cm; r=sigma, p=1-exp(-.5)=.3934693402873666.
        // Seed42/N1000 inclusive343..445 frozen before observing production counts.
        val target = TargetDimensions(TargetGeometryType.CIRCULAR_GONG, 58.1776f, 58.1776f, true)
        fun run() = MonteCarloWezSimulator.simulate(nominal, 1000f, target, uncertainty, 4.47f, 42L)
        val first = run()
        val repeat = run()
        println("W05_RAYLEIGH seed=42 n=${first.totalRounds} hits=${first.hitsCount} probability_pct=${first.hitProbabilityPercent} sigma_cm=29.0888 radius_cm=29.0888 analytical_p=.3934693402873666 predeclared_hits=343..445")
        assertEquals(1000, first.totalRounds)
        assertTrue("Rayleigh/Binomial predeclared count band: ${first.hitsCount}", first.hitsCount in 343..445)
        assertEquals(first.hitsCount, repeat.hitsCount)
        assertArrayEquals(first.impactCoordinatesPacked, repeat.impactCoordinatesPacked, 0f)
    }
}
