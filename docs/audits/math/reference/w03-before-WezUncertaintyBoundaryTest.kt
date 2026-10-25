package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import java.util.Random
import kotlin.math.sqrt
import org.junit.Assert.*
import org.junit.Test

class WezUncertaintyBoundaryTest {
    private val solution = SniperBallisticsSolver.solve(
        dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
        calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = 1.5f, zeroConditions = ZeroConditions(100f),
        currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
        targetInput = SniperTargetInput(distanceMeters = 1000f), windBracket = WindBracket(speedAverageMps = 10f)
    ).copy(windageMilAvg = 1.5f, cantErrorWindageMil = .25f, spinDriftMil = 1f,
        coriolisHorizontalMil = .5f, movingTargetLeadMil = .75f)
    private val windOnly = WezUncertainties(0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f,
        aimingMethod = AimingMethod.RETICLE_HOLD)
    private fun simulate(s: SniperFiringSolution = solution, u: WezUncertainties = windOnly,
        w: Float = 10f, range: Float = 1000f, target: TargetDimensions = TargetDimensions.IPSC_A) =
        MonteCarloWezSimulator.simulate(s, range, target, u, w, 42L)
    private fun rejects(block: () -> Unit) {
        try { block(); fail("Unsupported input must reject") } catch (_: IllegalArgumentException) { }
    }

