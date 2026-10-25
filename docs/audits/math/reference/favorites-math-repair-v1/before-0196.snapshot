package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.DragModel
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.ZeroConditions
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Numerical model conformance against the independent SciPy DOP853 fixture in
 * docs/audits/math/reference/sniper_point_mass_fixture.json. The fixture uses
 * JBM's G1 Cd table and does not call production integration or zeroing code.
 * It does not establish field accuracy or validate empirical spin/AJ holds.
 */
class SniperPointMassReferenceTest {
    @Test
    fun humidAirAt800MetersMatchesIndependentPointMassOutputs() {
        val solution = solve(distanceMeters = 800f, temperatureC = 30f, humidityPercent = 100f, crosswindMps = 0f, windClockHour = 3f)
        compare("drop_m", solution.linearDropCm.toDouble() / -100.0, -6.821087724011825, 0.002, 2e-5)
        compare("speed_mps", solution.remainingVelocityMps.toDouble(), 421.3101356049101, 0.02, 2e-5)
        compare("time_s", solution.flightTimeSeconds.toDouble(), 1.3899317347014086, 0.00002, 1e-5)
        compare("mach", solution.remainingVelocityMach.toDouble(), 1.199059391333191, 0.0001, 2e-5)
        compare("energy_j", solution.kineticEnergyJoules.toDouble(), 966.1638882099977, 0.15, 4e-5)
    }

    @Test
    fun clockNineCrosswindAt1000MetersMatchesIndependentThreeAxisOutputs() {
        val solution = solve(distanceMeters = 1000f, temperatureC = 15f, humidityPercent = 50f, crosswindMps = 30f, windClockHour = 9f)
        compare("drop_m", solution.linearDropCm.toDouble() / -100.0, -13.273100036161557, 0.002, 2e-5)
        compare("speed_mps", solution.remainingVelocityMps.toDouble(), 346.61132344407827, 0.02, 2e-5)
        compare("time_s", solution.flightTimeSeconds.toDouble(), 1.9546429513568506, 0.00002, 1e-5)
        // Mach uses velocity relative to the air, unlike ground-frame speed and energy.
        compare("mach", solution.remainingVelocityMach.toDouble(), 1.0166733228163818, 0.0001, 2e-5)
        compare("energy_j", solution.kineticEnergyJoules.toDouble(), 653.931834041915, 0.15, 4e-5)
        assertTrue("9 o'clock wind-from-left needs a leftward scalar hold", solution.windageMilAvg < 0f)
    }

    @Test
    fun clockThreeCrosswindAt1000MetersMatchesIndependentNegativeLateralAirVelocity() {
        val solution = solve(distanceMeters = 1000f, temperatureC = 15f, humidityPercent = 50f, crosswindMps = 30f, windClockHour = 3f)
        compare("drop_m", solution.linearDropCm.toDouble() / -100.0, -13.27679940444717, 0.002, 2e-5)
        compare("speed_mps", solution.remainingVelocityMps.toDouble(), 346.61126832943296, 0.02, 2e-5)
        compare("time_s", solution.flightTimeSeconds.toDouble(), 1.9546430381188424, 0.00002, 1e-5)
        compare("mach", solution.remainingVelocityMach.toDouble(), 1.0166739619408343, 0.0001, 2e-5)
        compare("energy_j", solution.kineticEnergyJoules.toDouble(), 653.9316260786097, 0.15, 4e-5)
        assertTrue("3 o'clock wind-from-right needs a rightward scalar hold", solution.windageMilAvg > 0f)
    }

    private fun solve(
        distanceMeters: Float,
        temperatureC: Float,
        humidityPercent: Float,
        crosswindMps: Float,
        windClockHour: Float
    ) = SniperBallisticsSolver.solve(
        dragModel = DragModel.G1,
        ballisticCoefficient = 0.5f,
        bulletWeightGrains = 168f,
        calibratedMuzzleVelocityMps = 800f,
        powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = 1.5f,
        zeroConditions = ZeroConditions(
            zeroDistanceMeters = 100f,
            temperatureCelsius = 15f,
            stationPressureHpa = 1013.25f
        ),
        currentAtmosphere = SniperBallisticsSolver.computeAtmosphere(1013.25f, temperatureC, humidityPercent),
        targetInput = SniperTargetInput(
            distanceMeters = distanceMeters,
            lookAngleDegrees = 0f,
            azimuthHeadingDegrees = 0f,
            latitudeDegrees = 0f
        ),
        windBracket = WindBracket(
            speedAverageMps = crosswindMps,
            speedGustMps = crosswindMps,
            directionClockHour = windClockHour
        )
    )

    private fun compare(name: String, actual: Double, expected: Double, absolute: Double, relative: Double) {
        val tolerance = max(absolute, relative * abs(expected))
        assertTrue("$name expected $expected +/- $tolerance but was $actual", abs(actual - expected) <= tolerance)
    }
}
