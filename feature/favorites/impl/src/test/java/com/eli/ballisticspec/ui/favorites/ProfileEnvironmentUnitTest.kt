package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor.Field.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileEnvironmentUnitTest : ProfilePublicationFixture() {
    private fun initialize() { vm.environmentEditorState; load() }
    private fun edit(field: ProfileEnvironmentUnitEditor.Field, raw: String) {
        val displayed = vm.environmentEditorState.value.getValue(field)
        action(AddEditProfileUiAction.EnvironmentTextChanged(field, raw, displayed.unit, displayed.generation)); drain()
    }
    @Test fun initializesAllIndependentPreferencesWithoutDirtyingStoredValues() {
        initialize()
        assertEquals("53.6", vm.environmentEditorState.value.getValue(TEMPERATURE).text)
        assertEquals("64.4", vm.environmentEditorState.value.getValue(POWDER_TEMPERATURE).text)
        assertEquals(29.38232, vm.environmentEditorState.value.getValue(PRESSURE).text.toDouble(), .0001)
        assertEquals(4.473873, vm.environmentEditorState.value.getValue(CROSSWIND).text.toDouble(), .00001)
        assertEquals("12.0", vm.uiState.value.zeroTemperatureCelsius)
        assertEquals("995.0", vm.uiState.value.zeroPressureHpa)
        assertFalse(vm.uiState.value.isModified); assertNull(draft())
    }
    @Test fun unchangedDisplayEchoAndTitleOnlySaveRetainOriginalCanonicalValues() {
        initialize()
        for (field in ProfileEnvironmentUnitEditor.Field.entries) edit(field, vm.environmentEditorState.value.getValue(field).text)
        assertFalse(vm.uiState.value.isModified); assertNull(draft())
        action(AddEditProfileUiAction.TitleChanged("Changed")); action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty())
        repository.writes.forEach {
            assertEquals(12f, it.zeroTemperatureCelsius); assertEquals(18f, it.zeroPowderTempCelsius)
            assertEquals(995f, it.zeroPressureHpa); assertEquals(2f, it.zeroCrosswindMps)
        }
    }
    @Test fun convertedEditsSaveWithoutLegacyDecimalTruncation() {
        initialize(); edit(TEMPERATURE, "70.25"); edit(POWDER_TEMPERATURE, "86.45")
        edit(PRESSURE, "29.53"); edit(CROSSWIND, "-10.5")
        assertEquals("70.25", vm.environmentEditorState.value.getValue(TEMPERATURE).text)
        assertEquals(21.25, vm.uiState.value.zeroTemperatureCelsius.toDouble(), .00001)
        action(AddEditProfileUiAction.SaveProfile); drain(); assertTrue(repository.writes.isNotEmpty())
        repository.writes.forEach {
            assertEquals(21.25f, it.zeroTemperatureCelsius, .00001f)
            assertEquals(30.25f, it.zeroPowderTempCelsius, .00001f)
            assertEquals(1000.0006f, it.zeroPressureHpa, .002f)
            assertEquals(-4.69392f, it.zeroCrosswindMps, .00001f)
        }
    }
    @Test fun invalidEachFieldBlocksSaveAndRecovers() {
        initialize()
        for ((field, recovery) in listOf(TEMPERATURE to "68", POWDER_TEMPERATURE to "86", PRESSURE to "29.53", CROSSWIND to "-10")) {
            for (raw in listOf("", "-", ".", "NaN", "Infinity", "1e9999", "99999", "-99999")) {
                edit(field, raw); assertEquals(raw, vm.environmentEditorState.value.getValue(field).text)
                assertFalse("$field/$raw", vm.uiState.value.isSaveEnabled)
                action(AddEditProfileUiAction.SaveProfile); drain(); assertTrue(repository.writes.isEmpty())
            }
            edit(field, recovery); assertTrue("$field recovery", vm.uiState.value.isSaveEnabled)
        }
    }
    @Test fun boundariesDoNotAdmitDoubleValuesRoundedIntoFloatRange() {
        settings.value = settings.value.copy(temperatureUnit = TemperatureUnit.CELSIUS,
            pressureUnit = PressureUnit.HECTOPASCALS, windSpeedUnit = WindSpeedUnit.METERS_PER_SECOND)
        initialize()
        for ((field, outside, inside) in listOf(Triple(TEMPERATURE,"60.0000001","60"),
            Triple(POWDER_TEMPERATURE,"70.0000001","70"), Triple(PRESSURE,"1100.000001","1100"),
            Triple(CROSSWIND,"-45.0000001","-45"))) {
            edit(field, outside); assertFalse(vm.uiState.value.isSaveEnabled)
            edit(field, inside); assertTrue(vm.uiState.value.isSaveEnabled)
        }
    }
    @Test fun resetAndReinitRejectOldSameValueCallbacks() {
        initialize(); val old = vm.environmentEditorState.value.getValue(TEMPERATURE)
        vm.resetForm(); load(); val current = vm.environmentEditorState.value.getValue(TEMPERATURE)
        assertNotEquals(old.generation, current.generation)
        action(AddEditProfileUiAction.EnvironmentTextChanged(TEMPERATURE,"100",old.unit,old.generation)); drain()
        assertEquals("12.0", vm.uiState.value.zeroTemperatureCelsius); assertFalse(vm.uiState.value.isModified)
    }
    @Test fun metricToggleDoesNotChooseEnvironmentalUnits() {
        initialize(); val before = vm.environmentEditorState.value
        action(AddEditProfileUiAction.ToggleMetricSystem); drain()
        assertEquals(before, vm.environmentEditorState.value)
        assertEquals("12.0", vm.uiState.value.zeroTemperatureCelsius); assertEquals("995.0", vm.uiState.value.zeroPressureHpa)
    }
    @Test fun reactivePreferenceChangesNeverCreateDraftOrRewriteCanonicalFields() {
        val preferences = kotlinx.coroutines.flow.MutableStateFlow(UserSettings())
        val reactive = object : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
            override val userSettings = preferences
            override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) { preferences.value = transform(preferences.value) }
            override suspend fun resetToDefaults() { preferences.value = UserSettings() }
        }
        vm = AddEditProfileViewModel(cases.copy(observeUserSettings = com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase(reactive)), handle)
        initialize(); val before = vm.uiState.value
        preferences.value = preferences.value.copy(pressureUnit = PressureUnit.MILLIMETERS_OF_MERCURY); drain()
        assertEquals(before, vm.uiState.value); assertNull(draft())
        assertEquals(PressureUnit.MILLIMETERS_OF_MERCURY, vm.environmentEditorState.value.getValue(PRESSURE).unit)
        assertEquals(TemperatureUnit.FAHRENHEIT, vm.environmentEditorState.value.getValue(TEMPERATURE).unit)
        preferences.value = preferences.value.copy(temperatureUnit = TemperatureUnit.CELSIUS, windSpeedUnit = WindSpeedUnit.KNOTS); drain()
        assertEquals(before, vm.uiState.value); assertNull(draft())
        assertEquals("12.0", vm.environmentEditorState.value.getValue(TEMPERATURE).text)
        action(AddEditProfileUiAction.TitleChanged("Changed")); action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty()); assertEquals(995f, repository.writes.first().zeroPressureHpa)
    }
    @Test fun rapidAndTrailingDecimalEditsKeepLatestCanonicalPair() {
        initialize(); edit(CROSSWIND,"-1"); edit(CROSSWIND,"-10."); edit(CROSSWIND,"-11.")
        assertEquals("-11.", vm.environmentEditorState.value.getValue(CROSSWIND).text)
        assertEquals(-4.91744, vm.uiState.value.zeroCrosswindMps.toDouble(), .000001)
    }
    @Test fun directCanonicalActionsRetainLegacyFilters() {
        initialize(); action(AddEditProfileUiAction.ZeroTempChanged("21.234"))
        action(AddEditProfileUiAction.ZeroPressureChanged("1000.1234")); drain()
        assertEquals("21.2", vm.uiState.value.zeroTemperatureCelsius)
        assertEquals("1000.12", vm.uiState.value.zeroPressureHpa)
    }
    @Test fun invalidLegacyValuesRemainVisibleAndBlockTitleOnlySave() {
        vm.environmentEditorState; load(storedProfile().copy(zeroTemperatureCelsius = 100f, zeroCrosswindMps = 100f))
        assertEquals("212", vm.environmentEditorState.value.getValue(TEMPERATURE).text)
        assertEquals("100.0", vm.uiState.value.zeroTemperatureCelsius)
        assertFalse(vm.uiState.value.isModified); assertFalse(vm.uiState.value.isSaveEnabled)
        action(AddEditProfileUiAction.TitleChanged("Changed")); action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isEmpty())
    }
}
