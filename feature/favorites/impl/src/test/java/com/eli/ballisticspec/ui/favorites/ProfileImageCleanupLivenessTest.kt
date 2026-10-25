package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Repository delete completion is observed independently from calls; this is not disk evidence. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileImageCleanupLivenessTest : ProfilePublicationFixture() {
    private val x = "file:///stored-X"
    private val y = "file:///A-selected-Y"

    private fun holdA(): CompletableDeferred<Result<Unit, DataError.LocalDatabase>> {
        load(storedProfile().copy(imageUri = x))
        action(AddEditProfileUiAction.TitleChanged("A"))
        action(AddEditProfileUiAction.ImageUriSelected(y))
        val gate = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.writeGates["A"] = gate
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(y, repository.writes.single().imageUri)
        assertEquals(x, repository.profiles.single().imageUri)
        assertTrue(vm.uiState.value.isSaving); assertTrue(images.started.isEmpty())
        return gate
    }

    private fun bEdits() {
        action(AddEditProfileUiAction.TitleChanged("B"))
        action(AddEditProfileUiAction.BarrelTwistChanged("20"))
        action(AddEditProfileUiAction.ZeroTempChanged("25"))
    }

    private fun assertAPersistedWithoutBPublication(current: AddEditProfileUiState, serialized: String?) {
        assertEquals("A", requireNotNull(repository.activeProfile.value).title)
        assertEquals(y, requireNotNull(repository.activeProfile.value).imageUri)
        assertTrue(repository.profiles.any { it.title == "A" && it.imageUri == y })
        assertEquals("Old A completion preserves full B UI state", current, vm.uiState.value)
        assertEquals(serialized, handle.get<String>("profile_form_draft"))
        assertFalse(vm.uiState.value.saveSuccess)
        assertFalse("Old captured cleanup must not call delete for currently retained X", images.started.contains(x))
        assertFalse("No completed repository deletion of retained X", images.completed.contains(x))
    }

    @Test fun oldACleanupPreservesXHydratedAndSelectedBySameIdB() {
        val a = holdA()
        action(AddEditProfileUiAction.ResetForm); action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(x, vm.uiState.value.selectedImageUri); bEdits()
        val current = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        a.complete(Result.Success(Unit)); drain(); assertAPersistedWithoutBPublication(current, serialized)
        assertEquals(2, repository.writes.size)
    }

    @Test fun oldACleanupPreservesXCapturedByIndependentlyAuthorizedBusyB() {
        val a = holdA()
        action(AddEditProfileUiAction.ResetForm); action(AddEditProfileUiAction.InitWithProfile("existing")); drain(); bEdits()
        val b = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.writeGates["B"] = b
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(x, repository.writes.last().imageUri); assertEquals("B", repository.writes.last().title)
        assertTrue(vm.uiState.value.isSaving)
        val current = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        a.complete(Result.Success(Unit)); drain(); assertAPersistedWithoutBPublication(current, serialized)
        assertTrue(vm.uiState.value.isSaving)
        b.complete(Result.Success(Unit)); drain()
        assertEquals("B", requireNotNull(repository.activeProfile.value).title)
        assertEquals(x, requireNotNull(repository.activeProfile.value).imageUri)
        assertFalse(images.completed.contains(x)); assertTrue(vm.uiState.value.saveSuccess); assertNull(draft())
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test fun oldACleanupConservativelyPreservesXWhileBProfileHydrationIsUnresolved() {
        val a = holdA()
        val read = CompletableDeferred<List<ShootingProfile>>()
        repository.reads.add(read)
        action(AddEditProfileUiAction.ResetForm); action(AddEditProfileUiAction.InitWithProfile("existing")); drain(); bEdits()
        assertNull(vm.uiState.value.selectedImageUri)
        val current = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        a.complete(Result.Success(Unit)); drain(); assertAPersistedWithoutBPublication(current, serialized)
        read.complete(listOf(storedProfile().copy(imageUri = x))); drain()
        assertEquals(x, vm.uiState.value.selectedImageUri); assertEquals("B", vm.uiState.value.profileTitle)
        assertEquals("20", vm.uiState.value.barrelTwistInches); assertEquals("25", vm.uiState.value.zeroTemperatureCelsius)
        assertFalse(images.completed.contains(x)); assertFalse(vm.uiState.value.saveSuccess)
    }

    @Test fun oldACleanupConservativelyPreservesXWhileBSettingsHydrationIsUnresolved() {
        val a = holdA()
        val read = CompletableDeferred<UserSettings>(); settings.reads.add(read)
        action(AddEditProfileUiAction.ResetForm); action(AddEditProfileUiAction.InitWithProfile("existing")); drain(); bEdits()
        assertNull(vm.uiState.value.selectedImageUri)
        val current = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        a.complete(Result.Success(Unit)); drain(); assertAPersistedWithoutBPublication(current, serialized)
        read.complete(UserSettings()); drain()
        assertEquals(x, vm.uiState.value.selectedImageUri); assertEquals("B", vm.uiState.value.profileTitle)
        assertFalse(images.completed.contains(x)); assertFalse(vm.uiState.value.saveSuccess)
    }

    @Test fun successfulASaveSubmitsNoDeletionBeforeBSelectsX() {
        val a = holdA()
        a.complete(Result.Success(Unit)); drain()
        assertTrue(images.started.isEmpty())
        assertEquals(emptyList<String?>(), images.completed)
        assertFalse(vm.uiState.value.isSaving)
        assertTrue(vm.uiState.value.saveSuccess)
        assertEquals(y, repository.profiles.single().imageUri)
        action(AddEditProfileUiAction.ResetForm); action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        action(AddEditProfileUiAction.ImageUriSelected(x)); bEdits()
        val current = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        drain()
        assertEquals(current, vm.uiState.value); assertEquals(serialized, handle.get<String>("profile_form_draft"))
        assertFalse(vm.uiState.value.saveSuccess)
        assertTrue("Favorites never submits the delete; explicit external deletion remains separate", images.started.isEmpty())
        assertFalse(images.completed.contains(x))
        assertEquals(x, vm.uiState.value.selectedImageUri)
    }
}
