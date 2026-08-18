package com.eli.testai.ui.settings

import app.cash.turbine.test
import com.eli.testai.data.repository.UserSettingsRepository
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.DotColorPreset
import com.eli.testai.domain.model.ImpactMarkerColor
import com.eli.testai.domain.model.ImpactMarkerStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.MoaDotStyle
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.domain.model.TopBarAction
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeRepository = FakeUserSettingsRepository()
        viewModel = SettingsViewModel(fakeRepository, androidx.lifecycle.SavedStateHandle())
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
    fun `SelectUnitSystem updates metric system and scale distance units`() = runTest {
        viewModel.onAction(SettingsUiAction.SelectUnitSystem(MeasurementUnitSystem.METRIC))
        testDispatcher.scheduler.advanceUntilIdle()

        val settings = fakeRepository.userSettings.value
        assertEquals(MeasurementUnitSystem.METRIC, settings.unitSystem)
        assertEquals(MeasurementUnit.CENTIMETERS, settings.scaleUnit)
        assertEquals(DistanceUnit.METERS, settings.distanceUnit)
        assertEquals(TurretIncrement.MIL_TENTH, settings.turretIncrement)
        assertTrue(settings.hideInlineMetricButtons)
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

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        _settings.value = _settings.value.copy(themeMode = themeMode)
    }

    override suspend fun updateLanguage(language: AppLanguage) {
        _settings.value = _settings.value.copy(language = language)
    }

    override suspend fun updateUnitSystem(unitSystem: MeasurementUnitSystem) {
        val scaleUnit = if (unitSystem == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
        val distanceUnit = if (unitSystem == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
        val turretIncrement = if (unitSystem == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER
        _settings.value = _settings.value.copy(
            unitSystem = unitSystem,
            scaleUnit = scaleUnit,
            distanceUnit = distanceUnit,
            turretIncrement = turretIncrement,
            hideInlineMetricButtons = true
        )
    }

    override suspend fun updateScaleUnit(scaleUnit: MeasurementUnit) {
        _settings.value = _settings.value.copy(scaleUnit = scaleUnit)
    }

    override suspend fun updateDistanceUnit(distanceUnit: DistanceUnit) {
        _settings.value = _settings.value.copy(distanceUnit = distanceUnit)
    }

    override suspend fun updateTurretIncrement(turretIncrement: TurretIncrement) {
        _settings.value = _settings.value.copy(turretIncrement = turretIncrement)
    }

    override suspend fun updateHideInlineMetricButtons(hide: Boolean) {
        _settings.value = _settings.value.copy(hideInlineMetricButtons = hide)
    }

    override suspend fun updateVisibleTopBarActions(actions: List<TopBarAction>) {
        _settings.value = _settings.value.copy(visibleTopBarActions = actions)
    }

    override suspend fun updateCalibrationDotStyle(style: CalibrationDotStyle) {
        _settings.value = _settings.value.copy(calibrationDotStyle = style)
    }

    override suspend fun updateCalibrationDotColor(color: DotColorPreset) {
        _settings.value = _settings.value.copy(calibrationDotColor = color)
    }

    override suspend fun updateAimDotStyle(style: AimDotStyle) {
        _settings.value = _settings.value.copy(aimDotStyle = style)
    }

    override suspend fun updateAimDotColor(color: DotColorPreset) {
        _settings.value = _settings.value.copy(aimDotColor = color)
    }

    override suspend fun updateShotDotStyle(style: ShotDotStyle) {
        _settings.value = _settings.value.copy(shotDotStyle = style)
    }

    override suspend fun updateShotDotColor(color: DotColorPreset) {
        _settings.value = _settings.value.copy(shotDotColor = color)
    }

    override suspend fun updateMoaDotStyle(style: MoaDotStyle) {
        _settings.value = _settings.value.copy(moaDotStyle = style)
    }

    override suspend fun updateMoaDotColor(color: DotColorPreset) {
        _settings.value = _settings.value.copy(moaDotColor = color)
    }

    override suspend fun updateImpactMarkerStyle(style: ImpactMarkerStyle) {
        _settings.value = _settings.value.copy(impactMarkerStyle = style)
    }

    override suspend fun updateImpactMarkerColor(color: ImpactMarkerColor) {
        _settings.value = _settings.value.copy(impactMarkerColor = color)
    }

    override suspend fun updateShowImpactNumbers(show: Boolean) {
        _settings.value = _settings.value.copy(showImpactNumbersOnCanvas = show)
    }

    override suspend fun updateHapticFeedback(enabled: Boolean) {
        _settings.value = _settings.value.copy(hapticFeedbackEnabled = enabled)
    }

    override suspend fun updateAutoMagnifier(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoMagnifierEnabled = enabled)
    }

    override suspend fun resetToDefaults() {
        _settings.value = UserSettings()
    }
}


