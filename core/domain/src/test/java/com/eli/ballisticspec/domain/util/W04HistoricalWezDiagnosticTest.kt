// HISTORICAL DIAGNOSTIC ONLY: unchanged legacy assertions; no empirical benchmark certification.
package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class W04HistoricalWezDiagnosticTest {

    private fun create308Win731mSolution(): SniperFiringSolution {
        return SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.243f,
            bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = 792.48f, // 2600 fps
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 1.8f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 91.44f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 731.5f), // 800 yards
            windBracket = WindBracket(speedAverageMps = 4.47f, directionClockHour = 3.0f)
        )
    }

    private fun create65Creedmoor914mSolution(): SniperFiringSolution {
        return SniperBallisticsSolver.solve(
            dragModel = DragModel.G7,
            ballisticCoefficient = 0.326f,
            bulletWeightGrains = 140f,
            calibratedMuzzleVelocityMps = 826.0f, // 2710 fps
            powderTempSensitivityFpsPerF = 0f,
            totalSightHeightInches = 2.0f,
            zeroConditions = ZeroConditions(zeroDistanceMeters = 91.44f),
            currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 914.4f), // 1000 yards
            windBracket = WindBracket(speedAverageMps = 4.47f, directionClockHour = 3.0f)
        )
    }

    @Test
    fun `benchmark 1 - 308 Win 175gr SMK at 800y matches Bryan Litz WEZ benchmark range`() {
        val solution = create308Win731mSolution()
        val target = TargetDimensions.forType(TargetGeometryType.NATO_E_TYPE)
        val uncertainties = WezUncertainties(
            rangeErrorSdPercent = 1.25f,
            muzzleVelocitySdFps = 15.0f,
            windSpeedSdMps = 1.12f,
            riflePrecisionMoa = 1.0f,
            precisionBasis = PrecisionInputBasis.EXTREME_SPREAD_5_SHOT
        )

        val result = W04HistoricalWezSimulator.simulate(
            nominalSolution = solution,
            targetDistanceMeters = 731.5f,
            targetDimensions = target,
            uncertainties = uncertainties,
            randomSeed = 42L
        )

        // Bryan Litz benchmark: expected hit probability ~ 55-75% on NATO E-Type at 800y with Medium confidence
        assertTrue(
            "Hit probability was ${result.hitProbabilityPercent}%, expected between 50% and 75%",
            result.hitProbabilityPercent in 50.0f..75.0f
        )
        assertTrue("Wind should be primary miss factor", result.primaryMissFactor.contains("Wind", ignoreCase = true))

        // Wilson interval validation
        val wilson = result.wilsonInterval
        assertTrue("Wilson lower bound should be <= point estimate", wilson.lowerBoundPercent <= wilson.pointEstimatePercent)
        assertTrue("Wilson upper bound should be >= point estimate", wilson.upperBoundPercent >= wilson.pointEstimatePercent)
        assertTrue("Margin of error should be positive", wilson.marginOfErrorPercent > 0f)
    }

    @Test
    fun `benchmark 2 - 6_5 CM 140gr ELD-M at 1000y matches Bryan Litz High-Confidence WEZ range`() {
        val solution = create65Creedmoor914mSolution()
        val target = TargetDimensions.forType(TargetGeometryType.CIRCULAR_GONG)
        val uncertainties = WezUncertainties(
            rangeErrorSdPercent = 0.3f,
            muzzleVelocitySdFps = 6.0f,
            windSpeedSdMps = 0.45f,
            riflePrecisionMoa = 0.5f,
            precisionBasis = PrecisionInputBasis.EXTREME_SPREAD_5_SHOT
        )

        val result = W04HistoricalWezSimulator.simulate(
            nominalSolution = solution,
            targetDistanceMeters = 914.4f,
            targetDimensions = target,
            uncertainties = uncertainties,
            randomSeed = 42L
        )

        // Bryan Litz benchmark: expected hit probability ~ 15-30% on a 12-inch gong at 1000y under field conditions
        assertTrue(
            "Hit probability was ${result.hitProbabilityPercent}%, expected between 15% and 35%",
            result.hitProbabilityPercent in 15.0f..35.0f
        )
    }

    @Test
    fun `exact polygonal hit testing correctly rejects empty shoulder misses on NATO E-Type`() {
        val nato = TargetDimensions.forType(TargetGeometryType.NATO_E_TYPE)

        // Center hit at (0, 0)
        assertTrue("Center should be a hit", nato.isHit(0f, 0f))

        // Torso hit at (20cm, 0cm) - torso half-width is 25cm
        assertTrue("Torso hit within 25cm half-width", nato.isHit(20f, 0f))

        // Torso miss at (30cm, 0cm)
        assertFalse("Torso miss beyond 25cm half-width", nato.isHit(30f, 0f))

        // Head hit at (10cm, 40cm) - head half-width is 12.5cm, height is y in [35, 50]
        assertTrue("Head hit within 12.5cm half-width", nato.isHit(10f, 40f))

        // Empty shoulder area at (20cm, 40cm) - above shoulder cutaway where steel does not exist!
        assertFalse("Shot above shoulder cutaway must be a MISS", nato.isHit(20f, 40f))
    }

    @Test
    fun `aspect angle foreshortening reduces effective hit width on angled target`() {
        val gong = TargetDimensions.GONG_12_INCH // radius = 15.24 cm
        val angledGong = gong.copy(aspectAngleDegrees = 60.0f) // cos(60) = 0.5 -> effective half-width = 7.62 cm

        // An impact at x = 10 cm, y = 0 cm is a HIT on broadside gong (10 <= 15.24)
        assertTrue("Impact at 10cm is hit on broadside gong", gong.isHit(10f, 0f))

        // But on 60-degree angled gong, effective half-width is 7.62 cm, so x = 10 cm is a MISS!
        assertFalse("Impact at 10cm is miss on 60-degree turned gong", angledGong.isHit(10f, 0f))
    }

    @Test
    fun `Pareto decompositions sum to 100 percent and confidence ellipses are valid`() {
        val solution = create308Win731mSolution()
        val target = TargetDimensions.forType(TargetGeometryType.IPSC_A_ZONE)
        val uncertainties = WezUncertainties()

        val result = W04HistoricalWezSimulator.simulate(
            nominalSolution = solution,
            targetDistanceMeters = 500f,
            targetDimensions = target,
            uncertainties = uncertainties,
            randomSeed = 42L
        )

        val hPareto = result.horizontalPareto
        val vPareto = result.verticalPareto

        val sumH = hPareto.windSpeedPercent + hPareto.windAnglePercent + hPareto.cantPercent + hPareto.riflePrecisionPercent + hPareto.azimuthCoriolisPercent
        val sumV = vPareto.rangeErrorPercent + vPareto.muzzleVelocityPercent + vPareto.aerodynamicJumpPercent + vPareto.dragFactorPercent +
                vPareto.temperaturePercent + vPareto.pressurePercent + vPareto.inclinationPercent + vPareto.riflePrecisionPercent + vPareto.eotvosAzimuthPercent

        assertEquals(100f, sumH, 0.5f)
        assertEquals(100f, sumV, 0.5f)

        // Confidence ellipses
        val e50 = result.ellipse50
        val e90 = result.ellipse90
        assertTrue("50% ellipse semi-major axis must be positive", e50.semiMajorAxisCm > 0f)
        assertTrue("90% ellipse must be strictly larger than 50% ellipse", e90.semiMajorAxisCm > e50.semiMajorAxisCm)
        assertTrue("90% ellipse semi-minor must be strictly larger than 50% ellipse", e90.semiMinorAxisCm > e50.semiMinorAxisCm)

        // Distance curve validation
        val curve = result.distanceCurve
        assertTrue("Distance curve should contain points from 100y to 1500y", curve.size >= 50)
        assertTrue("Close range P(Hit) should be higher than long range P(Hit)", curve.first().hitProbabilityPercent >= curve.last().hitProbabilityPercent)
    }
}
