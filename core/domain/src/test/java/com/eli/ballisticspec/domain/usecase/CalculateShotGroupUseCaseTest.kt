package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.BallisticError
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CalculateShotGroupUseCaseTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var useCase: CalculateShotGroupUseCase

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        useCase = CalculateShotGroupUseCase(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun invoke_withInsufficientImpacts_returnsZeroImpactsProvidedError() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f
        )
        val emptyImpacts = emptyList<BulletImpact>()

        val result = useCase(emptyImpacts, calibration)
        assertTrue(result is Result.Error)
        assertEquals(BallisticError.ZeroImpactsProvided, (result as Result.Error).error)
    }

    @Test
    fun invoke_withMissingReferencePoints_returnsReferencePointsMissingError() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            referenceLength = 1.0f
        )
        val impacts = listOf(BulletImpact("1", PointF(10f, 10f)))

        val result = useCase(impacts, calibration)
        assertTrue(result is Result.Error)
        assertEquals(BallisticError.ReferencePointsMissing, (result as Result.Error).error)
    }

    @Test
    fun invoke_withSingleShot_calculatesZeroingClicksAndZeroSpread() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            turretIncrement = TurretIncrement.MOA_QUARTER
        )
        val singleImpact = listOf(BulletImpact("1", PointF(125f, 0f)))

        val result = useCase(singleImpact, calibration, aimPoint = PointF(100f, 0f))
        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(1, data.shotCount)
        assertEquals(0f, data.extremeSpreadInches, 0.001f)
        assertEquals(1, data.windageClicks)
    }

    @Test
    fun invoke_withValidTwoShots_calculatesExactExtremeSpreadAndMOA() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            caliber = CaliberPreset.CAL_223_REM
        )

        val impacts = listOf(
            BulletImpact("1", PointF(0f, 0f)),
            BulletImpact("2", PointF(104.7197f, 0f))
        )

        val result = useCase(impacts, calibration)
        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(2, data.shotCount)
        assertEquals(1.047197f, data.extremeSpreadInches, 0.001f)
        assertEquals(1.000f, data.extremeSpreadMOA, 0.001f)
    }

    @Test
    fun invoke_withMetricCentimetersAndMeters_calculatesCorrectBallistics() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 2.54f,
            unit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            distanceValue = 100.0f,
            turretIncrement = TurretIncrement.MIL_TENTH
        )

        val impacts = listOf(
            BulletImpact("1", PointF(0f, 0f)),
            BulletImpact("2", PointF(100f, 0f))
        )

        val result = useCase(impacts, calibration, aimPoint = PointF(50f, 0f))
        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(2, data.shotCount)
        assertEquals(1.0f, data.extremeSpreadInches, 0.01f)
        assertEquals(2.54f, data.extremeSpreadCm, 0.01f)
    }

    @Test
    fun invoke_calculatesMeanPointOfImpact_correctly() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f
        )

        val impacts = listOf(
            BulletImpact("1", PointF(0f, 0f)),
            BulletImpact("2", PointF(100f, 0f)),
            BulletImpact("3", PointF(50f, 100f))
        )

        val result = useCase(impacts, calibration, aimPoint = PointF(50f, 50f))
        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(0.0f, data.meanPointOfImpactXInches, 0.001f)
    }

    @Test
    fun invoke_calculatesTurretClicksWithQuarterMOAAndTenthMIL() = runTest {
        val calibrationQuarterMOA = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            aimPoint = PointF(0f, 0f)
        )

        val impacts = listOf(
            BulletImpact("1", PointF(100f, -104.7197f)),
            BulletImpact("2", PointF(100f, -104.7197f))
        )

        val resultMOA = useCase(impacts, calibrationQuarterMOA)
        assertTrue(resultMOA is Result.Success)
        assertEquals(4, (resultMOA as Result.Success).data.elevationClicks)

        val calibrationMIL = calibrationQuarterMOA.copy(turretIncrement = TurretIncrement.MIL_TENTH)
        val resultMIL = useCase(impacts, calibrationMIL)
        assertTrue(resultMIL is Result.Success)
        assertEquals(3, (resultMIL as Result.Success).data.elevationClicks)
    }

    @Test
    fun invoke_calculatesHeightOverBoreAndTrajectoryOffset_atNearDistance() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 25.0f,
            zeroDistanceValue = 100.0f,
            gunType = GunTypePreset.AR15,
            riserHeightInches = 1.0f
        )

        val impacts = listOf(BulletImpact("1", PointF(50f, 50f)))
        val result = useCase(impacts, calibration, aimPoint = PointF(50f, 50f))

        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(-2.26f, data.expectedTrajectoryOffsetInches, 0.05f)
    }

    @Test
    fun invoke_calculatesAR15FrontSightElevationClicks() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0f, 0f),
            referenceP2 = PointF(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            gunType = GunTypePreset.AR15,
            riserHeightInches = 0.0f
        )

        val impacts = listOf(BulletImpact("1", PointF(0f, -261.799f)))
        val result = useCase(impacts, calibration, aimPoint = PointF(0f, 0f))

        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertNotNull(data.frontSightElevationClicks)
        assertEquals(2, data.frontSightElevationClicks)
    }

    @Test
    fun invoke_withAspectRatio4x3_scalesHorizontalPhysicalDistanceCorrectly() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0.1f, 0.5f),
            referenceP2 = PointF(0.2f, 0.5f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f
        )

        val impacts = listOf(
            BulletImpact("1", PointF(0.1f, 0.5f)),
            BulletImpact("2", PointF(0.2f, 0.5f))
        )

        val result4x3 = useCase(impacts, calibration, aspectRatio = 4f / 3f)
        assertTrue(result4x3 is Result.Success)
        val data4x3 = (result4x3 as Result.Success).data
        assertEquals(1.0f, data4x3.extremeSpreadInches, 0.001f)
    }

    @Test
    fun invoke_withZeroReferenceLength_returnsInvalidPixelsPerInch() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0.1f, 0.1f),
            referenceP2 = PointF(0.5f, 0.5f),
            referenceLength = 0.0f
        )
        val impacts = listOf(BulletImpact("1", PointF(0.2f, 0.2f)))

        val result = useCase(impacts, calibration)
        assertTrue(result is Result.Error)
        assertEquals(BallisticError.InvalidPixelsPerInch, (result as Result.Error).error)
    }

    @Test
    fun invoke_withOverlappingReferencePoints_returnsInvalidPixelsPerInch() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = PointF(0.3f, 0.3f),
            referenceP2 = PointF(0.3f, 0.3f),
            referenceLength = 1.0f
        )
        val impacts = listOf(BulletImpact("1", PointF(0.3f, 0.3f)))

        val result = useCase(impacts, calibration)
        assertTrue(result is Result.Error)
        assertEquals(BallisticError.InvalidPixelsPerInch, (result as Result.Error).error)
    }
}
