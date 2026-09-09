package com.eli.ballisticspec.ui.settings

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ResetUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeRepository: FakeUserSettingsRepository
    private lateinit var fakeActiveSessionRepository: FakeActiveSessionRepository
    private lateinit var fakeTargetRepository: FakeTargetRepository
    private lateinit var updateUnitPreferencesUseCase: com.eli.ballisticspec.domain.usecase.UpdateUnitPreferencesUseCase
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeUserSettingsRepository()
        fakeActiveSessionRepository = FakeActiveSessionRepository()
        fakeTargetRepository = FakeTargetRepository()
        updateUnitPreferencesUseCase = com.eli.ballisticspec.domain.usecase.UpdateUnitPreferencesUseCase(
            userSettingsRepository = fakeRepository,
            activeSessionRepository = fakeActiveSessionRepository,
            targetRepository = fakeTargetRepository
        )

        viewModel = SettingsViewModel(
            useCases = SettingsUseCases(
                observeUserSettings = ObserveUserSettingsUseCase(fakeRepository),
                updateUserSettings = UpdateUserSettingsUseCase(fakeRepository),
                resetUserSettings = ResetUserSettingsUseCase(
                    repository = fakeRepository,
                    updateUnitPreferences = updateUnitPreferencesUseCase
                ),
                changeTargetMeasurementUnit = ChangeTargetMeasurementUnitUseCase(updateUnitPreferencesUseCase),
                changeTargetDistanceUnit = ChangeTargetDistanceUnitUseCase(updateUnitPreferencesUseCase),
                changeTargetTurretIncrement = ChangeTargetTurretIncrementUseCase(updateUnitPreferencesUseCase),
                changeTargetVelocityUnit = com.eli.ballisticspec.domain.usecase.ChangeTargetVelocityUnitUseCase(updateUnitPreferencesUseCase),
                applyUnitSystemPreset = com.eli.ballisticspec.domain.usecase.ApplyUnitSystemPresetUseCase(updateUnitPreferencesUseCase)
            ),
            savedStateHandle = androidx.lifecycle.SavedStateHandle()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial uiState contains default settings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            val state = awaitItem() as SettingsUiState.Success
            assertEquals(ThemeMode.SYSTEM, state.userSettings.themeMode)
            assertEquals(MeasurementUnitSystem.IMPERIAL, state.userSettings.unitSystem)
            assertTrue(state.userSettings.hideInlineMetricButtons)
            assertFalse(state.showResetConfirmationDialog)
            assertFalse(state.showTopBarCustomizationDialog)
        }
    }

    @Test
    fun `SelectThemeMode updates state`() = runTest {
        viewModel.onAction(SettingsUiAction.SelectThemeMode(ThemeMode.DARK))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ThemeMode.DARK, fakeRepository.userSettings.value.themeMode)
    }

    @Test
    fun `SelectUnitSystem updates metric system and all unit presets`() = runTest {
        viewModel.onAction(SettingsUiAction.SelectUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()

        val settings = fakeRepository.userSettings.value
        assertEquals(MeasurementUnitSystem.METRIC, settings.unitSystem)
        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(DistanceUnit.METERS, settings.distanceUnit)
        assertEquals(TurretIncrement.MIL_TENTH, settings.turretIncrement)
        assertEquals(com.eli.ballisticspec.core.model.VelocityUnit.METERS_PER_SECOND, settings.velocityUnit)
    }

    @Test
    fun `SelectVelocityUnit allows hybrid configuration like all Metric with Imperial FPS speed`() = runTest {
        // Set all to Metric first
        viewModel.onAction(SettingsUiAction.SelectUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()

        // Override velocity to FPS
        viewModel.onAction(SettingsUiAction.SelectVelocityUnit(com.eli.ballisticspec.core.model.VelocityUnit.FEET_PER_SECOND))
        testDispatcher.scheduler.advanceUntilIdle()

        val settings = fakeRepository.userSettings.value
        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(DistanceUnit.METERS, settings.distanceUnit)
        assertEquals(TurretIncrement.MIL_TENTH, settings.turretIncrement)
        assertEquals(com.eli.ballisticspec.core.model.VelocityUnit.FEET_PER_SECOND, settings.velocityUnit)
    }

    @Test
    fun `ToggleHideInlineMetricButtons updates state`() = runTest {
        viewModel.onAction(SettingsUiAction.ToggleHideInlineMetricButtons(false))
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(fakeRepository.userSettings.value.hideInlineMetricButtons)
    }

    @Test
    fun `ShowResetConfirmation and ConfirmResetToDefaults resets settings`() = runTest {
        viewModel.onAction(SettingsUiAction.SelectThemeMode(ThemeMode.LIGHT))
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(ThemeMode.LIGHT, fakeRepository.userSettings.value.themeMode)

        viewModel.onAction(SettingsUiAction.ShowResetConfirmation)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(SettingsUiAction.ConfirmResetToDefaults)
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ThemeMode.SYSTEM, fakeRepository.userSettings.value.themeMode)
    }

    @Test
    fun selectCalibrationDotStyle_updatesUserSettings() = runTest {
        viewModel.onAction(SettingsUiAction.SelectCalibrationDotStyle(CalibrationDotStyle.MINIMALIST_PIN))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(CalibrationDotStyle.MINIMALIST_PIN, fakeRepository.userSettings.value.calibrationDotStyle)
    }

    @Test
    fun selectAimDotStyle_updatesUserSettings() = runTest {
        viewModel.onAction(SettingsUiAction.SelectAimDotStyle(AimDotStyle.MIL_DOT_CROSSHAIR))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(AimDotStyle.MIL_DOT_CROSSHAIR, fakeRepository.userSettings.value.aimDotStyle)
    }

    @Test
    fun selectShotDotStyle_updatesUserSettings() = runTest {
        viewModel.onAction(SettingsUiAction.SelectShotDotStyle(ShotDotStyle.SOLID_BULLET_HOLE))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(ShotDotStyle.SOLID_BULLET_HOLE, fakeRepository.userSettings.value.shotDotStyle)
    }

    @Test
    fun selectCalibrationDotColor_updatesUserSettings() = runTest {
        viewModel.onAction(SettingsUiAction.SelectCalibrationDotColor(DotColorPreset.CRIMSON_RED))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(DotColorPreset.CRIMSON_RED, fakeRepository.userSettings.value.calibrationDotColor)
    }

    @Test
    fun selectAimDotColor_updatesUserSettings() = runTest {
        viewModel.onAction(SettingsUiAction.SelectAimDotColor(DotColorPreset.ELECTRIC_BLUE))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(DotColorPreset.ELECTRIC_BLUE, fakeRepository.userSettings.value.aimDotColor)
    }

    @Test
    fun selectShotDotColor_updatesUserSettings() = runTest {
        viewModel.onAction(SettingsUiAction.SelectShotDotColor(DotColorPreset.HOT_PINK))
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(DotColorPreset.HOT_PINK, fakeRepository.userSettings.value.shotDotColor)
    }

    @Test
    fun `ShowLanguagePicker and DismissLanguagePicker updates uiState`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertFalse((awaitItem() as SettingsUiState.Success).showLanguagePickerDialog)

            viewModel.onAction(SettingsUiAction.ShowLanguagePicker)
            assertTrue((awaitItem() as SettingsUiState.Success).showLanguagePickerDialog)

            viewModel.onAction(SettingsUiAction.DismissLanguagePicker)
            assertFalse((awaitItem() as SettingsUiState.Success).showLanguagePickerDialog)
        }
    }

    @Test
    fun `ShowTopBarCustomization and DismissTopBarCustomization updates uiState`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertFalse((awaitItem() as SettingsUiState.Success).showTopBarCustomizationDialog)

            viewModel.onAction(SettingsUiAction.ShowTopBarCustomization)
            assertTrue((awaitItem() as SettingsUiState.Success).showTopBarCustomizationDialog)

            viewModel.onAction(SettingsUiAction.DismissTopBarCustomization)
            assertFalse((awaitItem() as SettingsUiState.Success).showTopBarCustomizationDialog)
        }
    }

    @Test
    fun `DismissResetConfirmation updates uiState`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertFalse((awaitItem() as SettingsUiState.Success).showResetConfirmationDialog)

            viewModel.onAction(SettingsUiAction.ShowResetConfirmation)
            assertTrue((awaitItem() as SettingsUiState.Success).showResetConfirmationDialog)

            viewModel.onAction(SettingsUiAction.DismissResetConfirmation)
            assertFalse((awaitItem() as SettingsUiState.Success).showResetConfirmationDialog)
        }
    }
}

private class FakeUserSettingsRepository : UserSettingsRepository {
    private val _settings = MutableStateFlow(UserSettings())
    override val userSettings: StateFlow<UserSettings> = _settings.asStateFlow()

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val current = _settings.value
        val updated = transform(current)
        _settings.value = updated
    }

    override suspend fun resetToDefaults() {
        _settings.value = UserSettings()
    }
}

private class FakeActiveSessionRepository : ActiveSessionRepository {
    private val _calibration = MutableStateFlow(TargetCalibration(referenceP1 = null, referenceP2 = null))
    override val activeCalibration: StateFlow<TargetCalibration> = _calibration.asStateFlow()

    override fun updateCalibration(calibration: TargetCalibration) {
        _calibration.value = calibration
    }

    override fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration) {
        _calibration.value = transform(_calibration.value)
    }

    override fun resetCalibration() {
        _calibration.value = TargetCalibration(referenceP1 = null, referenceP2 = null)
    }
}

private class FakeTargetRepository : TargetRepository {
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile.asStateFlow()

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        _activeProfile.value = profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
}
