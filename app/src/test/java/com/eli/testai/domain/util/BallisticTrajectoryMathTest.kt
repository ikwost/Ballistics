package com.eli.testai.domain.util

import com.eli.testai.domain.model.BallisticTrajectoryParams
import com.eli.testai.domain.model.TrajectoryUnitSystem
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
            unitSystem = TrajectoryUnitSystem.METRIC,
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
            zeroDistance = 91.44f, // 100 yards in meters
            unitSystem = TrajectoryUnitSystem.IMPERIAL
        )

        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        assertNotNull(result)
        val pointAt100Yards = result.points.firstOrNull { kotlin.math.abs(it.distance - 100f) < 1f }
        assertNotNull("Should contain point around 100 yards", pointAt100Yards)
        assertEquals(0f, pointAt100Yards!!.deviationInches, 1.0f)
    }

    @Test
    fun `calculateTrajectory correctly identifies apex height and distance`() {
        val params = BallisticTrajectoryParams(
            muzzleVelocityMps = 800f,
            ballisticCoefficientG1 = 0.300f,
            sightHeightInches = 1.5f,
            zeroDistance = 200f,
            unitSystem = TrajectoryUnitSystem.METRIC
        )

        val result = BallisticTrajectoryMath.calculateTrajectory(params)

        assertTrue("Apex distance should be greater than zero", result.apexDistance > 0f)
        assertTrue("Apex height deviation should be positive", result.apexHeightDeviation > 0f)
        assertTrue("Apex distance should be less than zero distance for high trajectory zero", result.apexDistance < result.farZeroDistance)
    }
}
