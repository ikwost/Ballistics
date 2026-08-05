package com.eli.testai.domain.usecase

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.BallisticError
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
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
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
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
        val impacts = listOf(BulletImpact("1", Offset(10f, 10f)))

        val result = useCase(impacts, calibration)
        assertTrue(result is Result.Error)
        assertEquals(BallisticError.ReferencePointsMissing, (result as Result.Error).error)
    }

    @Test
    fun invoke_withSingleShot_calculatesZeroingClicksAndZeroSpread() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            turretIncrement = TurretIncrement.MOA_QUARTER
        )
        val singleImpact = listOf(BulletImpact("1", Offset(125f, 0f)))

        val result = useCase(singleImpact, calibration, aimPoint = Offset(100f, 0f))
        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(1, data.shotCount)
        assertEquals(0f, data.extremeSpreadInches, 0.001f)
        assertEquals(1, data.windageClicks)
    }

    @Test
    fun invoke_withValidTwoShots_calculatesExactExtremeSpreadAndMOA() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            caliber = CaliberPreset.CAL_223_REM
        )

        val impacts = listOf(
            BulletImpact("1", Offset(0f, 0f)),
            BulletImpact("2", Offset(104.7197f, 0f))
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
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 2.54f,
            unit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            distanceValue = 100.0f,
            turretIncrement = TurretIncrement.MIL_TENTH
        )

        val impacts = listOf(
            BulletImpact("1", Offset(0f, 0f)),
            BulletImpact("2", Offset(100f, 0f))
        )

        val result = useCase(impacts, calibration, aimPoint = Offset(50f, 0f))
        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(2, data.shotCount)
        assertEquals(1.0f, data.extremeSpreadInches, 0.01f)
        assertEquals(2.54f, data.extremeSpreadCm, 0.01f)
    }

    @Test
    fun invoke_calculatesMeanPointOfImpact_correctly() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f
        )

        val impacts = listOf(
            BulletImpact("1", Offset(0f, 0f)),
            BulletImpact("2", Offset(100f, 0f)),
            BulletImpact("3", Offset(50f, 100f))
        )

        val result = useCase(impacts, calibration, aimPoint = Offset(50f, 50f))
        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(0.0f, data.meanPointOfImpactXInches, 0.001f)
    }

    @Test
    fun invoke_calculatesTurretClicksWithQuarterMOAAndTenthMIL() = runTest {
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

        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertEquals(-2.7f, data.expectedTrajectoryOffsetInches, 0.01f)
    }

    @Test
    fun invoke_calculatesAR15FrontSightElevationClicks() = runTest {
        val calibration = TargetCalibration(
            referenceP1 = Offset(0f, 0f),
            referenceP2 = Offset(100f, 0f),
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            gunType = GunTypePreset.AR15,
            riserHeightInches = 0.0f
        )

        val impacts = listOf(BulletImpact("1", Offset(0f, -261.799f)))
        val result = useCase(impacts, calibration, aimPoint = Offset(0f, 0f))

        assertTrue(result is Result.Success)
        val data = (result as Result.Success).data
        assertNotNull(data.frontSightElevationClicks)
        assertEquals(2, data.frontSightElevationClicks)
    }
}
