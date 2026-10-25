package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import org.junit.Assert.*
import org.junit.Test

internal object WezSummaryFixtures {
    val nominal = SniperBallisticsSolver.solve(
        dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
        calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = 1.5f, zeroConditions = ZeroConditions(100f),
        currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
        targetInput = SniperTargetInput(distanceMeters = 1000f), windBracket = WindBracket(speedAverageMps = 10f)
    ).copy(elevationMil = 10f, windageMilAvg = 1f, linearDropCm = 100f,
        remainingVelocityFps = 2400f, remainingVelocityMach = 2f, gyroscopicStabilityFactorSg = 1.5f,
        spinDriftMil = 0f, coriolisHorizontalMil = 0f, cantErrorWindageMil = 0f,
        movingTargetLeadMil = 0f, turretIncrement = TurretIncrement.MIL_TENTH)
    val noError = WezUncertainties(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f,
        precisionBasis = PrecisionInputBasis.EXTREME_SPREAD_5_SHOT,
        aimingMethod = AimingMethod.RETICLE_HOLD, terrainClutterEnabled = false)
    val target = TargetDimensions(TargetGeometryType.IPSC_A_ZONE, 1000f, 1000f)
    fun run(u: WezUncertainties = noError, s: SniperFiringSolution = nominal,
            t: TargetDimensions = target) = MonteCarloWezSimulator.simulate(s, 1000f, t, u, 10f, 42L)
    fun shares(r: WezSimulationResult) = listOf(r.horizontalPareto.windSpeedPercent,
        r.horizontalPareto.windAnglePercent, r.horizontalPareto.cantPercent,
        r.horizontalPareto.riflePrecisionPercent, r.horizontalPareto.azimuthCoriolisPercent,
        r.verticalPareto.rangeErrorPercent, r.verticalPareto.muzzleVelocityPercent,
        r.verticalPareto.aerodynamicJumpPercent, r.verticalPareto.dragFactorPercent,
        r.verticalPareto.temperaturePercent, r.verticalPareto.pressurePercent,
        r.verticalPareto.inclinationPercent, r.verticalPareto.riflePrecisionPercent,
        r.verticalPareto.eotvosAzimuthPercent)
}

