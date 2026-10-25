package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileBulletDimensionEditor.Field.*
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileBulletDimensionUnitTest : ProfilePublicationFixture() {
    private fun initialize() {
        settings.value = settings.value.copy(bulletDimensionUnit = BulletDimensionUnit.MILLIMETERS)
        vm.bulletDimensionEditorState; load()
    }
    private fun value(field: ProfileBulletDimensionEditor.Field) = vm.bulletDimensionEditorState.value.getValue(field)
    private fun edit(field: ProfileBulletDimensionEditor.Field, raw: String) {
        val v = value(field)
        action(AddEditProfileUiAction.BulletDimensionTextChanged(field,raw,v.unit,v.generation)); drain()
    }
    @Test fun initializesMillimetersWithoutDirtyDraftOrGeometryChanges() {
        initialize()
        assertEquals("254", value(TWIST).text); assertEquals("30.48", value(LENGTH).text)
        assertEquals("10.0", vm.uiState.value.barrelTwistInches); assertEquals("1.2", vm.uiState.value.bulletLengthInches)
        assertFalse(vm.uiState.value.isModified); assertNull(draft())
        assertEquals(2.5958573528, requireNotNull(vm.uiState.value.stabilityFactor).toDouble(), .00001)
    }
    @Test fun millimeterEditsSaveCanonicalInchesWithoutLegacyDecimalTruncation() {
        initialize(); edit(TWIST,"508"); edit(LENGTH,"38.1"); edit(TWIST,"254"); edit(LENGTH,"30.48")
        action(AddEditProfileUiAction.TitleChanged("Changed")); action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty())
        repository.writes.forEach { assertEquals(10f,it.barrelTwistInches,0f); assertEquals(1.2f,it.bulletLengthInches,0f) }
    }
    @Test fun convertedPrecisionBypassesTwoAndThreeDecimalCanonicalFilters() {
        initialize(); edit(TWIST,"254.123456"); edit(LENGTH,"30.48123456")
        assertEquals(10.00486047244094, vm.uiState.value.barrelTwistInches.toDouble(), 1e-13)
        assertEquals(1.200048604724409, vm.uiState.value.bulletLengthInches.toDouble(), 1e-14)
        action(AddEditProfileUiAction.SaveProfile); drain(); assertTrue(repository.writes.isNotEmpty())
        assertEquals(10.0048605f,repository.writes.first().barrelTwistInches,0f)
        assertEquals(1.2000486f,repository.writes.first().bulletLengthInches,0f)
    }
    @Test fun unchangedEchoAndTitleOnlySaveKeepExactCanonicalDraftAndAllOtherGeometry() {
        initialize(); val before=vm.uiState.value
        edit(TWIST,value(TWIST).text); edit(LENGTH,value(LENGTH).text)
        assertEquals(before,vm.uiState.value); assertNull(draft())
        action(AddEditProfileUiAction.TitleChanged("Changed")); action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty())
        repository.writes.forEach {
            assertEquals(10f,it.barrelTwistInches,0f); assertEquals(1.2f,it.bulletLengthInches,0f)
            assertEquals(storedProfile().riserHeightInches,it.riserHeightInches,0f)
            assertEquals(storedProfile().zeroOffsetElevationMeters,it.zeroOffsetElevationMeters,0f)
            assertEquals(storedProfile().zeroOffsetWindageMeters,it.zeroOffsetWindageMeters,0f)
        }
    }
    @Test fun everyInvalidDraftBlocksActualSaveAndValidEditRecovers() {
        initialize()
        for ((field,recovery) in listOf(TWIST to "254", LENGTH to "30.48")) {
            for(raw in listOf("", "0", "-1", ".", "-", "NaN", "Infinity", "1e9999", "99999", "10f", " 10")) {
                edit(field,raw); assertEquals(raw,value(field).text)
                assertFalse("$field/$raw",vm.uiState.value.isSaveEnabled)
                action(AddEditProfileUiAction.SaveProfile); drain(); assertTrue(repository.writes.isEmpty())
            }
            edit(field,recovery); assertTrue("$field recovery",vm.uiState.value.isSaveEnabled)
        }
    }
    @Test fun exactMillimeterEndpointsPassAndJustOutsideValuesBlockBeforeFloatRounding() {
        initialize()
        for((field,low,high) in listOf(Triple(TWIST,"127","889"),Triple(LENGTH,"5.08","76.2"))) {
            for(raw in listOf(low,high)) { edit(field,raw); assertTrue("$field/$raw",vm.uiState.value.isSaveEnabled) }
            for(raw in if(field==TWIST) listOf("126.999999999999999999","889.000000000000000001") else
                listOf("5.079999999999999999","76.200000000000000001")) {
                edit(field,raw); assertFalse("$field/$raw",vm.uiState.value.isSaveEnabled)
                action(AddEditProfileUiAction.SaveProfile); drain(); assertTrue(repository.writes.isEmpty())
            }
            edit(field,low)
        }
    }
    @Test fun stabilityUsesConvertedCanonicalGeometryAndRevertRestoresBaseline() {
        initialize(); edit(TWIST,"508")
        assertEquals(.6489643382,requireNotNull(vm.uiState.value.stabilityFactor).toDouble(),.00001)
        edit(LENGTH,"38.1")
        val oldL=1.2/.308; val newL=1.5/.308
        val expected=.6489643382*(oldL*(1+oldL*oldL))/(newL*(1+newL*newL))
        assertEquals(expected,requireNotNull(vm.uiState.value.stabilityFactor).toDouble(),.00001)
        edit(TWIST,"254"); edit(LENGTH,"30.48")
        assertEquals(2.5958573528,requireNotNull(vm.uiState.value.stabilityFactor).toDouble(),.00001)
        // Textual dirty baselines retain the original storage spelling.
        action(AddEditProfileUiAction.BarrelTwistChanged("10.0")); action(AddEditProfileUiAction.BulletLengthChanged("1.2")); drain()
        assertFalse(vm.uiState.value.isModified); assertNull(draft())
    }
    @Test fun convertedCanonicalDraftRestoresWithCoherentStability() {
        initialize(); edit(TWIST,"508"); edit(LENGTH,"38.1"); assertNotNull(draft())
        vm=AddEditProfileViewModel(cases,handle); vm.bulletDimensionEditorState
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals("508",value(TWIST).text); assertEquals("38.1",value(LENGTH).text)
        assertEquals("20",vm.uiState.value.barrelTwistInches); assertEquals("1.5",vm.uiState.value.bulletLengthInches)
        assertTrue(vm.uiState.value.isModified); assertNotNull(vm.uiState.value.stabilityFactor)
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty()); assertEquals(20f,repository.writes.first().barrelTwistInches,0f)
    }
    @Test fun resetReinitAndEachPresetRejectStaleCallbacksEvenForSameCanonicalValues() {
        initialize()
        val transitions=listOf<()->Unit>({ vm.resetForm(); load() },
            {action(AddEditProfileUiAction.CaliberSelected(vm.uiState.value.selectedCaliber))},
            {action(AddEditProfileUiAction.GunTypeSelected(vm.uiState.value.selectedGunType))},
            {action(AddEditProfileUiAction.AmmoPresetSelected(AmmoTrajectoryPreset.default()))})
        for(transition in transitions) {
            val old=value(TWIST); transition(); drain(); val current=vm.uiState.value
            action(AddEditProfileUiAction.BulletDimensionTextChanged(TWIST,"635",old.unit,old.generation)); drain()
            assertEquals(current,vm.uiState.value); assertNotEquals(old.generation,value(TWIST).generation)
        }
    }
    @Test fun reactiveUnitsPreserveCanonicalStateDraftStabilityAndIgnoreOtherPreferences() {
        val preferences=MutableStateFlow(UserSettings(bulletDimensionUnit=BulletDimensionUnit.MILLIMETERS))
        val reactive=object:UserSettingsRepository {
            override val userSettings=preferences
            override suspend fun updateSettings(transform:(UserSettings)->UserSettings){preferences.value=transform(preferences.value)}
            override suspend fun resetToDefaults(){preferences.value=UserSettings()}
        }
        vm=AddEditProfileViewModel(cases.copy(observeUserSettings=ObserveUserSettingsUseCase(reactive)),handle)
        vm.bulletDimensionEditorState; load(); val before=vm.uiState.value
        for(unit in BulletDimensionUnit.entries) for(distance in DistanceUnit.entries) {
            preferences.value=preferences.value.copy(bulletDimensionUnit=unit,distanceUnit=distance,
                bulletWeightUnit=BulletWeightUnit.GRAMS,temperatureUnit=TemperatureUnit.CELSIUS,
                pressureUnit=PressureUnit.POUNDS_PER_SQUARE_INCH,windSpeedUnit=WindSpeedUnit.KNOTS,
                altitudeUnit=AltitudeUnit.METERS,energyUnit=EnergyUnit.JOULES)
            drain(); assertEquals(before,vm.uiState.value); assertNull(draft()); assertEquals(unit,value(TWIST).unit)
        }
        edit(TWIST,"508"); edit(LENGTH,"38.1")
        val edited=vm.uiState.value; val savedDraft=draft()
        preferences.value=preferences.value.copy(bulletDimensionUnit=BulletDimensionUnit.INCHES); drain()
        assertEquals(edited,vm.uiState.value); assertEquals(savedDraft,draft())
        preferences.value=preferences.value.copy(bulletDimensionUnit=BulletDimensionUnit.MILLIMETERS); drain()
        assertEquals(edited,vm.uiState.value); assertEquals(savedDraft,draft())
        val represented=vm.bulletDimensionEditorState.value
        action(AddEditProfileUiAction.ToggleMetricSystem); drain(); assertEquals(represented,vm.bulletDimensionEditorState.value)
    }
    @Test fun directCanonicalActionsKeepLegacyFilters() {
        initialize(); action(AddEditProfileUiAction.BarrelTwistChanged("10.12345"))
        action(AddEditProfileUiAction.BulletLengthChanged("1.234567")); drain()
        assertEquals("10.12",vm.uiState.value.barrelTwistInches); assertEquals("1.234",vm.uiState.value.bulletLengthInches)
    }
    @Test fun invalidLegacyGeometryRemainsVisibleAndCannotBeRepairedByPreferenceOrTitleSave() {
        settings.value=settings.value.copy(bulletDimensionUnit=BulletDimensionUnit.MILLIMETERS)
        vm.bulletDimensionEditorState; load(storedProfile().copy(barrelTwistInches=40f,bulletLengthInches=4f))
        assertEquals("1016",value(TWIST).text); assertEquals("101.6",value(LENGTH).text)
        assertEquals("40.0",vm.uiState.value.barrelTwistInches); assertFalse(vm.uiState.value.isModified)
        action(AddEditProfileUiAction.TitleChanged("Changed")); action(AddEditProfileUiAction.SaveProfile); drain()
        assertFalse(vm.uiState.value.isSaveEnabled); assertTrue(repository.writes.isEmpty())
    }
    @Test fun inchEditingEndpointsAndSubFloatOutsideRemainStrictWhileLegacyActionsStaySeparate() {
        vm.bulletDimensionEditorState; load()
        for((field,low,high) in listOf(Triple(TWIST,"5","35"),Triple(LENGTH,"0.20","3"))) {
            for(raw in listOf(low,high)) {edit(field,raw);assertTrue("$field/$raw",vm.uiState.value.isSaveEnabled)}
            for(raw in if(field==TWIST) listOf("4.999999999999999999","35.000000000000000001") else
                listOf("0.199999999999999999","3.000000000000000001")) {
                edit(field,raw);assertFalse("$field/$raw",vm.uiState.value.isSaveEnabled)
                action(AddEditProfileUiAction.SaveProfile);drain();assertTrue(repository.writes.isEmpty())
            }
            edit(field,low)
        }
    }}