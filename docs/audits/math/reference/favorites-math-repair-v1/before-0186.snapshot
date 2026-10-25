package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Test

/** Float table integration compared with independent DOP853/JBM G1 model outputs. */
class BallisticTrajectoryReferenceTest {
    @Test
    fun oneYardZeroIsSolvedAtOneYardRatherThanRoundedToOneMetre() {
        val result = BallisticTrajectoryMath.calculateTrajectory(
            BallisticTrajectoryParams(
                muzzleVelocityMps = 800f,
                ballisticCoefficientG1 = 0.5f,
                sightHeightInches = 1.5f,
                zeroDistance = 1f,
                unitSystem = MeasurementUnitSystem.IMPERIAL
            )
        )
        val zeroPoint = result.points.single { it.isZeroDistance }
        assertEquals(1f, zeroPoint.distance, 0f)
        assertEquals(0.0, zeroPoint.deviationCm / 100.0, 0.002)
    }

    @Test
    fun tableDropSpeedAndTimeMatchPinnedG1PointMassModel() {
        val result = BallisticTrajectoryMath.calculateTrajectory(
            BallisticTrajectoryParams(
                muzzleVelocityMps = 800f,
                ballisticCoefficientG1 = 0.5f,
                sightHeightInches = 1.5f,
                zeroDistance = 100f,
                unitSystem = MeasurementUnitSystem.METRIC,
                customDistances = listOf(500f, 1000f, 1500f)
            )
        )
        // docs/audits/math/reference/point_mass_fixture.json, G1 BC .5 case.
        val expected = listOf(
            Point(25f, -0.013258981945051979, 784.9580496445257, 0.03154808926014057),
            Point(100f, 0.0, 740.8107312300837, 0.1299022371594216),
            Point(300f, -0.4921517549212803, 629.9722394680815, 0.4226987953561198),
            Point(500f, -1.9840418058048455, 529.6117558678147, 0.7690903025598195),
            Point(1000f, -13.299970030054105, 345.57954741364216, 1.9568425869705428),
            Point(1500f, -45.10226544303525, 273.89306441171243, 3.6116838631219026)
        )
        for (reference in expected) {
            val actual = result.points.single { it.distance == reference.range }
            if (reference.range == 100f) {
                assertEquals("zero residual", 0.0, actual.deviationCm / 100.0, 0.002)
            }
            assertEquals("${reference.range}m drop", reference.drop, actual.deviationCm / 100.0,
                max(0.02, 0.001 * abs(reference.drop)))
            assertEquals("${reference.range}m speed", reference.speed, actual.remainingVelocityMps.toDouble(), 0.25)
            assertEquals("${reference.range}m time", reference.time, actual.flightTimeMs / 1000.0, 0.0005)
        }
    }

    private data class Point(val range: Float, val drop: Double, val speed: Double, val time: Double)
}
