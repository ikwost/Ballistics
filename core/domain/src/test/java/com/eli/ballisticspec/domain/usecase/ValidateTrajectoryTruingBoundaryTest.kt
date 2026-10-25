package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ValidateTrajectoryTruingBoundaryTest {
    private val useCase = ValidateTrajectoryTruingUseCase()

    @Test
    fun metricVelocityTagKeeps800MetersPerSecondAndReportsItsFpsEquivalent() = runTest {
        val profile = profile().copy(
            velocityFps = "800",
            velocityUnitName = VelocityUnit.METERS_PER_SECOND.name
        )
        val result = useCase(input(profile))
        assertEquals(800f, result.originalVelocityMps, 0.0001f)
        assertEquals(2624.6719f, result.originalVelocityFps, 0.001f)
    }

    @Test
    fun metricZeroDistanceIsUsedAsMetersInForwardSelfConsistency() = runTest {
        val profile = profile().copy(distanceUnitName = "METERS", zeroDistanceYards = 100f)
        val observedMil = forwardElevation(profile, velocityMps = 792.48f, zeroMeters = 100f, sightInches = 1.5f)
        val result = useCase(input(profile).copy(observedElevationMil = observedMil))
        assertTrue(result.isConverged)
        assertTrue(abs(result.simulatedElevationMil - observedMil) < 0.005f)
        assertTrue(abs(result.truedVelocityMps - 792.48f) < 5f)
    }

    @Test
    fun ar15RiserSightHeightParticipatesInForwardSelfConsistency() = runTest {
        val profile = profile().copy(gunTypeName = "AR15", riserHeightInches = 0.5f)
        val observedMil = forwardElevation(profile, velocityMps = 792.48f, zeroMeters = 91.44f, sightInches = 3.1f)
        val result = useCase(input(profile).copy(observedElevationMil = observedMil))
        assertTrue(result.isConverged)
        assertTrue(abs(result.simulatedElevationMil - observedMil) < 0.005f)
        assertTrue(abs(result.truedVelocityMps - 792.48f) < 5f)
    }

    @Test
    fun clickObservationUsesTrueRatioButPhysicalMilAndMoaKeepPrecedence() = runTest {
        val profile = profile().copy(trueClickValueRatio = 1.05f)
        val clickInput = input(profile).copy(
            observedElevationClicks = 40,
            observedElevationMil = null,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            mode = TruingMode.BALLISTIC_COEFFICIENT
        )
        val clicks = useCase(clickInput)
        assertEquals(3.0543233f, clicks.targetElevationMil, 0.000001f)

        val mil = useCase(clickInput.copy(observedElevationMil = 1.5f, observedElevationMoa = 3.43775f))
        assertEquals(1.5f, mil.targetElevationMil, 0.000001f)
        val moa = useCase(clickInput.copy(observedElevationMoa = 3.43775f))
        assertEquals(1f, moa.targetElevationMil, 0.000001f)
    }

    @Test
    fun zeroOrNonfiniteRangeIsRejectedBeforeSolving() = runTest {
        expectInvalid(input(profile()).copy(targetDistanceMeters = 0f))
        expectInvalid(input(profile()).copy(targetDistanceMeters = Float.NaN))
        expectInvalid(input(profile()).copy(targetDistanceMeters = Float.POSITIVE_INFINITY))
    }

    @Test
    fun nonfiniteSelectedObservationIsRejectedBeforeSolving() = runTest {
        expectInvalid(input(profile()).copy(observedElevationMil = Float.NaN))
        expectInvalid(input(profile()).copy(observedElevationMil = Float.POSITIVE_INFINITY))
    }

    @Test
    fun nonfiniteProfileAndAtmosphereAreRejectedBeforeForwardClamps() = runTest {
        expectInvalid(input(profile().copy(ballisticCoefficient = Float.NaN)))
        expectInvalid(input(profile().copy(velocityFps = "NaN")))
        expectInvalid(input(profile().copy(bulletGrain = "Infinity")))
        expectInvalid(input(profile().copy(trueClickValueRatio = Float.NaN)))
        expectInvalid(input(profile()).copy(atmosphere = AtmosphericConditions(stationPressureHpa = Float.NaN)))
    }

    @Test
    fun blankAndWhitespaceLegacyBulletWeightRetainTheTruing168GrainDefault() = runTest {
        val explicit = useCase(input(profile().copy(bulletGrain = "168")))
        for (legacy in listOf("", "   ")) {
            val result = useCase(input(profile().copy(bulletGrain = legacy)))
            assertEquals(explicit.simulatedElevationMil, result.simulatedElevationMil, 0.000001f)
            assertEquals(explicit.truedVelocityMps, result.truedVelocityMps, 0.000001f)
            assertEquals(explicit.isConverged, result.isConverged)
        }
        expectInvalid(input(profile().copy(bulletGrain = "not-a-weight")))
    }

    @Test
    fun impossibleObservationNeverBecomesUsableConvergence() = runTest {
        val result = useCase(input(profile()).copy(observedElevationMil = 1_000_000f))
        assertFalse(result.isConverged)
    }

    @Test
    fun finiteVelocityEndpointRootsAreAcceptedAndBeyondBothEndpointsIsNot() = runTest {
        val profile = profile()
        for (velocity in listOf(300f, 1500f)) {
            val observed = forwardElevation(profile, velocity, 91.44f, 1.5f)
            val result = useCase(input(profile).copy(observedElevationMil = observed))
            assertTrue("Endpoint $velocity should be a usable root", result.isConverged)
            assertTrue(abs(result.simulatedElevationMil - observed) < 0.005f)
        }
        assertFalse(useCase(input(profile).copy(observedElevationMil = -1_000_000f)).isConverged)
    }

    @Test
    fun finiteBcEndpointAndInteriorForwardObservationsHaveSmallResidual() = runTest {
        val profile = profile()
        for (bc in listOf(0.05f, 0.7f, 1.5f)) {
            val observed = forwardElevation(profile, 792.48f, 91.44f, 1.5f, bc)
            val result = useCase(input(profile).copy(
                observedElevationMil = observed,
                mode = TruingMode.BALLISTIC_COEFFICIENT
            ))
            assertTrue("BC $bc should be a usable root", result.isConverged)
            assertTrue(result.truedBc.isFinite() && result.truedBc in 0.05f..1.5f)
            assertTrue(abs(result.simulatedElevationMil - observed) < 0.005f)
        }
    }

    @Test
    fun nominalZeroRangeWeakResponseCannotIdentifyAnArbitraryVelocity() = runTest {
        // Conservative supported-calibration policy: default moist live and SIMPLE dry zero
        // are not asserted to be identical physical atmospheres.
        val result = useCase(input(profile()).copy(targetDistanceMeters = 91.44f, observedElevationMil = 0f))
        assertFalse(result.isConverged)
    }

    private suspend fun expectInvalid(input: TruingInput) {
        var rejected = false
        try {
            useCase(input)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Expected invalid truing input to be rejected", rejected)
    }

    private fun input(profile: ShootingProfile) = TruingInput(
        profile = profile,
        targetDistanceMeters = 300f,
        observedElevationMil = 1.3f,
        turretIncrement = TurretIncrement.MIL_TENTH,
        mode = TruingMode.MUZZLE_VELOCITY
    )

    private fun profile() = ShootingProfile(
        id = "w01-regression",
        title = ".308 Win",
        distanceYards = 100f,
        caliberName = "308_WIN",
        unitSymbol = "INCHES",
        turretIncrementName = "MIL_TENTH",
        rifleName = "Fixture Rifle",
        bulletGrain = "168",
        velocityFps = "2600",
        ballisticCoefficient = 0.462f,
        zeroDistanceYards = 100f,
        gunTypeName = "BOLT_ACTION"
    )

    private fun forwardElevation(
        profile: ShootingProfile,
        velocityMps: Float,
        zeroMeters: Float,
        sightInches: Float,
        bc: Float = profile.ballisticCoefficient
    ): Float = SniperBallisticsSolver.solve(
        dragModel = DragModel.G1,
        ballisticCoefficient = bc,
        bulletWeightGrains = 168f,
        calibratedMuzzleVelocityMps = velocityMps,
        powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = sightInches,
        zeroConditions = ZeroConditions(zeroDistanceMeters = zeroMeters),
        currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
        targetInput = SniperTargetInput(distanceMeters = 300f),
        windBracket = WindBracket(speedAverageMps = 0f, speedGustMps = 0f),
        turretIncrement = TurretIncrement.MIL_TENTH
    ).elevationMil
}
