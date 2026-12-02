package com.eli.ballisticspec.ui.target

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import com.eli.ballisticspec.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.ballisticspec.domain.usecase.CalculateShotGroupUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.ballisticspec.domain.usecase.CropTargetDocumentUseCase
import com.eli.ballisticspec.domain.usecase.GetShootingProfilesUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.domain.usecase.SaveTargetSessionUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ValidateAnalysisModeTransitionUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeDocumentScannerEngine : DocumentScannerEngine {
    var shouldFail = false

    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float,
        applyMagicColor: Boolean
    ): String {
        if (shouldFail) throw IllegalArgumentException("Invalid crop geometry")
        return "file:///scanned/test.jpg"
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class TargetAnalysisViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val fakeUserSettings = MutableStateFlow(UserSettings())
    private val fakeActiveProfile = MutableStateFlow<ShootingProfile?>(null)

    private val fakeCalculateShotGroupUseCase = CalculateShotGroupUseCase(testDispatcher)
    private val rotateTargetImageUseCase = RotateTargetImageUseCase()

    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var fakeRepository: FakeTargetRepository
    private lateinit var scannerManager: TargetScannerManager
    private lateinit var fakeUserSettingsRepository: FakeUserSettingsRepository
    private lateinit var activeSessionRepository: com.eli.ballisticspec.domain.repository.ActiveSessionRepository
    private lateinit var selectActiveProfileUseCase: SelectActiveProfileUseCase
    private lateinit var changeTargetMeasurementUnitUseCase: ChangeTargetMeasurementUnitUseCase
    private lateinit var changeTargetDistanceUnitUseCase: ChangeTargetDistanceUnitUseCase
    private lateinit var validateAnalysisModeTransitionUseCase: ValidateAnalysisModeTransitionUseCase
    private lateinit var changeTargetTurretIncrementUseCase: ChangeTargetTurretIncrementUseCase
    private lateinit var cropTargetDocumentUseCase: CropTargetDocumentUseCase
    private lateinit var fakeDocumentScannerEngine: FakeDocumentScannerEngine
    private lateinit var calculateRiserSightHeightUseCase: CalculateRiserSightHeightUseCase
    private lateinit var viewModel: TargetAnalysisViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        savedStateHandle = SavedStateHandle()
        fakeRepository = FakeTargetRepository(fakeActiveProfile)
        scannerManager = TargetScannerManager()
        fakeUserSettingsRepository = FakeUserSettingsRepository(fakeUserSettings)
        activeSessionRepository = com.eli.ballisticspec.domain.repository.DefaultActiveSessionRepository()

        val observeActiveProfile = ObserveActiveProfileUseCase(fakeRepository)
        val observeUserSettings = ObserveUserSettingsUseCase(fakeUserSettingsRepository)
        val updateUserSettings = com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase(fakeUserSettingsRepository)
        val getShootingProfiles = GetShootingProfilesUseCase(fakeRepository)
        val observeActiveCalibration = com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase(activeSessionRepository)
        val updateActiveCalibration = com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase(activeSessionRepository)
        val resetActiveCalibration = com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase(activeSessionRepository)

        val updateUnitPreferences = com.eli.ballisticspec.domain.usecase.UpdateUnitPreferencesUseCase(
            userSettingsRepository = fakeUserSettingsRepository,
            activeSessionRepository = activeSessionRepository,
            targetRepository = fakeRepository
        )
        selectActiveProfileUseCase = SelectActiveProfileUseCase(fakeRepository, fakeUserSettingsRepository, activeSessionRepository)
        changeTargetMeasurementUnitUseCase = ChangeTargetMeasurementUnitUseCase(updateUnitPreferences)
        changeTargetDistanceUnitUseCase = ChangeTargetDistanceUnitUseCase(updateUnitPreferences)
        validateAnalysisModeTransitionUseCase = ValidateAnalysisModeTransitionUseCase()
        changeTargetTurretIncrementUseCase = ChangeTargetTurretIncrementUseCase(updateUnitPreferences)
        fakeDocumentScannerEngine = FakeDocumentScannerEngine()
        cropTargetDocumentUseCase = CropTargetDocumentUseCase(fakeDocumentScannerEngine, testDispatcher)
        calculateRiserSightHeightUseCase = CalculateRiserSightHeightUseCase()

        val changeTargetGunTypeUseCase = com.eli.ballisticspec.domain.usecase.ChangeTargetGunTypeUseCase()
        val addTargetImpactUseCase = com.eli.ballisticspec.domain.usecase.AddTargetImpactUseCase()
        val updateTargetImpactUseCase = com.eli.ballisticspec.domain.usecase.UpdateTargetImpactUseCase()
        val undoTargetImpactUseCase = com.eli.ballisticspec.domain.usecase.UndoTargetImpactUseCase()
        val clearTargetImpactsUseCase = com.eli.ballisticspec.domain.usecase.ClearTargetImpactsUseCase()
        val setTargetAimPointUseCase = com.eli.ballisticspec.domain.usecase.SetTargetAimPointUseCase()
        val addTargetGroupUseCase = com.eli.ballisticspec.domain.usecase.AddTargetGroupUseCase()
        val importTargetImageUseCase = com.eli.ballisticspec.domain.usecase.ImportTargetImageUseCase(
            imageFileRepository = object : com.eli.ballisticspec.domain.repository.ImageFileRepository {
                override suspend fun deleteTempImage(uriString: String?) {}
                override suspend fun copyUriToCache(sourceUriString: String, prefix: String): Result<String, DataError.LocalDatabase> {
                    return Result.Success("file:///cached/target.jpg")
                }
            },
            ioDispatcher = testDispatcher
        )

        viewModel = TargetAnalysisViewModel(
            savedStateHandle = savedStateHandle,
            useCases = TargetUseCases(
                calculateShotGroup = fakeCalculateShotGroupUseCase,
                rotateTargetImage = rotateTargetImageUseCase,
                observeActiveProfile = observeActiveProfile,
                getShootingProfiles = getShootingProfiles,
                selectActiveProfile = selectActiveProfileUseCase,
                saveTargetSession = SaveTargetSessionUseCase(fakeRepository),
                observeUserSettings = observeUserSettings,
                updateUserSettings = updateUserSettings,
                observeActiveCalibration = observeActiveCalibration,
                updateActiveCalibration = updateActiveCalibration,
                resetActiveCalibration = resetActiveCalibration,
                changeTargetMeasurementUnit = changeTargetMeasurementUnitUseCase,
                changeTargetDistanceUnit = changeTargetDistanceUnitUseCase,
                validateAnalysisModeTransition = validateAnalysisModeTransitionUseCase,
                changeTargetTurretIncrement = changeTargetTurretIncrementUseCase,
                cropTargetDocument = cropTargetDocumentUseCase,
                calculateRiserSightHeight = calculateRiserSightHeightUseCase,
                changeTargetGunType = changeTargetGunTypeUseCase,
                addTargetImpact = addTargetImpactUseCase,
                updateTargetImpact = updateTargetImpactUseCase,
                undoTargetImpact = undoTargetImpactUseCase,
                clearTargetImpacts = clearTargetImpactsUseCase,
                setTargetAimPoint = setTargetAimPointUseCase,
                addTargetGroup = addTargetGroupUseCase,
                importTargetImage = importTargetImageUseCase
            ),
            scannerManager = scannerManager,
            defaultDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state starts as Loading then transitions to Success`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val success = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(AnalysisMode.CALIBRATE_SCALE, success.mode)
            assertTrue(success.showStatsCard)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SetMode with MARK_IMPACTS without calibrated scale emits warning message and keeps CALIBRATE_SCALE`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(AnalysisMode.CALIBRATE_SCALE, initial.mode)

            viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
            testDispatcher.scheduler.advanceUntilIdle()

            val stateWithMessage = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(AnalysisMode.CALIBRATE_SCALE, stateWithMessage.mode)
            assertTrue(stateWithMessage.userMessages.isNotEmpty())
            assertEquals(com.eli.ballisticspec.core.common.R.string.msg_calibrate_scale_first, stateWithMessage.userMessages[0].messageResId)
        }
    }

    @Test
    fun `SetMode with valid calibrated scale transitions to SET_AIM_POINT successfully`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // Initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///test.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(PointF(100f, 100f)))
            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(PointF(200f, 100f)))
            testDispatcher.scheduler.advanceUntilIdle()

            // Skip intermediate state emissions
            cancelAndConsumeRemainingEvents()
        }

        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT))
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val current = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(AnalysisMode.SET_AIM_POINT, current.mode)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SetReferenceP1 and SetReferenceP2 update calibration state`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(null, initial.calibration.referenceP1)

            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(PointF(50f, 50f)))
            testDispatcher.scheduler.advanceUntilIdle()

            val afterP1 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(50f, 50f), afterP1.calibration.referenceP1)

            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(PointF(150f, 50f)))
            testDispatcher.scheduler.advanceUntilIdle()

            val afterP2 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(150f, 50f), afterP2.calibration.referenceP2)
        }
    }

    @Test
    fun `CanvasTap in CALIBRATE_SCALE mode sets P1 then P2`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // Initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///test.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(PointF(50f, 50f)))
            testDispatcher.scheduler.advanceUntilIdle()

            val afterP1 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(50f, 50f), afterP1.calibration.referenceP1)

            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(PointF(150f, 50f)))
            testDispatcher.scheduler.advanceUntilIdle()

            val afterP2 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(150f, 50f), afterP2.calibration.referenceP2)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `AddImpact adds bullet impact to active group and triggers calculation`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(1, initial.groups.size)
            assertEquals(0, initial.groups[0].impacts.size)

            viewModel.onAction(TargetAnalysisUiAction.AddImpact(PointF(100f, 100f)))
            testDispatcher.scheduler.advanceUntilIdle()

            val afterImpact = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(1, afterImpact.groups[0].impacts.size)
            assertEquals(PointF(100f, 100f), afterImpact.groups[0].impacts[0].offset)
        }
    }

    @Test
    fun `AddGroup creates second group and activates it`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(1, initial.groups.size)
            assertEquals(0, initial.activeGroupIndex)

            viewModel.onAction(TargetAnalysisUiAction.AddGroup)
            testDispatcher.scheduler.advanceUntilIdle()

            val afterAdd = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(2, afterAdd.groups.size)
            assertEquals(1, afterAdd.activeGroupIndex)
            assertEquals("B", afterAdd.groups[1].name)
        }
    }

    @Test
    fun `ToggleStatsCard updates showStatsCard toggle`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertTrue(initial.showStatsCard)

            viewModel.onAction(TargetAnalysisUiAction.ToggleStatsCard)
            testDispatcher.scheduler.advanceUntilIdle()

            val afterToggle = awaitItem() as TargetAnalysisUiState.Success
            assertFalse(afterToggle.showStatsCard)
        }
    }

    @Test
    fun `ResetCalibration clears reference points and impacts`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // Initial

            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(PointF(50f, 50f)))
            viewModel.onAction(TargetAnalysisUiAction.AddImpact(PointF(100f, 100f)))
            testDispatcher.scheduler.advanceUntilIdle()

            cancelAndConsumeRemainingEvents()
        }

        viewModel.onAction(TargetAnalysisUiAction.ResetCalibration)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val current = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(null, current.calibration.referenceP1)
            assertEquals(null, current.calibration.referenceP2)
            assertEquals(1, current.groups.size)
            assertEquals(0, current.groups[0].impacts.size)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SelectUnit updates unit across calibration and user settings`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.INCHES, initial.calibration.unit)

            viewModel.onAction(TargetAnalysisUiAction.SelectUnit(com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS))
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS, updated.calibration.unit)
            assertEquals(2.54f, updated.calibration.referenceLength, 0.0001f)
            assertEquals(2.54f, activeSessionRepository.activeCalibration.value.referenceLength, 0.0001f)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SelectDistanceUnit updates distance unit across calibration and user settings`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.YARDS, initial.calibration.distanceUnit)

            viewModel.onAction(TargetAnalysisUiAction.SelectDistanceUnit(com.eli.ballisticspec.core.model.DistanceUnit.METERS))
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, updated.calibration.distanceUnit)
            assertEquals(100.0f, updated.calibration.distanceValue, 0.001f)
            assertEquals(100.0f, activeSessionRepository.activeCalibration.value.distanceValue, 0.001f)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `UserSettings update in Settings screen updates target screen calibration units`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.INCHES, initial.calibration.unit)
            assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.YARDS, initial.calibration.distanceUnit)

            // Simulate user going to Settings screen and changing unit system to METRIC
            fakeUserSettings.value = UserSettings(
                unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC,
                scaleUnit = com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS,
                distanceUnit = com.eli.ballisticspec.core.model.DistanceUnit.METERS
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS, updated.calibration.unit)
            assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, updated.calibration.distanceUnit)
            assertEquals(2.54f, updated.calibration.referenceLength, 0.0001f)
            assertEquals(100.0f, updated.calibration.distanceValue, 0.001f)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `editing calibration after settings unit change uses visible units`() = runTest {
        viewModel.uiState.test {
            awaitItem() // Loading
            awaitItem() // Initial imperial state
            fakeUserSettings.value = UserSettings(
                unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC,
                scaleUnit = com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS,
                distanceUnit = com.eli.ballisticspec.core.model.DistanceUnit.METERS
            )
            testDispatcher.scheduler.advanceUntilIdle()
            val metric = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(2.54f, metric.calibration.referenceLength, 0.0001f)
            assertEquals(100.0f, metric.calibration.distanceValue, 0.001f)

            viewModel.onAction(TargetAnalysisUiAction.UpdateReferenceLength(3f))
            testDispatcher.scheduler.advanceUntilIdle()
            val editedScale = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(3f, editedScale.calibration.referenceLength, 0.0001f)

            viewModel.onAction(TargetAnalysisUiAction.UpdateDistance(150f))
            testDispatcher.scheduler.advanceUntilIdle()
            val editedDistance = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(3f, editedDistance.calibration.referenceLength, 0.0001f)
            assertEquals(150f, editedDistance.calibration.distanceValue, 0.001f)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `UserSettings update in Settings screen updates target screen calibration units when active profile is present`() = runTest {
        fakeActiveProfile.value = ShootingProfile(
            id = "profile_1",
            title = "AR-15 Precision",
            distanceYards = 100f,
            caliberName = "CAL_223_REM",
            unitSymbol = "in",
            turretIncrementName = "MOA_QUARTER",
            rifleName = "AR-15 Precision",
            bulletGrain = "55",
            velocityFps = "2750",
            distanceUnitName = "YARDS"
        )
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.INCHES, initial.calibration.unit)
            assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.YARDS, initial.calibration.distanceUnit)

            // Simulate user going to Settings screen and changing unit system to METRIC
            fakeUserSettings.value = UserSettings(
                unitSystem = com.eli.ballisticspec.core.model.MeasurementUnitSystem.METRIC,
                scaleUnit = com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS,
                distanceUnit = com.eli.ballisticspec.core.model.DistanceUnit.METERS
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS, updated.calibration.unit)
            assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, updated.calibration.distanceUnit)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SelectTurretIncrement updates turret increment across calibration and user settings`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.TurretIncrement.MOA_QUARTER, initial.calibration.turretIncrement)

            viewModel.onAction(TargetAnalysisUiAction.SelectTurretIncrement(com.eli.ballisticspec.core.model.TurretIncrement.MIL_TENTH))
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.TurretIncrement.MIL_TENTH, updated.calibration.turretIncrement)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `UpdateSightHeight calculates riser height via use case`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(0.0f, initial.calibration.riserHeightInches)

            // AR15 baseline = 2.60f, requested = 3.60f -> riser = 1.0f
            viewModel.onAction(TargetAnalysisUiAction.UpdateSightHeight(3.60f))
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(1.0f, updated.calibration.riserHeightInches, 0.001f)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `ApproveScanner executes cropTargetDocument and sets new target image URI`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // Initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///initial.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.StartScannerEdit(1000f, 1000f, 1000, 1000))
            viewModel.onAction(TargetAnalysisUiAction.ApproveScanner(1000f, 1000f))
            testDispatcher.scheduler.advanceUntilIdle()

            var latestState: TargetAnalysisUiState.Success? = null
            while (true) {
                val item = awaitItem()
                if (item is TargetAnalysisUiState.Success) {
                    latestState = item
                    if (item.targetImageUri == "file:///scanned/test.jpg" && !item.isScannerMode && !item.isScannerProcessing) {
                        break
                    }
                }
            }
            checkNotNull(latestState)
            assertEquals("file:///scanned/test.jpg", latestState.targetImageUri)
            assertFalse(latestState.isScannerMode)
            assertFalse(latestState.isScannerProcessing)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `ApproveScanner failure keeps original image and clears processing`() = runTest {
        fakeDocumentScannerEngine.shouldFail = true
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem()

            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///initial.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.StartScannerEdit(1000f, 1000f, 1000, 1000))
            viewModel.onAction(TargetAnalysisUiAction.ApproveScanner(1000f, 1000f))
            testDispatcher.scheduler.advanceUntilIdle()

            while (true) {
                val state = awaitItem() as TargetAnalysisUiState.Success
                if (state.userMessages.any {
                    it.messageResId == com.eli.ballisticspec.core.common.R.string.err_scanner_crop_failed
                }) {
                    assertEquals("file:///initial.jpg", state.targetImageUri)
                    assertTrue(state.isScannerMode)
                    assertFalse(state.isScannerProcessing)
                    break
                }
            }
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `ActiveProfile emission updates domain calibration units and profiles synchronously`() = runTest {
        val testProfile = ShootingProfile(
            id = "prof1",
            title = "Precision 6.5 CM",
            distanceYards = 200f,
            caliberName = "CAL_65_CREEDMOOR",
            unitSymbol = "cm",
            turretIncrementName = "MIL_TENTH",
            rifleName = "Tikka T3x TAC A1",
            bulletGrain = "140",
            velocityFps = "2710",
            distanceUnitName = "METERS"
        )

        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success

            fakeActiveProfile.value = testProfile
            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.ballisticspec.core.model.MeasurementUnit.CENTIMETERS, state.calibration.unit)
            assertEquals(com.eli.ballisticspec.core.model.DistanceUnit.METERS, state.calibration.distanceUnit)
            assertEquals(com.eli.ballisticspec.core.model.TurretIncrement.MIL_TENTH, state.calibration.turretIncrement)
            assertEquals(com.eli.ballisticspec.core.model.CaliberPreset.CAL_65_CREEDMOOR, state.calibration.caliber)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SetAimPoint action synchronizes aim point with ActiveSessionRepository`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // Initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(PointF(50f, 60f)))
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(50f, 60f), updatedState.groups[0].aimPoint)
            assertEquals(PointF(50f, 60f), activeSessionRepository.activeCalibration.value.aimPoint)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SetImageAspectRatio action updates aspect ratio in UI state`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(1.0f, initial.aspectRatio, 0.001f)

            viewModel.onAction(TargetAnalysisUiAction.SetImageAspectRatio(4f / 3f))
            testDispatcher.scheduler.advanceUntilIdle()

            val updatedState = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(4f / 3f, updatedState.aspectRatio, 0.001f)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `SaveSession action saves current target session and emits confirmation message`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success

            viewModel.onAction(TargetAnalysisUiAction.SaveSession)
            testDispatcher.scheduler.advanceUntilIdle()

            val stateWithMessage = awaitItem() as TargetAnalysisUiState.Success
            assertTrue(stateWithMessage.userMessages.isNotEmpty())
            assertEquals(com.eli.ballisticspec.core.common.R.string.msg_session_saved, stateWithMessage.userMessages[0].messageResId)
        }
    }
    @Test
    fun `T05 landscape chooses nearest image-space P2`() = runTest {
        assertT05Selection(2f, PointF(.7f, .5f), PointF(.5f, .8f), PointF(.5f, .5f), false)
    }

    @Test
    fun `T05 portrait chooses nearest image-space P1`() = runTest {
        assertT05Selection(.5f, PointF(.8f, .5f), PointF(.5f, .7f), PointF(.5f, .5f), true)
    }

    @Test
    fun `T05 exact binary image-space tie keeps P1 preference`() = runTest {
        assertT05Selection(2f, PointF(.75f, .5f), PointF(.5f, 1f), PointF(.5f, .5f), true)
    }

    @Test
    fun `T05 square image keeps nearest normalized pin`() = runTest {
        assertT05Selection(1f, PointF(.25f, .5f), PointF(.5f, 1f), PointF(.5f, .5f), true)
    }

    private suspend fun assertT05Selection(aspect: Float, p1: PointF, p2: PointF, tap: PointF, replaceP1: Boolean) {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem()
            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///t05.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.SetImageAspectRatio(aspect))
            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
            testDispatcher.scheduler.advanceUntilIdle()
            val prepared = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(AnalysisMode.CALIBRATE_SCALE, prepared.mode)
            assertEquals(aspect, prepared.aspectRatio, 0f)
            assertEquals(p1, prepared.calibration.referenceP1)
            assertEquals(p2, prepared.calibration.referenceP2)
            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(tap))
            testDispatcher.scheduler.advanceUntilIdle()
            val selected = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(if (replaceP1) tap else p1, selected.calibration.referenceP1)
            assertEquals(if (replaceP1) p2 else tap, selected.calibration.referenceP2)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `T05 normalized initial taps place P1 then P2`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem()
            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///t05.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(PointF(.2f, .3f)))
            testDispatcher.scheduler.advanceUntilIdle()
            val first = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(.2f, .3f), first.calibration.referenceP1)
            assertEquals(null, first.calibration.referenceP2)
            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(PointF(.8f, .7f)))
            testDispatcher.scheduler.advanceUntilIdle()
            val second = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(.2f, .3f), second.calibration.referenceP1)
            assertEquals(PointF(.8f, .7f), second.calibration.referenceP2)
            cancelAndConsumeRemainingEvents()
        }
    }

}

private class FakeTargetRepository(
    private val activeProfileFlow: MutableStateFlow<ShootingProfile?>
) : TargetRepository {
    override val activeProfile: Flow<ShootingProfile?> = activeProfileFlow
    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        activeProfileFlow.value = profile
    }
    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = flowOf(emptyList())
    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        activeProfileFlow.value = profile
        return Result.Success(Unit)
    }
    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }
    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }
}

private class FakeUserSettingsRepository(
    private val settingsFlow: MutableStateFlow<UserSettings>
) : UserSettingsRepository {
    override val userSettings: Flow<UserSettings> = settingsFlow
    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        settingsFlow.value = transform(settingsFlow.value)
    }
    override suspend fun resetToDefaults() {
        settingsFlow.value = UserSettings()
    }
}
