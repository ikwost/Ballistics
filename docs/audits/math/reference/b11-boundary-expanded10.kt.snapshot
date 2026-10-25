package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

/** Fixed representability/fallback controls; not a physical ammunition accuracy reference. */
class BallisticEnergyBoundaryTest {
    private fun params(grains: Float, preset: AmmoTrajectoryPreset = AmmoTrajectoryPreset.WIN_308_M118LR) =
        BallisticTrajectoryParams(ammoPreset = preset, muzzleVelocityMps = 800f,
            ballisticCoefficientG1 = .5f, sightHeightInches = 1.5f, zeroDistance = 100f,
            unitSystem = MeasurementUnitSystem.METRIC, customDistances = listOf(175f), bulletWeightGrains = grains)

    @Test fun infiniteRawGrainRejectsBeforePublishingRows() = rejects {
        BallisticTrajectoryMath.calculateTrajectory(params(Float.POSITIVE_INFINITY))
    }
    @Test fun finiteGrainWithUnrepresentableEnergyRejects() = rejects {
        BallisticTrajectoryMath.calculateTrajectory(params(1e38f))
    }
    @Test fun hugeButRepresentableSoftwareControlRemainsFinite() {
        val result = BallisticTrajectoryMath.calculateTrajectory(params(1e30f))
        assertTrue(result.points.isNotEmpty())
        assertTrue(result.points.all { it.energyJoules.isFinite() && it.energyJoules > 0f })
    }
    @Test fun ordinaryRequiredRawGrainRemainsFinite() {
        val result = BallisticTrajectoryMath.calculateTrajectory(params(2f))
        assertTrue(result.points.all { it.energyJoules.isFinite() && it.energyJoules > 0f })
    }
    @Test fun win308FallbacksPreserveExactEnergyBits() = fallback(AmmoTrajectoryPreset.WIN_308_M118LR, 175f)
    @Test fun rimfireFallbacksPreserveExactEnergyBits() = fallback(AmmoTrajectoryPreset.RIMFIRE_22LR, 40f)

    @Test fun massScalingPreservesEveryNonenergyRowAndDensePoint() {
        val heavy = BallisticTrajectoryMath.calculateTrajectory(params(175f))
        val light = BallisticTrajectoryMath.calculateTrajectory(params(40f))
        assertEquals(heavy.denseCurvePoints, light.denseCurvePoints)
        assertEquals(heavy.points.size, light.points.size)
        heavy.points.zip(light.points).forEach { (a, b) ->
            assertEquals(a.copy(energyJoules = 0f), b.copy(energyJoules = 0f))
            assertEquals(4.375, a.energyJoules.toDouble() / b.energyJoules.toDouble(), 2e-6)
        }
        assertEquals(heavy.nearZeroDistance, light.nearZeroDistance)
        assertEquals(heavy.farZeroDistance, light.farZeroDistance, 0f)
        assertEquals(heavy.apexDistance, light.apexDistance, 0f)
        assertEquals(heavy.apexHeightDeviation, light.apexHeightDeviation, 0f)
    }
    @Test fun actualUseCaseRejectsInvalidThenRecovers() = runTest {
        val calculate = CalculateBallisticTrajectoryUseCase(StandardTestDispatcher(testScheduler))
        val bad = calculate(params(Float.POSITIVE_INFINITY))
        assertTrue(bad is Result.Error)
        assertEquals(BallisticError.CalculationFailed, (bad as Result.Error).error)
        val good = calculate(params(175f))
        assertTrue(good is Result.Success)
        assertTrue((good as Result.Success).data.points.all { it.energyJoules.isFinite() })
    }
    @Test fun actualUseCaseRejectsFiniteOverflowThenRecovers() = runTest {
        val calculate = CalculateBallisticTrajectoryUseCase(StandardTestDispatcher(testScheduler))
        val bad = calculate(params(1e38f))
        assertTrue(bad is Result.Error)
        assertEquals(BallisticError.CalculationFailed, (bad as Result.Error).error)
        val good = calculate(params(175f))
        assertTrue(good is Result.Success)
        assertTrue((good as Result.Success).data.points.all { it.energyJoules.isFinite() })
    }
    @Test fun legacyProfileInfinityThroughResolverRejectsThenRecovers() = runTest {
        val resolve = ResolveBallisticTrajectoryParamsUseCase()
        val calculate = CalculateBallisticTrajectoryUseCase(StandardTestDispatcher(testScheduler))
        val profile = ShootingProfile(id = "legacy", title = "Legacy", distanceYards = 175f,
            caliberName = "308", unitSymbol = "in", turretIncrementName = "MOA_QUARTER",
            rifleName = "Legacy", bulletGrain = "Infinity", velocityFps = "800",
            gunTypeName = "BOLT_ACTION", distanceUnitName = DistanceUnit.METERS.name,
            velocityUnitName = VelocityUnit.METERS_PER_SECOND.name)
        fun resolved(p: ShootingProfile) = resolve(params(175f),
            ProfileOverride.entries.toSet() - ProfileOverride.AMMO_PRESET, p, TargetCalibration(), UserSettings())
        val invalid = resolved(profile)
        assertEquals(Float.POSITIVE_INFINITY, invalid.bulletWeightGrains, 0f)
        val bad = calculate(invalid)
        assertTrue(bad is Result.Error)
        assertEquals(BallisticError.CalculationFailed, (bad as Result.Error).error)
        val corrected = resolved(profile.copy(bulletGrain = "175"))
        val good = calculate(corrected)
        assertTrue(good is Result.Success)
        assertTrue((good as Result.Success).data.points.all { it.energyJoules.isFinite() })
    }
    private fun fallback(preset: AmmoTrajectoryPreset, explicit: Float) {
        val expected = BallisticTrajectoryMath.calculateTrajectory(params(explicit, preset))
        listOf(Float.NaN, Float.NEGATIVE_INFINITY, -1f, -0f, 0f, .5f, 1f).forEach { raw ->
            val actual = BallisticTrajectoryMath.calculateTrajectory(params(raw, preset))
            assertEquals(expected.points.map { it.energyJoules.toRawBits() }, actual.points.map { it.energyJoules.toRawBits() })
            assertEquals(expected.points, actual.points)
            assertEquals(expected.denseCurvePoints, actual.denseCurvePoints)
        }
    }
    private fun rejects(block: () -> Unit) {
        try { block(); fail("Unrepresentable mass/energy must reject") } catch (_: IllegalArgumentException) { }
    }
}
