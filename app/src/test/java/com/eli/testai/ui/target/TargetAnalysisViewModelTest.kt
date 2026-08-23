package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.ShotGroupResult
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.UserSettings
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.repository.UserSettingsRepository
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.scanner.PerspectiveQuad
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveTargetSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeDocumentScannerEngine : DocumentScannerEngine {
    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        applyMagicColor: Boolean
    ): String = "file:///scanned/test.jpg"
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
    private lateinit var activeSessionRepository: com.eli.testai.domain.repository.ActiveSessionRepository
    private lateinit var selectActiveProfileUseCase: SelectActiveProfileUseCase
    private lateinit var viewModel: TargetAnalysisViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        savedStateHandle = SavedStateHandle()
        fakeRepository = FakeTargetRepository(fakeActiveProfile)
        scannerManager = TargetScannerManager(FakeDocumentScannerEngine())
        fakeUserSettingsRepository = FakeUserSettingsRepository(fakeUserSettings)
        activeSessionRepository = com.eli.testai.data.repository.DefaultActiveSessionRepository()

        val observeActiveProfile = ObserveActiveProfileUseCase(fakeRepository)
        val observeUserSettings = ObserveUserSettingsUseCase(fakeUserSettingsRepository)
        val updateUserSettings = com.eli.testai.domain.usecase.UpdateUserSettingsUseCase(fakeUserSettingsRepository)
        val getShootingProfiles = GetShootingProfilesUseCase(fakeRepository)
        val observeActiveCalibration = com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase(activeSessionRepository)
        val updateActiveCalibration = com.eli.testai.domain.usecase.UpdateActiveCalibrationUseCase(activeSessionRepository)
        val resetActiveCalibration = com.eli.testai.domain.usecase.ResetActiveCalibrationUseCase(activeSessionRepository)

        selectActiveProfileUseCase = SelectActiveProfileUseCase(fakeRepository, fakeUserSettingsRepository)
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
                resetActiveCalibration = resetActiveCalibration
            ),
            scannerManager = scannerManager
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
            assertEquals(1.0f, success.zoomScale)
            assertTrue(success.showStatsCard)
        }
    }

    @Test
    fun `SetTargetImageUri updates uiState with new targetImageUri`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(null, initial.targetImageUri)

            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///test/scanned_target_123.jpg"))
            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals("file:///test/scanned_target_123.jpg", updated.targetImageUri)
        }
    }

    @Test
    fun `ClearTargetImage resets targetImageUri to null in uiState`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // initial

            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///test/image.jpg"))
            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals("file:///test/image.jpg", updated.targetImageUri)

            viewModel.onAction(TargetAnalysisUiAction.ClearTargetImage)
            val cleared = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(null, cleared.targetImageUri)
        }
    }

    @Test
    fun `SetZoomScale updates zoomScale without resetting calibration`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(1.0f, initial.zoomScale)

            viewModel.onAction(TargetAnalysisUiAction.SetZoomScale(2.5f))
            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(2.5f, updated.zoomScale)
        }
    }

    @Test
    fun `ToggleStatsCard toggles showStatsCard state`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertTrue(initial.showStatsCard)

            viewModel.onAction(TargetAnalysisUiAction.ToggleStatsCard)
            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(false, updated.showStatsCard)
        }
    }

    @Test
    fun `SetReferenceP1 and SetReferenceP2 update calibration points`() = runTest {
        val p1 = Offset(0.2f, 0.3f)
        val p2 = Offset(0.8f, 0.3f)

        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem() // initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
            val stateP1 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.PointF(p1.x, p1.y), stateP1.calibration.referenceP1)

            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
            val stateP2 = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.PointF(p2.x, p2.y), stateP2.calibration.referenceP2)
        }
    }

    @Test
    fun `SetMode to MARK_IMPACTS emits ShowSnackbar if not calibrated`() = runTest {
        viewModel.uiState.test {
            awaitItem() // Loading
            awaitItem() // Initial Success

            viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
            
            val updatedState = awaitItem() as TargetAnalysisUiState.Success
            assertTrue(updatedState.userMessages.isNotEmpty())
            assertEquals(com.eli.testai.core.common.R.string.msg_calibrate_scale_first, updatedState.userMessages[0].messageResId)
        }
    }

    @Test
    fun `changing userSettings unitSystem updates calibration scale unit, distance unit, and turret increment`() = runTest {
        viewModel.uiState.test {
            awaitItem() // Loading
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.MeasurementUnit.INCHES, initial.calibration.unit)
            assertEquals(com.eli.testai.core.model.DistanceUnit.YARDS, initial.calibration.distanceUnit)

            // Switch to Metric in UserSettings
            fakeUserSettings.value = UserSettings(
                unitSystem = com.eli.testai.core.model.MeasurementUnitSystem.METRIC,
                scaleUnit = com.eli.testai.core.model.MeasurementUnit.CENTIMETERS,
                distanceUnit = com.eli.testai.core.model.DistanceUnit.METERS,
                turretIncrement = com.eli.testai.core.model.TurretIncrement.MIL_TENTH
            )
            testDispatcher.scheduler.advanceUntilIdle()

            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS, updated.calibration.unit)
            assertEquals(com.eli.testai.core.model.DistanceUnit.METERS, updated.calibration.distanceUnit)
            assertEquals(com.eli.testai.core.model.TurretIncrement.MIL_TENTH, updated.calibration.turretIncrement)
        }
    }

    @Test
    fun `SelectUnit preserves referenceLength nominally and persists to user settings`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val initial = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.MeasurementUnit.INCHES, initial.calibration.unit)
            assertEquals(1.0f, initial.calibration.referenceLength, 0.001f)

            viewModel.onAction(TargetAnalysisUiAction.SelectUnit(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS))
            val updated = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS, updated.calibration.unit)
            assertEquals(1.0f, updated.calibration.referenceLength, 0.001f)
            assertEquals(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS, fakeUserSettings.value.scaleUnit)
        }
    }

    @Test
    fun `canvas parameter updates propagate to ActiveSessionRepository`() = runTest {
        viewModel.onAction(TargetAnalysisUiAction.SelectGunType(com.eli.testai.core.model.GunTypePreset.AR10))
        viewModel.onAction(TargetAnalysisUiAction.UpdateZeroDistance(50f))
        viewModel.onAction(TargetAnalysisUiAction.UpdateRiserHeight(0.5f))
        testDispatcher.scheduler.advanceUntilIdle()

        val active = activeSessionRepository.activeCalibration.value
        assertEquals(com.eli.testai.core.model.GunTypePreset.AR10, active.gunType)
        assertEquals(com.eli.testai.core.model.CaliberPreset.CAL_308_WIN, active.caliber)
        assertEquals(50f, active.zeroDistanceValue, 0.01f)
        assertEquals(0.5f, active.riserHeightInches, 0.01f)
    }

    @Test
    fun `active profile units take precedence and override user settings`() = runTest {
        // Global UserSettings is Imperial (Inches / Yards)
        fakeUserSettings.value = UserSettings(
            unitSystem = com.eli.testai.core.model.MeasurementUnitSystem.IMPERIAL,
            scaleUnit = com.eli.testai.core.model.MeasurementUnit.INCHES,
            distanceUnit = com.eli.testai.core.model.DistanceUnit.YARDS
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Active profile is Metric (Centimeters / Meters)
        val metricProfile = ShootingProfile(
            id = "profile-metric",
            title = "Metric Sniper",
            distanceYards = 300f,
            caliberName = com.eli.testai.core.model.CaliberPreset.CAL_308_WIN.name,
            unitSymbol = com.eli.testai.core.model.MeasurementUnit.CENTIMETERS.name,
            turretIncrementName = com.eli.testai.core.model.TurretIncrement.MIL_TENTH.name,
            rifleName = "Tikka T3x",
            bulletGrain = "175",
            velocityFps = "2600",
            gunTypeName = com.eli.testai.core.model.GunTypePreset.BOLT_ACTION.name,
            zeroDistanceYards = 100f,
            distanceUnitName = com.eli.testai.core.model.DistanceUnit.METERS.name
        )
        selectActiveProfileUseCase(metricProfile)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val state = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS, state.calibration.unit)
            assertEquals(com.eli.testai.core.model.DistanceUnit.METERS, state.calibration.distanceUnit)
            assertEquals(com.eli.testai.core.model.TurretIncrement.MIL_TENTH, state.calibration.turretIncrement)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `changing unit system in target screen overrides settings unit system`() = runTest {
        // Initial settings is IMPERIAL
        fakeUserSettings.value = UserSettings(
            unitSystem = com.eli.testai.core.model.MeasurementUnitSystem.IMPERIAL,
            scaleUnit = com.eli.testai.core.model.MeasurementUnit.INCHES,
            distanceUnit = com.eli.testai.core.model.DistanceUnit.YARDS
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // User changes unit to CENTIMETERS on target screen
        viewModel.onAction(TargetAnalysisUiAction.SelectUnit(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(com.eli.testai.core.model.MeasurementUnitSystem.METRIC, fakeUserSettings.value.unitSystem)
        assertEquals(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS, fakeUserSettings.value.scaleUnit)
        assertEquals(com.eli.testai.core.model.DistanceUnit.METERS, fakeUserSettings.value.distanceUnit)

        // User changes distance unit to YARDS on target screen
        viewModel.onAction(TargetAnalysisUiAction.SelectDistanceUnit(com.eli.testai.core.model.DistanceUnit.YARDS))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(com.eli.testai.core.model.MeasurementUnitSystem.IMPERIAL, fakeUserSettings.value.unitSystem)
        assertEquals(com.eli.testai.core.model.MeasurementUnit.INCHES, fakeUserSettings.value.scaleUnit)
        assertEquals(com.eli.testai.core.model.DistanceUnit.YARDS, fakeUserSettings.value.distanceUnit)
    }

    @Test
    fun `changing unit system in settings immediately updates target screen unit`() = runTest {
        // Initial setup with an active profile in IMPERIAL
        val profile = ShootingProfile(
            id = "profile-1",
            title = "Test Profile",
            distanceYards = 100f,
            caliberName = com.eli.testai.core.model.CaliberPreset.CAL_223_REM.name,
            unitSymbol = com.eli.testai.core.model.MeasurementUnit.INCHES.name,
            turretIncrementName = com.eli.testai.core.model.TurretIncrement.MOA_QUARTER.name,
            rifleName = "AR-15",
            bulletGrain = "55",
            velocityFps = "3200",
            gunTypeName = com.eli.testai.core.model.GunTypePreset.AR15.name,
            zeroDistanceYards = 100f,
            distanceUnitName = com.eli.testai.core.model.DistanceUnit.YARDS.name
        )
        selectActiveProfileUseCase(profile)
        testDispatcher.scheduler.advanceUntilIdle()

        // User goes to Settings and switches to METRIC
        fakeUserSettings.value = UserSettings(
            unitSystem = com.eli.testai.core.model.MeasurementUnitSystem.METRIC,
            scaleUnit = com.eli.testai.core.model.MeasurementUnit.CENTIMETERS,
            distanceUnit = com.eli.testai.core.model.DistanceUnit.METERS,
            turretIncrement = com.eli.testai.core.model.TurretIncrement.MIL_TENTH
        )
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            val state = awaitItem() as TargetAnalysisUiState.Success
            assertEquals(com.eli.testai.core.model.MeasurementUnit.CENTIMETERS, state.calibration.unit)
            assertEquals(com.eli.testai.core.model.DistanceUnit.METERS, state.calibration.distanceUnit)
            assertEquals(com.eli.testai.core.model.TurretIncrement.MIL_TENTH, state.calibration.turretIncrement)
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
