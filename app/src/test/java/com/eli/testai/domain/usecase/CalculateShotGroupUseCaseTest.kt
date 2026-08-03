package com.eli.testai.domain.usecase

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CalculateShotGroupUseCaseTest {

    private val useCase = CalculateShotGroupUseCase()

    @Test
    fun invoke_withInsufficientImpacts_returnsNull() {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f
        )
        val emptyImpacts = emptyList<BulletImpact>()

        val result = useCase(emptyImpacts, calibration)
        assertNull(result)
    }

    @Test
    fun invoke_withSingleShot_calculatesZeroingClicksAndZeroSpread() {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            turretIncrement = TurretIncrement.MOA_QUARTER
        )
        val singleImpact = listOf(BulletImpact("1", Offset(125f, 0f))) // 0.25 in right

        val result = useCase(singleImpact, calibration, aimPoint = Offset(100f, 0f))
        assertNotNull(result)
        assertEquals(1, result?.shotCount)
        assertEquals(0f, result?.extremeSpreadInches ?: -1f, 0.001f)
        assertEquals(1, result?.windageClicks)
    }

    @Test
    fun invoke_withValidTwoShots_calculatesExactExtremeSpreadAndMOA() {
        // Given: 100 pixels = 1.0 inch reference scale
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            caliber = CaliberPreset.CAL_223_REM
        )

        // Two shot impacts exactly 1.047197 inches apart (104.7197 pixels apart)
        val impacts = listOf(
            BulletImpact("1", Offset(0f, 0f)),
            BulletImpact("2", Offset(104.7197f, 0f))
        )

        // When
        val result = useCase(impacts, calibration)

        // Then
        assertNotNull(result)
        result!!
        assertEquals(2, result.shotCount)
        assertEquals(1.047197f, result.extremeSpreadInches, 0.001f)
        // 1.047197 inches at 100 yards is exactly 1.000 MOA
        assertEquals(1.000f, result.extremeSpreadMOA, 0.001f)
    }

    @Test
    fun invoke_withMetricCentimetersAndMeters_calculatesCorrectBallistics() {
        // 100 px = 2.54 cm (= 1.0 inch reference)
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 2.54f,
            unit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            distanceValue = 100.0f, // 100 meters = 109.361 yards
            turretIncrement = TurretIncrement.MIL_TENTH
        )

        val impacts = listOf(
            BulletImpact("1", Offset(0f, 0f)),
            BulletImpact("2", Offset(100f, 0f))
        )

        val result = useCase(impacts, calibration, aimPoint = Offset(50f, 0f))

        assertNotNull(result)
        result!!
        assertEquals(2, result.shotCount)
        assertEquals(1.0f, result.extremeSpreadInches, 0.01f)
        assertEquals(2.54f, result.extremeSpreadCm, 0.01f)
    }

    @Test
    fun invoke_calculatesMeanPointOfImpact_correctly() {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f), // 100 px = 1 inch
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f
        )

        // Three impacts forming a triangle
        val impacts = listOf(
            BulletImpact("1", Offset(0f, 0f)),
            BulletImpact("2", Offset(100f, 0f)),
            BulletImpact("3", Offset(50f, 100f))
        )

        val result = useCase(impacts, calibration, aimPoint = Offset(50f, 50f))

        assertNotNull(result)
        result!!
        // Average X = (0 + 100 + 50)/3 = 50.0. Offset from aimPoint(50) = 0.0
        assertEquals(0.0f, result.meanPointOfImpactXInches, 0.001f)
    }

    @Test
    fun invoke_calculatesTurretClicksWithQuarterMOAAndTenthMIL() {
        // 100 px = 1 inch
        val calibrationQuarterMOA = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            aimPoint = Offset(0f, 0f)
        )

        val impacts = listOf(
            BulletImpact("1", Offset(100f, -104.7197f)),
            BulletImpact("2", Offset(100f, -104.7197f))
        )

        val resultMOA = useCase(impacts, calibrationQuarterMOA)

        assertNotNull(resultMOA)
        assertEquals(4, resultMOA!!.elevationClicks)

        // Test with 0.1 MIL
        val calibrationMIL = calibrationQuarterMOA.copy(turretIncrement = TurretIncrement.MIL_TENTH)
        val resultMIL = useCase(impacts, calibrationMIL)
        assertNotNull(resultMIL)
        assertEquals(3, resultMIL!!.elevationClicks) // 1 MOA = ~2.91 tenths of MIL -> rounded to 3
    }

    @Test
    fun invoke_calculatesHeightOverBoreAndTrajectoryOffset_atNearDistance() {
        // 25 yards target distance with 100 yards zero distance
        // Sight height = 2.6 inches (AR15 standard) + 1.0 inch riser = 3.6 inches height over bore
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 25.0f,
            zeroDistanceValue = 100.0f,
            gunType = GunTypePreset.AR15,
            riserHeightInches = 1.0f
        )

        val impacts = listOf(BulletImpact("1", Offset(50f, 50f)))
        val result = useCase(impacts, calibration, aimPoint = Offset(50f, 50f))

        assertNotNull(result)
        // At 25yd (1/4 of 100yd zero), expected trajectory offset is -3.6 * (1 - 0.25) = -2.7 inches below LOS
        assertEquals(-2.7f, result!!.expectedTrajectoryOffsetInches, 0.01f)
    }

    @Test
    fun invoke_calculatesAR15FrontSightElevationClicks() {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            gunType = GunTypePreset.AR15,
            riserHeightInches = 0.0f
        )

        // Impact is high by 2.5 MOA (2.61799 inches = 261.799 pixels high in 100px=1in scale)
        val impacts = listOf(BulletImpact("1", Offset(0f, -261.799f)))
        val result = useCase(impacts, calibration, aimPoint = Offset(0f, 0f))

        assertNotNull(result)
        assertNotNull(result!!.frontSightElevationClicks)
        // 2.5 MOA / 1.25 MOA per click = 2 clicks
        assertEquals(2, result.frontSightElevationClicks)
    }
}
