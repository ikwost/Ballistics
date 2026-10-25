package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Test

/** Actual no-error public samples/hits retained; no fabricated covariance floor. */
class WezEllipseWiringTest {
    private val nominal = SniperBallisticsSolver.solve(
        dragModel=DragModel.G7,ballisticCoefficient=.243f,bulletWeightGrains=175f,
        calibratedMuzzleVelocityMps=800f,powderTempSensitivityFpsPerF=0f,
        totalSightHeightInches=1.5f,zeroConditions=ZeroConditions(100f),
        currentAtmosphere=AtmosphericConditions.standardSeaLevel(),
        targetInput=SniperTargetInput(distanceMeters=1000f),windBracket=WindBracket(speedAverageMps=4f))
        .copy(elevationMil=.04f,turretIncrement=TurretIncrement.MIL_TENTH)
    private val noError = WezUncertainties(0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,0f,
        aimingMethod=AimingMethod.RETICLE_HOLD,terrainClutterEnabled=false)
    private fun run(method: AimingMethod) = MonteCarloWezSimulator.simulate(nominal,1000f,
        TargetDimensions(TargetGeometryType.IPSC_A_ZONE,1f,1f),noError.copy(aimingMethod=method),4.47f,42L)
    @Test fun continuousHoldCenterWiresAllHitsInterval() {
        val result=run(AimingMethod.RETICLE_HOLD)
        assertEquals(1000,result.hitsCount)
        assertEquals(0f,result.ellipse50.semiMajorAxisCm,0f)
        assertEquals(0f,result.ellipse90.semiMinorAxisCm,0f)
        assertEquals(99.61731014136095,result.wilsonInterval.lowerBoundPercent.toDouble(),1e-5)
        assertEquals(100.0,result.wilsonInterval.upperBoundPercent.toDouble(),1e-5)
        assertEquals(100f,result.wilsonInterval.pointEstimatePercent,0f)
    }
    @Test fun fixedNegativeFourCmDialOffsetWiresZeroHitsInterval() {
        val result=run(AimingMethod.TURRET_DIAL)
        assertEquals(0,result.hitsCount)
        assertEquals(0f,result.ellipse50.semiMajorAxisCm,0f)
        assertEquals(0f,result.ellipse90.semiMinorAxisCm,0f)
        assertEquals(-4f,result.impactCoordinatesPacked[1],1e-5f)
        assertEquals(0f,result.wilsonInterval.lowerBoundPercent,0f)
        assertEquals(.3826898586390522,result.wilsonInterval.upperBoundPercent.toDouble(),1e-5)
        assertEquals(0f,result.wilsonInterval.pointEstimatePercent,0f)
    }
}
