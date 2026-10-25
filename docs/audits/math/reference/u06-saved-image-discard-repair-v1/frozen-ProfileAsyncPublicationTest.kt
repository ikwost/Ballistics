package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileAsyncPublicationTest : ProfilePublicationFixture() {
    @Test fun successfulReplacementCleansSavedBaselineAndRetainsReplacement() {
        val baseline = "file:///cache/profile_photo_baseline_X.jpg"
        val replacement = "file:///cache/profile_photo_draft_Y.jpg"
        load(storedProfile().copy(imageUri = baseline))
        assertEquals(baseline, vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.ImageUriSelected(replacement))
        assertEquals(replacement, vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(2, repository.writes.size)
        assertTrue(repository.writes.all { it.id == "existing" && it.imageUri == replacement })
        val persisted = repository.profiles.single()
        assertEquals("existing", persisted.id)
        assertEquals(replacement, persisted.imageUri)
        assertTrue(persisted.isActive)
        assertEquals(persisted, repository.activeProfile.value)
        assertEquals(listOf(baseline), images.started)
        assertEquals(listOf(baseline), images.completed)
        assertFalse(images.started.contains(replacement))
        assertFalse(images.completed.contains(replacement))
        assertTrue(vm.uiState.value.saveSuccess)
        assertFalse(vm.uiState.value.isSaving)
        assertNull(draft())
    }

    @Test fun successfulRemovalCleansSavedBaselineAndPersistsNoImage() {
        val baseline = "file:///cache/profile_photo_baseline_X.jpg"
        val replacement = "file:///cache/profile_photo_draft_Y.jpg"
        load(storedProfile().copy(imageUri = baseline))
        assertEquals(baseline, vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.RemoveImage)
        assertNull(vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(2, repository.writes.size)
        assertTrue(repository.writes.all { it.id == "existing" && it.imageUri == null })
        val persisted = repository.profiles.single()
        assertEquals("existing", persisted.id)
        assertNull(persisted.imageUri)
        assertTrue(persisted.isActive)
        assertEquals(persisted, repository.activeProfile.value)
        assertEquals(listOf(baseline), images.started)
        assertEquals(listOf(baseline), images.completed)
        assertFalse(images.started.contains(replacement))
        assertFalse(images.completed.contains(replacement))
        assertTrue(vm.uiState.value.saveSuccess)
        assertFalse(vm.uiState.value.isSaving)
        assertNull(draft())
    }

    @Test fun discardingReplacementPreservesPersistedBaselineImage() {
        val baseline = "file:///cache/profile_photo_baseline_X.jpg"
        val replacement = "file:///cache/profile_photo_draft_Y.jpg"
        val saved = storedProfile().copy(imageUri = baseline)
        repository.profiles = listOf(saved)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(baseline, vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.ImageUriSelected(replacement))
        assertEquals(listOf(saved), repository.profiles)
        assertEquals(replacement, vm.uiState.value.selectedImageUri)
        assertEquals(replacement, requireNotNull(draft()).selectedImageUri)
        action(AddEditProfileUiAction.DiscardDraft); drain()
        assertEquals(listOf(saved), repository.profiles)
        assertTrue(repository.writes.isEmpty())
        assertEquals(1, images.started.count { it == replacement })
        assertEquals(1, images.completed.count { it == replacement })
        assertFalse("Discard must never request cleanup of the saved baseline", images.started.contains(baseline))
        assertFalse(images.completed.contains(baseline))
    }

    @Test fun discardingRemovalPreservesPersistedBaselineImage() {
        val baseline = "file:///cache/profile_photo_baseline_X.jpg"
        val saved = storedProfile().copy(imageUri = baseline)
        repository.profiles = listOf(saved)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(baseline, vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.RemoveImage)
        assertNull(vm.uiState.value.selectedImageUri)
        assertEquals(listOf(saved), repository.profiles)
        action(AddEditProfileUiAction.DiscardDraft); drain()
        assertEquals(listOf(saved), repository.profiles)
        assertTrue(repository.writes.isEmpty())
        assertEquals(emptyList<String?>(), images.started)
        assertEquals(emptyList<String?>(), images.completed)
    }

    @Test fun discardThenReopenPreservesSavedBaselineImage() {
        val baseline = "file:///cache/profile_photo_baseline_X.jpg"
        val replacement = "file:///cache/profile_photo_draft_Y.jpg"
        val saved = storedProfile().copy(imageUri = baseline)
        repository.profiles = listOf(saved)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(baseline, vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.ImageUriSelected(replacement))
        assertEquals(replacement, vm.uiState.value.selectedImageUri)
        action(AddEditProfileUiAction.DiscardDraft); drain()
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(baseline, vm.uiState.value.selectedImageUri)
        assertEquals(listOf(saved), repository.profiles)
        assertTrue(repository.writes.isEmpty())
        assertFalse("Reopening must retain a baseline never submitted for cleanup", images.started.contains(baseline))
        assertFalse(images.completed.contains(baseline))
    }

    private fun earlyEdits() {
        action(AddEditProfileUiAction.TitleChanged("Early title"))
        action(AddEditProfileUiAction.BarrelTwistChanged("20"))
        action(AddEditProfileUiAction.ZeroTempChanged("25"))
    }
    private fun assertHydratedEditsAndSave() {
        val state = vm.uiState.value
        assertEquals("existing", state.id); assertTrue(state.isEditing)
        assertEquals("Early title", state.profileTitle)
        assertEquals("20", state.barrelTwistInches)
        assertEquals("25", state.zeroTemperatureCelsius)
        assertEquals("168", state.bulletGrain); assertEquals("2800", state.velocityValue)
        assertEquals("1.2", state.bulletLengthInches); assertEquals("42.0", state.zeroLatitudeDegrees)
        assertEquals(.6489643382, requireNotNull(state.stabilityFactor).toDouble(), .00001)
        assertEquals(StabilityClassification.UNSTABLE, state.stabilityClassification)
        assertTrue(state.isModified); assertEquals("Early title", requireNotNull(draft()).profileTitle)
        action(AddEditProfileUiAction.SaveProfile); drain()
        val saved = repository.writes.first()
        assertEquals("existing", saved.id); assertEquals("Early title", saved.title)
        assertEquals(20f, saved.barrelTwistInches, 0f); assertEquals(25f, saved.zeroTemperatureCelsius, 0f)
        assertEquals("G7", saved.dragModelName); assertEquals(1.75f, saved.powderTempSensitivityFpsPerF, 0f)
        assertEquals(1.025f, saved.trueClickValueRatio, 0f); assertEquals("retained-reticle", saved.defaultReticleId)
        // Save completion does not establish a new private stored baseline in this contract.
        action(AddEditProfileUiAction.TitleChanged("Stored"))
        action(AddEditProfileUiAction.BarrelTwistChanged("10.0"))
        action(AddEditProfileUiAction.ZeroTempChanged("12.0"))
        assertFalse(vm.uiState.value.isModified); assertNull(draft())
    }
    @Test fun earlyEditsSurviveDelayedActualProfileFirstAndHydrateUntouchedMetadata() {
        val gate = CompletableDeferred<List<ShootingProfile>>()
        repository.profiles = listOf(storedProfile()); repository.reads.add(gate)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(1, repository.readStarts); assertEquals(0, settings.readStarts)
        earlyEdits(); gate.complete(repository.profiles); drain()
        assertHydratedEditsAndSave()
    }
    @Test fun earlyEditsSurviveDelayedActualSettingsFirstOrNullAndHydrateUntouchedMetadata() {
        val gate = CompletableDeferred<UserSettings>()
        repository.profiles = listOf(storedProfile()); settings.reads.add(gate)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(1, repository.readStarts); assertEquals(1, settings.readStarts)
        earlyEdits(); gate.complete(UserSettings()); drain()
        assertHydratedEditsAndSave()
    }
    @Test fun resetWithoutReentryRejectsOldSuccessfulInitialization() {
        val gate = CompletableDeferred<List<ShootingProfile>>()
        repository.reads.add(gate)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        action(AddEditProfileUiAction.ResetForm)
        val reset = vm.uiState.value
        gate.complete(listOf(storedProfile())); drain()
        assertEquals(reset, vm.uiState.value); assertNull(draft())
    }
    private fun reentry(oldFailure: Boolean, newId: String?) {
        val gate = CompletableDeferred<List<ShootingProfile>>()
        repository.profiles = listOf(storedProfile(), storedProfile("other", "Other"))
        repository.reads.add(gate)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        action(AddEditProfileUiAction.ResetForm)
        action(AddEditProfileUiAction.InitWithProfile(newId)); drain()
        action(AddEditProfileUiAction.TitleChanged("Current reentry"))
        action(AddEditProfileUiAction.BarrelTwistChanged("20"))
        val current = vm.uiState.value
        val currentDraft = handle.get<String>("profile_form_draft")
        if (oldFailure) gate.completeExceptionally(IllegalStateException("old read"))
        else gate.complete(listOf(storedProfile().copy(title = "Obsolete read")))
        drain()
        assertEquals(current, vm.uiState.value)
        assertEquals(currentDraft, handle.get<String>("profile_form_draft"))
        // Returning to the newer stored baseline verifies an old initializer did not replace it.
        if (newId != null) {
            action(AddEditProfileUiAction.TitleChanged(if (newId == "other") "Other" else "Stored"))
            action(AddEditProfileUiAction.BarrelTwistChanged("10.0"))
            assertFalse(vm.uiState.value.isModified); assertNull(draft())
        }
    }
    @Test fun sameKeyReentryRejectsOldSuccess() = reentry(false, "existing")
    @Test fun sameKeyReentryRejectsOldExceptionFallback() = reentry(true, "existing")
    @Test fun differentKeyReentryRejectsOldSuccess() = reentry(false, "other")
    @Test fun differentKeyReentryRejectsOldExceptionFallback() = reentry(true, "other")
    @Test fun newProfileReentryRejectsOldExistingProfilePublication() = reentry(false, null)

    private fun oldSave(outcome: String, reenterWithBusyB: Boolean) {
        load()
        val a = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.writeGates["A"] = a
        action(AddEditProfileUiAction.TitleChanged("A"))
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals("A", repository.writes.single().title)
        assertTrue(vm.uiState.value.isSaving)
        if (reenterWithBusyB) {
            action(AddEditProfileUiAction.ResetForm)
            action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        }
        action(AddEditProfileUiAction.TitleChanged("B"))
        action(AddEditProfileUiAction.BarrelTwistChanged("20"))
        action(AddEditProfileUiAction.ZeroPressureChanged("900"))
        val b = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        if (reenterWithBusyB) {
            repository.writeGates["B"] = b
            action(AddEditProfileUiAction.SaveProfile); drain()
            assertEquals("B", repository.writes.last().title)
        } else {
            // A result must retain a later validation error as well as valid physical edits.
            action(AddEditProfileUiAction.ZeroTempChanged("999"))
            assertNotNull(vm.uiState.value.zeroTemperatureErrorResId)
        }
        val current = vm.uiState.value
        val serialized = handle.get<String>("profile_form_draft")
        assertNotNull(serialized); assertTrue(current.isModified)
        when (outcome) {
            "success" -> a.complete(Result.Success(Unit))
            "error" -> a.complete(Result.Error(DataError.LocalDatabase.WRITE_FAILED))
            else -> a.completeExceptionally(IllegalStateException("old save"))
        }
        drain()
        assertEquals("Old result must preserve current form, errors and dirty state", current.copy(isSaving = reenterWithBusyB), vm.uiState.value)
        assertEquals(serialized, handle.get<String>("profile_form_draft"))
        assertFalse(vm.uiState.value.saveSuccess)
        assertEquals(.6489643382, requireNotNull(vm.uiState.value.stabilityFactor).toDouble(), .00001)
        if (outcome == "success") assertTrue(repository.profiles.any { it.title == "A" })
        if (reenterWithBusyB) {
            b.complete(Result.Success(Unit)); drain()
            assertTrue(vm.uiState.value.saveSuccess); assertFalse(vm.uiState.value.isSaving)
            assertNull(draft()); assertTrue(repository.profiles.any { it.title == "B" })
        }
    }
    @Test fun oldSaveSuccessPreservesLaterEditsAndErrors() = oldSave("success", false)
    @Test fun oldSaveErrorPreservesLaterEditsAndErrors() = oldSave("error", false)
    @Test fun oldSaveExceptionPreservesLaterEditsAndErrors() = oldSave("exception", false)
    @Test fun oldSaveSuccessCannotClearReenteredBBusyOrDraft() = oldSave("success", true)
    @Test fun oldSaveErrorCannotClearReenteredBBusyOrDraft() = oldSave("error", true)
    @Test fun oldSaveExceptionCannotClearReenteredBBusyOrDraft() = oldSave("exception", true)

    @Test fun queuedSaveCapturesAuthorizedSnapshotBeforeDispatcherRuns() {
        load()
        action(AddEditProfileUiAction.TitleChanged("A"))
        action(AddEditProfileUiAction.SaveProfile)
        action(AddEditProfileUiAction.TitleChanged("B"))
        action(AddEditProfileUiAction.BarrelTwistChanged("20"))
        drain()
        assertEquals("A", repository.writes.first().title)
        assertEquals(10f, repository.writes.first().barrelTwistInches, 0f)
        assertEquals("B", vm.uiState.value.profileTitle)
        assertEquals("20", vm.uiState.value.barrelTwistInches)
        assertTrue(vm.uiState.value.isModified); assertFalse(vm.uiState.value.saveSuccess)
        assertEquals("B", requireNotNull(draft()).profileTitle)
    }
    @Test fun suspendedOldCleanupOwnsOnlyCapturedUrisAndCannotClearLaterB() {
        load()
        action(AddEditProfileUiAction.TitleChanged("A"))
        action(AddEditProfileUiAction.ImageUriSelected("file:///A-old"))
        action(AddEditProfileUiAction.ImageUriSelected("file:///A-kept"))
        val cleanup = CompletableDeferred<Unit>()
        images.gates["file:///A-old"] = cleanup
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(listOf("file:///A-old"), images.started)
        action(AddEditProfileUiAction.ResetForm)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        action(AddEditProfileUiAction.TitleChanged("B"))
        action(AddEditProfileUiAction.ImageUriSelected("file:///B-old"))
        action(AddEditProfileUiAction.ImageUriSelected("file:///B-kept"))
        val b = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.writeGates["B"] = b
        action(AddEditProfileUiAction.SaveProfile); drain()
        val current = vm.uiState.value
        val serialized = handle.get<String>("profile_form_draft")
        cleanup.complete(Unit); drain()
        assertEquals(current, vm.uiState.value)
        assertEquals(serialized, handle.get<String>("profile_form_draft"))
        assertEquals(listOf("file:///A-old"), images.completed)
        assertFalse(images.started.contains("file:///B-old"))
        assertFalse(images.started.contains("file:///B-kept"))
        b.complete(Result.Success(Unit)); drain()
        assertTrue(images.completed.contains("file:///B-old"))
        assertFalse(images.completed.contains("file:///B-kept"))
        assertTrue(vm.uiState.value.saveSuccess)
    }
}
