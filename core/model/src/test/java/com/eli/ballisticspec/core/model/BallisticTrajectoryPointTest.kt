package com.eli.ballisticspec.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BallisticTrajectoryPointTest {

    @Test
    fun trajectoryPointSystemAccessorsRespectMetricAndImperial() {
        val point = TrajectoryPoint(
            distance = 100f,
            deviationCm = -5.0f,
            deviationInches = -1.97f,
            elevationMOA = 1.5f,
            elevationMIL = 0.44f,
            turretClicksQuarterMOA = 6,
            turretClicksTenthMIL = 4,
            remainingVelocityMps = 750f,
            remainingVelocityFps = 2460f,
            energyJoules = 2800f,
            flightTimeMs = 135f,
            dropCm = 12.5f,
            dropInches = 4.92f,
            dangerSpaceMeters = 15.2f,
            dangerSpaceYards = 16.6f,
            maxOrdinateCm = 3.5f,
            maxOrdinateInches = 1.38f
        )

        assertEquals(12.5f, point.drop(MeasurementUnitSystem.METRIC), 0.001f)
        assertEquals(4.92f, point.drop(MeasurementUnitSystem.IMPERIAL), 0.001f)

        assertEquals(15.2f, point.dangerSpace(MeasurementUnitSystem.METRIC), 0.001f)
        assertEquals(16.6f, point.dangerSpace(MeasurementUnitSystem.IMPERIAL), 0.001f)

        assertEquals(3.5f, point.maxOrdinate(MeasurementUnitSystem.METRIC), 0.001f)
        assertEquals(1.38f, point.maxOrdinate(MeasurementUnitSystem.IMPERIAL), 0.001f)

        assertEquals(750f, point.remainingVelocity(MeasurementUnitSystem.METRIC), 0.001f)
        assertEquals(2460f, point.remainingVelocity(MeasurementUnitSystem.IMPERIAL), 0.001f)
    }

    @Test
    fun sniperFiringSolutionComputedPropertiesAndCallouts() {
        val milSolution = SniperFiringSolution(
            elevationMil = 3.2f,
            elevationMoa = 11.0f,
            dialClicksElevation = 32,
            linearDropCm = 150f,
            linearDropInches = 59f,
            windageMilAvg = 1.1f,
            windageMoaAvg = 3.8f,
            dialClicksWindageAvg = 11,
            windageMilGust = 1.8f,
            windageMoaGust = 6.2f,
            dialClicksWindageGust = 18,
            flightTimeSeconds = 0.8f,
            remainingVelocityMps = 600f,
            remainingVelocityFps = 1968f,
            remainingVelocityMach = 1.76f,
            kineticEnergyJoules = 2000f,
            kineticEnergyFtLbs = 1475f,
            transonicState = TransonicState.SUPERSONIC,
            dialDirectionElevation = VerticalDirection.UP,
            dialDirectionWindage = HorizontalDirection.RIGHT,
            turretIncrement = TurretIncrement.MIL_TENTH
        )

        assertEquals(AngularCorrectionUnit.MIL, milSolution.angularUnit)
        assertEquals(3.2f, milSolution.activeElevationAngle, 0.001f)
        assertEquals(1.1f, milSolution.activeWindageAvgAngle, 0.001f)
        assertEquals("UP", milSolution.dialDirectionElevationString)
        assertEquals("R", milSolution.dialDirectionWindageString)
        assertEquals("DIAL: UP 32 clk", milSolution.dialElevationCallout)
        assertEquals("DIAL: R 11 clk", milSolution.dialWindageCallout)

        val moaSolution = milSolution.copy(
            dialClicksElevation = 44,
            dialClicksWindageAvg = 15,
            dialDirectionElevation = VerticalDirection.DOWN,
            dialDirectionWindage = HorizontalDirection.LEFT,
            turretIncrement = TurretIncrement.MOA_QUARTER
        )

        assertEquals(AngularCorrectionUnit.MOA, moaSolution.angularUnit)
        assertEquals(11.0f, moaSolution.activeElevationAngle, 0.001f)
        assertEquals(3.8f, moaSolution.activeWindageAvgAngle, 0.001f)
        assertEquals("DOWN", moaSolution.dialDirectionElevationString)
        assertEquals("L", moaSolution.dialDirectionWindageString)
        assertEquals("DIAL: DOWN 44 clk", moaSolution.dialElevationCallout)
        assertEquals("DIAL: L 15 clk", moaSolution.dialWindageCallout)
    }
}
