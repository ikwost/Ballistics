package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import org.junit.Assert.*
import org.junit.Test

/** Public simulation admission, independent of Canvas and direct predicate tests. */
class WezTargetBoundaryTest {
    private val nominal = SniperBallisticsSolver.solve(
        dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
        calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = 1.5f, zeroConditions = ZeroConditions(100f),
        currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
        targetInput = SniperTargetInput(distanceMeters = 900f), windBracket = WindBracket(speedAverageMps = 4f))
    private val uncertainty = WezUncertainties(muzzleVelocitySdFps = 12f, rangeErrorSdPercent = 1.5f,
        windSpeedSdMps = 1f, riflePrecisionMoa = .6f)
    private fun simulate(target: TargetDimensions) =
        MonteCarloWezSimulator.simulate(nominal,900f,target,uncertainty,4.47f,42L)
    private fun rejects(target: TargetDimensions) {
        try { simulate(target); fail("Unsupported target must reject before publishing samples") }
        catch (_: IllegalArgumentException) { }
    }
    @Test fun positiveEdgeOnAspectRejects() = rejects(TargetDimensions.IPSC_FULL.copy(aspectAngleDegrees = 90f))
    @Test fun negativeEdgeOnAspectRejects() = rejects(TargetDimensions.IPSC_FULL.copy(aspectAngleDegrees = -90f))
    @Test fun BeyondEdgeOnAspectRejects() {
        rejects(TargetDimensions.NATO_E.copy(aspectAngleDegrees = 180f))
        rejects(TargetDimensions.NATO_E.copy(aspectAngleDegrees = -180f))
    }
    @Test fun nonfiniteAspectRejects() {
        for (aspect in listOf(Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY))
            rejects(TargetDimensions.GONG_12_INCH.copy(aspectAngleDegrees = aspect))
    }
    @Test fun unsupportedDimensionsReject() {
        for (value in listOf(0f,-1f,Float.NaN,Float.POSITIVE_INFINITY,Float.NEGATIVE_INFINITY)) {
            rejects(TargetDimensions.IPSC_A.copy(widthCm = value))
            rejects(TargetDimensions.IPSC_A.copy(heightCm = value))
        }
    }
    @Test fun supportedSignedAspectPublishesFiniteSamples() {
        for (aspect in listOf(-89.9f,-60f,0f,60f,89.9f)) {
            val result=simulate(TargetDimensions.IPSC_FULL.copy(aspectAngleDegrees = aspect))
            assertEquals(2000,result.impactCoordinatesPacked.size)
            assertTrue(result.impactCoordinatesPacked.all { it.isFinite() })
        }
    }
}