class WezVarianceSummaryBoundaryTest {
    private val f = WezSummaryFixtures
    private fun percent(expected: Double, actual: Float) = assertEquals(expected, actual.toDouble(), .002)
    private fun zeroShares(r: WezSimulationResult) { f.shares(r).forEach { assertEquals(0f, it, 0f) } }
    @Test fun zeroVarianceHasZeroSharesAndNoneDriver() {
        val r = f.run(); zeroShares(r)
        assertEquals("wez_variance_none", r.primaryMissFactor)
    }
    @Test fun fixedDialBiasIsNotStochasticVariance() {
        val r = f.run(f.noError.copy(aimingMethod = AimingMethod.TURRET_DIAL),
            f.nominal.copy(elevationMil = .04f), TargetDimensions(TargetGeometryType.IPSC_A_ZONE, 1f, 1f))
        assertEquals(0, r.hitsCount); assertEquals(-4f, r.impactCoordinatesPacked[1], 1e-5f)
        assertEquals(0f, r.ellipse90.semiMajorAxisCm, 0f); zeroShares(r)
        assertEquals("wez_variance_none", r.primaryMissFactor)
    }
    @Test fun unsampledAngleAloneCannotAcquireWindShare() {
        val a = f.run(); val b = f.run(f.noError.copy(windAngleSdDegrees = 30f))
        assertArrayEquals(a.impactCoordinatesPacked.map { it.toBits() }.toIntArray(), b.impactCoordinatesPacked.map { it.toBits() }.toIntArray())
        assertEquals(a.hitsCount, b.hitsCount); assertEquals(a.wilsonInterval, b.wilsonInterval)
        assertEquals(a.ellipse90, b.ellipse90); zeroShares(b)
        assertEquals("wez_variance_none", b.primaryMissFactor)
    }
    @Test fun windOnlyHasNoInventedAnglePartition() {
        val r = f.run(f.noError.copy(windSpeedSdMps = 1f))
        percent(100.0, r.horizontalPareto.windSpeedPercent); percent(0.0, r.horizontalPareto.windAnglePercent)
        percent(100.0, r.verticalPareto.aerodynamicJumpPercent)
        assertEquals("wez_variance_wind", r.primaryMissFactor)
    }
    @Test fun aerodynamicJumpAloneStillHasWindDriver() {
        val r = f.run(f.noError.copy(windSpeedSdMps = 1f), f.nominal.copy(windageMilAvg = 0f))
        percent(0.0, r.horizontalPareto.windSpeedPercent); percent(0.0, r.horizontalPareto.windAnglePercent)
        percent(100.0, r.verticalPareto.aerodynamicJumpPercent)
        assertEquals("wez_variance_wind", r.primaryMissFactor)
    }
    @Test fun precisionBelowOldThresholdIsActualDriver() {
        val r = f.run(f.noError.copy(riflePrecisionMoa = 1f))
        percent(100.0, r.horizontalPareto.riflePrecisionPercent); percent(100.0, r.verticalPareto.riflePrecisionPercent)
        assertEquals("wez_variance_precision", r.primaryMissFactor)
    }
    @Test fun clutterAtZeroGaussianRangeSdIsActiveRangeVariance() {
        val r = f.run(f.noError.copy(terrainClutterEnabled = true))
        percent(100.0, r.verticalPareto.rangeErrorPercent)
        assertEquals("wez_variance_range", r.primaryMissFactor)
    }
    @Test fun mixedRangePrecisionUsesIndependentMixtureVariance() {
        val r = f.run(f.noError.copy(rangeErrorSdPercent = .3f, riflePrecisionMoa = 1f, terrainClutterEnabled = true))
        percent(63.929128870997644, r.verticalPareto.rangeErrorPercent)
        percent(36.070871129002356, r.verticalPareto.riflePrecisionPercent)
        assertEquals("wez_variance_precision", r.primaryMissFactor)
    }
    @Test fun cantVerticalVarianceParticipatesInMvDenominator() {
        val r = f.run(f.noError.copy(cantErrorSdDegrees = 1f, muzzleVelocitySdFps = 41.88f))
        percent(50.0, r.verticalPareto.muzzleVelocityPercent)
        percent(100.0, r.horizontalPareto.cantPercent)
        assertEquals("wez_variance_cant", r.primaryMissFactor)
    }
    @Test fun finiteLargeMvVarianceDoesNotOverflowPrivateFloatSummary() {
        val r = f.run(f.noError.copy(muzzleVelocitySdFps = 1e23f))
        assertTrue(r.impactCoordinatesPacked.all { it.isFinite() })
        percent(100.0, r.verticalPareto.muzzleVelocityPercent)
        assertTrue(f.shares(r).all { it.isFinite() })
        assertEquals("wez_variance_muzzle_velocity", r.primaryMissFactor)
    }
    @Test fun holdDialCovarianceAndDriverAreInvariantToFixedBias() {
        val u = f.noError.copy(riflePrecisionMoa = 1f)
        val s = f.nominal.copy(elevationMil = .04f)
        val a = f.run(u, s); val b = f.run(u.copy(aimingMethod = AimingMethod.TURRET_DIAL), s)
        assertEquals(a.ellipse90.semiMajorAxisCm, b.ellipse90.semiMajorAxisCm, .002f)
        assertEquals(a.ellipse90.semiMinorAxisCm, b.ellipse90.semiMinorAxisCm, .002f)
        assertEquals(a.ellipse90.tiltAngleDegrees, b.ellipse90.tiltAngleDegrees, .001f)
        assertEquals(a.primaryMissFactor, b.primaryMissFactor)
    }
}