    @Test fun isolatedSignedWindSensitivityDrivesActualSamples() {
        // Independent geometry: pure wind = 1.5 - .75 - .25 + 1 + .5 = 2 MIL.
        val result = simulate()
        val random = Random(42L)
        repeat(1000) { i ->
            random.nextGaussian(); random.nextGaussian()
            val windDraw = random.nextGaussian().toFloat()
            repeat(8) { random.nextGaussian() }
            val observed = result.impactCoordinatesPacked[2 * i].toDouble() / (100 * windDraw * sqrt(.60))
            assertEquals("dX/dW at sample $i", .20000026666709333, observed, 1e-6)
        }
    }
    @Test fun compensatingNonwindTermsLeaveWindSamplesInvariant() {
        val baseline = simulate().impactCoordinatesPacked
        val variants = listOf(
            solution.copy(windageMilAvg = 9.5f, movingTargetLeadMil = 8.75f),
            solution.copy(windageMilAvg = -2.5f, spinDriftMil = 5f),
            solution.copy(windageMilAvg = 3.5f, cantErrorWindageMil = 2.25f),
            solution.copy(windageMilAvg = -1.5f, coriolisHorizontalMil = 3.5f)
        )
        variants.forEach { s ->
            val actual = simulate(s).impactCoordinatesPacked
            baseline.indices.forEach { assertEquals("coordinate $it", baseline[it], actual[it], 1e-4f) }
        }
    }
    @Test fun suppliedWindInverseScalesHorizontalCoordinatesWithoutFloor() {
        val a = simulate(w = .2f).impactCoordinatesPacked
        val b = simulate(w = .4f).impactCoordinatesPacked
        a.indices.step(2).forEach { assertEquals(a[it], b[it] * 2f, 1e-3f) }
    }
    @Test fun oneMeterRangeUsesActualDistanceInWindGeometry() {
        val result = simulate(range = 1f)
        val random = Random(42L)
        repeat(1000) { i ->
            random.nextGaussian(); random.nextGaussian()
            val windDraw = random.nextGaussian().toFloat()
            repeat(8) { random.nextGaussian() }
            val observed = result.impactCoordinatesPacked[2 * i].toDouble() / (100 * windDraw * sqrt(.60))
            assertEquals("one-meter dX/dW at sample $i", .00020000026666709333, observed, 1e-9)
        }
    }
    @Test fun recoveredAnglesOutsideDisplacementPrincipalBranchReject() {
        // Zero nonwind terms so the supplied total is the recovered wind angle.
        val s = solution.copy(movingTargetLeadMil = 0f, cantErrorWindageMil = 0f,
            spinDriftMil = 0f, coriolisHorizontalMil = 0f)
        listOf(Math.PI * 1000, -Math.PI * 1000).forEach { angle ->
            rejects { simulate(s.copy(windageMilAvg = angle.toFloat())) }
        }
    }
    @Test fun nearestFloatPoleAndOutwardAnglesReject() {
        val s = solution.copy(movingTargetLeadMil = 0f, cantErrorWindageMil = 0f,
            spinDriftMil = 0f, coriolisHorizontalMil = 0f)
        // Nearest Float MIL is outside the real pole; outward neighbors stay unsupported.
        val poleMil = (Math.PI * 500).toFloat()
        assertTrue(poleMil.toDouble() / 1000 >= Math.PI / 2)
        listOf(poleMil, Math.nextUp(poleMil), -poleMil, Math.nextDown(-poleMil)).forEach {
            rejects { simulate(s.copy(windageMilAvg = it), windOnly.copy(windSpeedSdMps = .001f)) }
        }
    }
    @Test fun signedAnglesInsideBranchPreserveActualDisplacement() {
        val s = solution.copy(movingTargetLeadMil = 0f, cantErrorWindageMil = 0f,
            spinDriftMil = 0f, coriolisHorizontalMil = 0f)
        // 0.01 rad inside the pole keeps this fixture within the current Float covariance range.
        val angleMil = ((Math.PI / 2 - .01) * 1000).toFloat()
        val expectedCoefficient = 1000 * kotlin.math.tan(angleMil.toDouble() / 1000) / 10
        val positive = simulate(s.copy(windageMilAvg = angleMil), windOnly.copy(windSpeedSdMps = .001f))
        val negative = simulate(s.copy(windageMilAvg = -angleMil), windOnly.copy(windSpeedSdMps = .001f))
        val random = Random(42L)
        repeat(1000) { i ->
            random.nextGaussian(); random.nextGaussian()
            val windDraw = random.nextGaussian().toFloat()
            repeat(8) { random.nextGaussian() }
            val observed = positive.impactCoordinatesPacked[2 * i].toDouble() /
                (100 * windDraw * sqrt(.60) * .001f)
            assertEquals("near-branch sample $i", expectedCoefficient, observed, .003)
            assertEquals(-positive.impactCoordinatesPacked[2 * i], negative.impactCoordinatesPacked[2 * i], .001f)
        }
    }
    @Test fun signedWindRemainsSigned() {
        val positive = simulate().impactCoordinatesPacked
        val negative = simulate(solution.copy(windageMilAvg = -2.5f)).impactCoordinatesPacked
        positive.indices.step(2).forEach { assertEquals(-positive[it], negative[it], 1e-4f) }
    }
    @Test fun everyStandardDeviationRejectsNegativeAndNonfiniteValues() {
        val fields: List<(Float) -> WezUncertainties> = listOf(
            { windOnly.copy(muzzleVelocitySdFps = it) }, { windOnly.copy(rangeErrorSdPercent = it) },
            { windOnly.copy(windSpeedSdMps = it) }, { windOnly.copy(windAngleSdDegrees = it) },
            { windOnly.copy(riflePrecisionMoa = it) }, { windOnly.copy(cantErrorSdDegrees = it) },
            { windOnly.copy(downrangeWindSdMps = it) }, { windOnly.copy(ballisticCoefficientSdPercent = it) },
            { windOnly.copy(powderTempSdFahrenheit = it) }, { windOnly.copy(stationPressureSdHpa = it) },
            { windOnly.copy(inclinationSdDegrees = it) }, { windOnly.copy(azimuthSdDegrees = it) })
        fields.forEach { field -> listOf(-1f, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach { v ->
            rejects { simulate(u = field(v)) }
        } }
    }
    @Test fun usedNominalFieldsMustBeFiniteAndPhysicalDimensionsPositive() {
        listOf<(Float) -> SniperFiringSolution>(
            { solution.copy(elevationMil = it) }, { solution.copy(linearDropCm = it) },
            { solution.copy(windageMilAvg = it) }, { solution.copy(remainingVelocityFps = it) },
            { solution.copy(remainingVelocityMach = it) }, { solution.copy(gyroscopicStabilityFactorSg = it) },
            { solution.copy(cantErrorWindageMil = it) }, { solution.copy(spinDriftMil = it) },
            { solution.copy(coriolisHorizontalMil = it) }, { solution.copy(movingTargetLeadMil = it) }
        ).forEach { field -> listOf(Float.NaN, Float.POSITIVE_INFINITY).forEach { rejects { simulate(field(it)) } } }
        listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY).forEach { v ->
            rejects { simulate(range = v) }; rejects { simulate(target = TargetDimensions.IPSC_A.copy(widthCm = v)) }
            rejects { simulate(target = TargetDimensions.IPSC_A.copy(heightCm = v)) }
        }
        rejects { simulate(target = TargetDimensions.IPSC_A.copy(aspectAngleDegrees = Float.NaN)) }
        rejects { simulate(solution.copy(remainingVelocityFps = 0f)) }
        rejects { simulate(solution.copy(remainingVelocityMach = -1f)) }
        rejects { simulate(solution.copy(gyroscopicStabilityFactorSg = 0f)) }
    }
    @Test fun zeroWindOnlyAllowedWhenAllWindUncertaintyIsAbsent() {
        rejects { simulate(w = 0f) }
        rejects { simulate(w = -1f) }; rejects { simulate(w = Float.NaN) }; rejects { simulate(w = Float.POSITIVE_INFINITY) }
        val calm = windOnly.copy(windSpeedSdMps = 0f)
        assertTrue(simulate(u = calm, w = 0f).impactCoordinatesPacked.all { it == 0f })
        rejects { simulate(u = calm.copy(windAngleSdDegrees = 1f), w = 0f) }
        rejects { simulate(u = calm.copy(downrangeWindSdMps = 1f), w = 0f) }
        assertTrue(simulate().impactCoordinatesPacked.all { it.isFinite() })
    }
    @Test fun finiteOverflowMustRejectRatherThanPublishNonfiniteMetrics() {
        rejects { simulate(u = windOnly.copy(windSpeedSdMps = Float.MAX_VALUE)) }
        rejects { simulate(u = windOnly.copy(rangeErrorSdPercent = Float.MAX_VALUE)) }
        rejects { simulate(u = windOnly.copy(riflePrecisionMoa = Float.MAX_VALUE)) }
        rejects { simulate(solution.copy(linearDropCm = Float.MAX_VALUE), windOnly.copy(muzzleVelocitySdFps = Float.MAX_VALUE)) }
        rejects { simulate(w = Float.MIN_VALUE) }
    }
    @Test fun fixedSeedIsDeterministicAndFinite() {
        assertEquals(simulate(), simulate())
        assertTrue(simulate().impactCoordinatesPacked.all { it.isFinite() })
    }
}
