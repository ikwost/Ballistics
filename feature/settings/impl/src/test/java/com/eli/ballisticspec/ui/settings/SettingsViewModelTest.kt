package com.eli.ballisticspec.ui.settings

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.eli.ballisticspec.core.designsystem.ui.components.SnackbarVisualType
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.ballisticspec.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.ResetUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.UpdateUserSettingsUseCase
import kotlinx.coroutines.CompletableDeferred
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

        viewModel = createViewModel()
    }

    private fun createViewModel(savedStateHandle: SavedStateHandle = SavedStateHandle()) =
        SettingsViewModel(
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
            appearanceActionHandler = appearanceHandlerFor(fakeRepository),
            savedStateHandle = savedStateHandle
        )

    @Test
    fun portableLanguageDismissesPickerBeforeWriteAndPreservesAndroidTheme() = runTest {
        val initial = UserSettings(themeMode = ThemeMode.NIGHT_VISION, nightVisionColor = NightVisionColor.AMBER)
        fakeRepository.updateSettings { initial }
        val allowWrite = CompletableDeferred<Unit>()
        fakeRepository.beforeUpdate = { allowWrite.await() }

        viewModel.onAction(SettingsUiAction.ShowLanguagePicker)
        assertEquals(SettingsDialogState.LanguagePicker, viewModel.dialogState)
        viewModel.onAction(SettingsUiAction.SelectLanguage(AppLanguage.HEBREW))
        testDispatcher.scheduler.runCurrent()

        assertEquals(SettingsDialogState.None, viewModel.dialogState)
        assertEquals(initial, fakeRepository.userSettings.value)

        allowWrite.complete(Unit)
        testDispatcher.scheduler.runCurrent()
        assertEquals(initial.copy(language = AppLanguage.HEBREW), fakeRepository.userSettings.value)
    }

    @Test
    fun portableWriteFailureUsesLocalErrorAndKeepsUnrelatedDialog() = runTest {
        val handle = SavedStateHandle()
        val owner = createViewModel(handle)
        owner.onAction(SettingsUiAction.ShowResetConfirmation)
        val recreated = createViewModel(handle)
        assertEquals(SettingsDialogState.ResetConfirmation, recreated.dialogState)
        val initial = fakeRepository.userSettings.value
        fakeRepository.beforeUpdate = { error("storage failure") }

        recreated.onAction(SettingsUiAction.SelectThemeMode(ThemeMode.DARK))
        testDispatcher.scheduler.runCurrent()
        val message = recreated.messageManager.messages.value.single()

        assertEquals(AppSnackbar.Settings.SaveFailed, message.snackbar)
        assertEquals(SnackbarVisualType.ERROR, message.snackbar.visualType)
        assertEquals(SettingsDialogState.ResetConfirmation, recreated.dialogState)
        assertEquals(initial, fakeRepository.userSettings.value)
        recreated.onAction(SettingsUiAction.MessageConsumed(message.id))
        assertTrue(recreated.messageManager.messages.value.isEmpty())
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
            assertFalse(state.userSettings.keepScreenOn)
            assertEquals(AppStartScreen.TARGET_ANALYSIS, state.userSettings.startScreen)
            assertEquals(MeasurementUnitSystem.IMPERIAL, state.userSettings.unitSystem)
            assertTrue(state.userSettings.hideInlineMetricButtons)
            assertFalse(state.showResetConfirmationDialog)
            assertFalse(state.showTopBarCustomizationDialog)
            assertFalse(state.showStartScreenPickerDialog)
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

    @Test
    fun `SelectBulletWeightUnit updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertEquals(com.eli.ballisticspec.core.model.BulletWeightUnit.GRAINS, (awaitItem() as SettingsUiState.Success).userSettings.bulletWeightUnit)

            viewModel.onAction(SettingsUiAction.SelectBulletWeightUnit(com.eli.ballisticspec.core.model.BulletWeightUnit.GRAMS))
            assertEquals(com.eli.ballisticspec.core.model.BulletWeightUnit.GRAMS, (awaitItem() as SettingsUiState.Success).userSettings.bulletWeightUnit)
        }
    }

    @Test
    fun `SelectTemperatureUnit updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertEquals(com.eli.ballisticspec.core.model.TemperatureUnit.FAHRENHEIT, (awaitItem() as SettingsUiState.Success).userSettings.temperatureUnit)

            viewModel.onAction(SettingsUiAction.SelectTemperatureUnit(com.eli.ballisticspec.core.model.TemperatureUnit.CELSIUS))
            assertEquals(com.eli.ballisticspec.core.model.TemperatureUnit.CELSIUS, (awaitItem() as SettingsUiState.Success).userSettings.temperatureUnit)
        }
    }

    @Test
    fun `SelectPressureUnit updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertEquals(com.eli.ballisticspec.core.model.PressureUnit.INCHES_OF_MERCURY, (awaitItem() as SettingsUiState.Success).userSettings.pressureUnit)

            viewModel.onAction(SettingsUiAction.SelectPressureUnit(com.eli.ballisticspec.core.model.PressureUnit.HECTOPASCALS))
            assertEquals(com.eli.ballisticspec.core.model.PressureUnit.HECTOPASCALS, (awaitItem() as SettingsUiState.Success).userSettings.pressureUnit)
        }
    }

    @Test
    fun `SelectAltitudeUnit updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertEquals(com.eli.ballisticspec.core.model.AltitudeUnit.FEET, (awaitItem() as SettingsUiState.Success).userSettings.altitudeUnit)

            viewModel.onAction(SettingsUiAction.SelectAltitudeUnit(com.eli.ballisticspec.core.model.AltitudeUnit.METERS))
            assertEquals(com.eli.ballisticspec.core.model.AltitudeUnit.METERS, (awaitItem() as SettingsUiState.Success).userSettings.altitudeUnit)
        }
    }

    @Test
    fun `SelectWindSpeedUnit updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertEquals(com.eli.ballisticspec.core.model.WindSpeedUnit.MILES_PER_HOUR, (awaitItem() as SettingsUiState.Success).userSettings.windSpeedUnit)

            viewModel.onAction(SettingsUiAction.SelectWindSpeedUnit(com.eli.ballisticspec.core.model.WindSpeedUnit.METERS_PER_SECOND))
            assertEquals(com.eli.ballisticspec.core.model.WindSpeedUnit.METERS_PER_SECOND, (awaitItem() as SettingsUiState.Success).userSettings.windSpeedUnit)
        }
    }

    @Test
    fun `SelectEnergyUnit updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertEquals(com.eli.ballisticspec.core.model.EnergyUnit.FOOT_POUNDS, (awaitItem() as SettingsUiState.Success).userSettings.energyUnit)

            viewModel.onAction(SettingsUiAction.SelectEnergyUnit(com.eli.ballisticspec.core.model.EnergyUnit.JOULES))
            assertEquals(com.eli.ballisticspec.core.model.EnergyUnit.JOULES, (awaitItem() as SettingsUiState.Success).userSettings.energyUnit)
        }
    }

    @Test
    fun `SelectBulletDimensionUnit updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertEquals(com.eli.ballisticspec.core.model.BulletDimensionUnit.INCHES, (awaitItem() as SettingsUiState.Success).userSettings.bulletDimensionUnit)

            viewModel.onAction(SettingsUiAction.SelectBulletDimensionUnit(com.eli.ballisticspec.core.model.BulletDimensionUnit.MILLIMETERS))
            assertEquals(com.eli.ballisticspec.core.model.BulletDimensionUnit.MILLIMETERS, (awaitItem() as SettingsUiState.Success).userSettings.bulletDimensionUnit)
        }
    }

    @Test
    fun `SelectHoldFormatting updates userSettings`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            val initial = (awaitItem() as SettingsUiState.Success).userSettings
            assertEquals(com.eli.ballisticspec.core.model.HoldIndicatorStyle.ARROWS, initial.holdIndicatorStyle)
            assertEquals(com.eli.ballisticspec.core.model.HoldPrecision.PRECISE, initial.holdPrecision)

            viewModel.onAction(SettingsUiAction.SelectHoldIndicatorStyle(com.eli.ballisticspec.core.model.HoldIndicatorStyle.PLUS_MINUS))
            assertEquals(com.eli.ballisticspec.core.model.HoldIndicatorStyle.PLUS_MINUS, (awaitItem() as SettingsUiState.Success).userSettings.holdIndicatorStyle)

            viewModel.onAction(SettingsUiAction.SelectHoldPrecision(com.eli.ballisticspec.core.model.HoldPrecision.ROUNDED))
            assertEquals(com.eli.ballisticspec.core.model.HoldPrecision.ROUNDED, (awaitItem() as SettingsUiState.Success).userSettings.holdPrecision)
        }
    }

    @Test
    fun `SelectThemeMode NIGHT_VISION and SelectNightVisionColor update settings and reset restores defaults`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            val initial = (awaitItem() as SettingsUiState.Success).userSettings
            assertEquals(ThemeMode.SYSTEM, initial.themeMode)
            assertEquals(com.eli.ballisticspec.core.model.NightVisionColor.RED, initial.nightVisionColor)

            viewModel.onAction(SettingsUiAction.SelectThemeMode(ThemeMode.NIGHT_VISION))
            assertEquals(ThemeMode.NIGHT_VISION, (awaitItem() as SettingsUiState.Success).userSettings.themeMode)

            for (color in com.eli.ballisticspec.core.model.NightVisionColor.entries) {
                viewModel.onAction(SettingsUiAction.SelectNightVisionColor(color))
                val updated = if (color == com.eli.ballisticspec.core.model.NightVisionColor.RED) {
                    fakeRepository.userSettings.value
                } else {
                    (awaitItem() as SettingsUiState.Success).userSettings
                }
                assertEquals(color, updated.nightVisionColor)
            }

            // Existing theme modes remain selectable
            for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)) {
                viewModel.onAction(SettingsUiAction.SelectThemeMode(mode))
                assertEquals(mode, (awaitItem() as SettingsUiState.Success).userSettings.themeMode)
            }

            viewModel.onAction(SettingsUiAction.SelectThemeMode(ThemeMode.NIGHT_VISION))
            awaitItem()
            viewModel.onAction(SettingsUiAction.ConfirmResetToDefaults)
            val reset = (awaitItem() as SettingsUiState.Success).userSettings
            assertEquals(ThemeMode.SYSTEM, reset.themeMode)
            assertEquals(com.eli.ballisticspec.core.model.NightVisionColor.RED, reset.nightVisionColor)
        }
    }

    @Test
    fun `ToggleKeepScreenOn updates userSettings on and off`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertFalse((awaitItem() as SettingsUiState.Success).userSettings.keepScreenOn)

            viewModel.onAction(SettingsUiAction.ToggleKeepScreenOn(true))
            assertTrue((awaitItem() as SettingsUiState.Success).userSettings.keepScreenOn)

            viewModel.onAction(SettingsUiAction.ToggleKeepScreenOn(false))
            assertFalse((awaitItem() as SettingsUiState.Success).userSettings.keepScreenOn)
        }
    }

    @Test
    fun `ShowStartScreenPicker and DismissStartScreenPicker updates dialog state`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            assertFalse((awaitItem() as SettingsUiState.Success).showStartScreenPickerDialog)

            viewModel.onAction(SettingsUiAction.ShowStartScreenPicker)
            assertTrue((awaitItem() as SettingsUiState.Success).showStartScreenPickerDialog)

            viewModel.onAction(SettingsUiAction.DismissStartScreenPicker)
            assertFalse((awaitItem() as SettingsUiState.Success).showStartScreenPickerDialog)
        }
    }

    @Test
    fun `SelectStartScreen updates userSettings for all seven screens and dismisses picker`() = runTest {
        viewModel.uiState.test {
            awaitItem()
            awaitItem()

            AppStartScreen.entries.drop(1).forEach { screen ->
                viewModel.onAction(SettingsUiAction.ShowStartScreenPicker)
                testDispatcher.scheduler.advanceUntilIdle()
                assertTrue((expectMostRecentItem() as SettingsUiState.Success).showStartScreenPickerDialog)

                viewModel.onAction(SettingsUiAction.SelectStartScreen(screen))
                testDispatcher.scheduler.advanceUntilIdle()
                val settled = expectMostRecentItem() as SettingsUiState.Success
                assertEquals(screen, settled.userSettings.startScreen)
                assertFalse(settled.showStartScreenPickerDialog)
            }
            viewModel.onAction(SettingsUiAction.SelectStartScreen(AppStartScreen.TARGET_ANALYSIS))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(AppStartScreen.TARGET_ANALYSIS, (expectMostRecentItem() as SettingsUiState.Success).userSettings.startScreen)
        }
    }

    @Test
    fun `ConfirmResetToDefaults restores keepScreenOn and startScreen to defaults`() = runTest {
        viewModel.onAction(SettingsUiAction.ToggleKeepScreenOn(true))
        viewModel.onAction(SettingsUiAction.SelectStartScreen(AppStartScreen.MATCH_MANAGEMENT))
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(fakeRepository.userSettings.value.keepScreenOn)
        assertEquals(AppStartScreen.MATCH_MANAGEMENT, fakeRepository.userSettings.value.startScreen)

        viewModel.onAction(SettingsUiAction.ConfirmResetToDefaults)
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(fakeRepository.userSettings.value.keepScreenOn)
        assertEquals(AppStartScreen.TARGET_ANALYSIS, fakeRepository.userSettings.value.startScreen)
    }
}

private class FakeUserSettingsRepository : UserSettingsRepository {
    private val _settings = MutableStateFlow(UserSettings())
    override val userSettings: StateFlow<UserSettings> = _settings.asStateFlow()
    var beforeUpdate: suspend () -> Unit = {}

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        beforeUpdate()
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
