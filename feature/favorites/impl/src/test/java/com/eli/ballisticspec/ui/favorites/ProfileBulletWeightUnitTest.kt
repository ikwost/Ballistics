package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileBulletWeightUnitTest : ProfilePublicationFixture() {
    private fun grams(weight: String = "62") {
        settings.value = settings.value.copy(bulletWeightUnit = BulletWeightUnit.GRAMS)
        vm.bulletWeightEditorState
        load(storedProfile().copy(bulletGrain = weight))
    }
    private fun edit(raw: String) {
        val displayed = vm.bulletWeightEditorState.value
        action(AddEditProfileUiAction.BulletWeightTextChanged(raw, displayed.unit, displayed.generation)); drain()
    }
    @Test fun settingInitializesGramsWithoutChangingCanonicalText() {
        grams(); assertEquals(BulletWeightUnit.GRAMS, vm.bulletWeightEditorState.value.unit)
        assertEquals("4.01753242", vm.bulletWeightEditorState.value.text)
        assertEquals("62", vm.uiState.value.bulletGrain); assertFalse(vm.uiState.value.isModified)
    }
    @Test fun anotherStoredMassUsesSameIndependentFactor() {
        grams("175"); assertEquals("11.33980925", vm.bulletWeightEditorState.value.text)
    }
    @Test fun gramsEditSavesCanonicalGrainsWithFractionalPrecision() {
        grams(); edit("10"); action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty())
        repository.writes.forEach { assertEquals(154.3235835294, it.bulletGrain.toDouble(), .000001) }
    }
    @Test fun titleOnlySavePreservesExactStoredText() {
        grams(); action(AddEditProfileUiAction.TitleChanged("Changed"))
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertTrue(repository.writes.isNotEmpty()); repository.writes.forEach { assertEquals("62", it.bulletGrain) }
    }
    @Test fun unchangedDisplayEchoDoesNotRewriteCanonicalOrDirtyState() {
        grams(); val displayed = vm.bulletWeightEditorState.value.text
        edit(displayed); assertEquals("62", vm.uiState.value.bulletGrain)
        assertFalse(vm.uiState.value.isModified); assertNull(draft())
    }
    @Test fun incompleteInputCannotSavePreviousValidMass() {
        grams(); edit("."); assertEquals(".", vm.bulletWeightEditorState.value.text)
        assertFalse(vm.uiState.value.isSaveEnabled)
        action(AddEditProfileUiAction.SaveProfile); drain(); assertTrue(repository.writes.isEmpty())
    }
    @Test fun blankRemainsAccepted() {
        grams(); edit(""); assertEquals("", vm.uiState.value.bulletGrain)
        assertTrue(vm.uiState.value.isSaveEnabled)
    }
    @Test fun rangeFailureRecoversOnValidGramEdit() {
        grams(); edit("100"); assertNotNull(vm.uiState.value.grainErrorResId)
        edit("10"); assertNull(vm.uiState.value.grainErrorResId); assertTrue(vm.uiState.value.isSaveEnabled)
    }
    @Test fun trailingDecimalRemainsDisplayed() {
        grams(); edit("10."); assertEquals("10.", vm.bulletWeightEditorState.value.text)
        assertEquals(154.3235835294, vm.uiState.value.bulletGrain.toDouble(), .000001)
    }
    @Test fun rapidEditsKeepLatestRawAndCanonicalPair() {
        grams(); edit("1"); edit("10."); edit("11.0")
        assertEquals("11.0", vm.bulletWeightEditorState.value.text)
        assertEquals(169.7559418823, vm.uiState.value.bulletGrain.toDouble(), .000001)
    }
    @Test fun metricFormToggleDoesNotChooseWeightUnit() {
        grams(); action(AddEditProfileUiAction.ToggleMetricSystem); drain()
        assertEquals(BulletWeightUnit.GRAMS, vm.bulletWeightEditorState.value.unit)
        assertEquals("62", vm.uiState.value.bulletGrain)
    }
    @Test fun presetAndResetReplaceRawDisplay() {
        grams(); edit("10.")
        val preset = AmmoTrajectoryPreset.default()
        action(AddEditProfileUiAction.AmmoPresetSelected(preset)); drain()
        val expected = preset.defaultGrain * .06479891
        assertEquals(expected, vm.bulletWeightEditorState.value.text.toDouble(), .00000001)
        edit("11."); vm.resetForm(); drain()
        assertEquals(BulletWeightUnit.GRAMS, vm.bulletWeightEditorState.value.unit)
        assertEquals(expected, vm.bulletWeightEditorState.value.text.toDouble(), .00000001)
    }
    @Test fun restoredDraftIsInterpretedAsCanonicalGrains() {
        grams(); edit("10"); val canonical = vm.uiState.value.bulletGrain
        vm = AddEditProfileViewModel(cases, handle); vm.bulletWeightEditorState
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(canonical, vm.uiState.value.bulletGrain)
        assertEquals(10.0, vm.bulletWeightEditorState.value.text.toDouble(), .00000001)
    }
}
