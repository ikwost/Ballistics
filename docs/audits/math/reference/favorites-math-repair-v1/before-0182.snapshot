package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BallisticTrajectoryMathTest {

    @Test
    fun `calculateTrajectory calculates trajectory points for standard 5,56 NATO profile`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 900f,
            ballisticCoefficientG1 = 0.245f,
            sightHeightInches = 1.5f,
            zeroDistance = 100f,
            unitSystem = MeasurementUnitSystem.METRIC,
            customDistances = listOf(150f)
        )

        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        assertNotNull(result)
        assertTrue(result.points.isNotEmpty())

        // Find point at zero distance (100m)
        val zeroPoint = result.points.firstOrNull { it.isZeroDistance }
        assertNotNull("Trajectory should contain a point marked as zero distance", zeroPoint)
        assertEquals(0f, zeroPoint!!.deviationCm, 1.5f) // bullet drop/height at zero range should be near zero

        // Dense curve points check
        assertTrue("Dense curve points should contain fine-grained step evaluations", result.denseCurvePoints.size > 50)

        // Far zero should match input zero distance
        assertEquals(100f, result.farZeroDistance, 0.1f)
    }

    @Test
    fun `calculateTrajectory converts distances and deviations when Imperial system is used`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 850f,
            ballisticCoefficientG1 = 0.450f,
            sightHeightInches = 1.5f,
            zeroDistance = 100f, // 100 yards
            unitSystem = MeasurementUnitSystem.IMPERIAL,
            customDistances = listOf(150f)
        )

        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        assertNotNull(result)
        // Verify exact yard values without floating-point distortion (25, 50, 100, 150, 200, 300)
        val distances = result.points.map { it.distance }
        assertEquals(listOf(25f, 50f, 100f, 150f, 200f, 300f), distances)

        // Far zero should be exactly 100 yards
        assertEquals(100f, result.farZeroDistance, 0.001f)

        val pointAt100Yards = result.points.first { it.distance == 100f }
        assertTrue("Point at 100yd should be marked as zero", pointAt100Yards.isZeroDistance)
        assertEquals(0f, pointAt100Yards.deviationInches, 1.0f)

        val pointAt150Yards = result.points.first { it.distance == 150f }
        assertTrue("Point at 150yd should be marked as custom", pointAt150Yards.isCustomDistance)
    }

    @Test
    fun `calculateTrajectory correctly identifies apex height and distance`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 800f,
            ballisticCoefficientG1 = 0.300f,
            sightHeightInches = 1.5f,
            zeroDistance = 200f,
            unitSystem = MeasurementUnitSystem.METRIC
        )

        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        assertTrue("Apex distance should be greater than zero", result.apexDistance > 0f)
        assertTrue("Apex height deviation should be positive", result.apexHeightDeviation > 0f)
        assertTrue("Apex distance should be less than zero distance for high trajectory zero", result.apexDistance < result.farZeroDistance)
    }

    @Test
    fun `calculateTrajectory calculates exact kinetic energy scaled by actual bullet weight grains`() {
        // 1. Heavy bullet: .308 Win M118LR (175 grains at 790 m/s)
        val params308 = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.WIN_308_M118LR,
            muzzleVelocityMps = 790f,
            bulletWeightGrains = 175f,
            unitSystem = MeasurementUnitSystem.METRIC
        )
        val result308 = BallisticTrajectoryMath.calculateTrajectory(params308)
        val point308At25m = result308.points.first { it.distance == 25f }
        // E = 0.5 * (175 * 6.479891e-5 kg) * (~780 m/s)^2 ~= 3450-3530 Joules
        val expectedMass308Kg = 175f * 0.00006479891f
        val expectedEnergy308 = 0.5f * expectedMass308Kg * point308At25m.remainingVelocityMps * point308At25m.remainingVelocityMps
        assertEquals(expectedEnergy308, point308At25m.energyJoules, 10f)
        assertTrue("Energy for .308 175gr should be > 3000 Joules", point308At25m.energyJoules > 3000f)

        // 2. Light bullet: .22 LR (40 grains at 330 m/s)
        val params22LR = BallisticTrajectoryParams(
            ammoPreset = AmmoTrajectoryPreset.RIMFIRE_22LR,
            muzzleVelocityMps = 330f,
            bulletWeightGrains = 40f,
            unitSystem = MeasurementUnitSystem.METRIC
        )
        val result22LR = BallisticTrajectoryMath.calculateTrajectory(params22LR)
        val point22LRAt25m = result22LR.points.first { it.distance == 25f }
        // E = 0.5 * (40 * 6.479891e-5 kg) * (~315 m/s)^2 ~= 125-140 Joules
        val expectedMass22Kg = 40f * 0.00006479891f
        val expectedEnergy22 = 0.5f * expectedMass22Kg * point22LRAt25m.remainingVelocityMps * point22LRAt25m.remainingVelocityMps
        assertEquals(expectedEnergy22, point22LRAt25m.energyJoules, 5f)
        assertTrue("Energy for .22 LR 40gr should be between 100 and 200 Joules", point22LRAt25m.energyJoules in 100f..200f)
    }

    @Test
    fun `calculateTrajectory protects d=0 singularity with zero elevation angle`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 900f,
            unitSystem = MeasurementUnitSystem.METRIC
        )
        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        val originDense = result.denseCurvePoints.first()
        assertEquals(0f, originDense.distance, 0.001f)
        assertEquals(0f, originDense.elevationMOA, 0.001f)
        assertEquals(0f, originDense.elevationMIL, 0.001f)
    }

    @Test fun nearCustomDistanceDoesNotClassifyDefaultAsCustom() {
        val result = BallisticTrajectoryMath.calculateTrajectory(BallisticTrajectoryParams(
            unitSystem = MeasurementUnitSystem.METRIC, customDistances = listOf(100.02f)))
        assertFalse(result.points.single { it.distance == 100f }.isCustomDistance)
        assertTrue(result.points.single { it.distance == 100.02f }.isCustomDistance)
    }
    @Test fun duplicateExactCustomDistanceMergesAndRetainsClassification() {
        val result = BallisticTrajectoryMath.calculateTrajectory(BallisticTrajectoryParams(
            unitSystem = MeasurementUnitSystem.METRIC, customDistances = listOf(100f, 100f)))
        assertEquals(1, result.points.count { it.distance == 100f })
        assertTrue(result.points.single { it.distance == 100f }.isCustomDistance)
    }
}
