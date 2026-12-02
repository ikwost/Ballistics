package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Literal readiness policy: no automatic queue; only a post-hydration explicit Save writes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileInitializationSaveEligibilityTest : ProfilePublicationFixture() {
    private fun earlyEdits() {
        action(AddEditProfileUiAction.TitleChanged("Early title"))
        action(AddEditProfileUiAction.BarrelTwistChanged("20"))
        action(AddEditProfileUiAction.ZeroTempChanged("25"))
        action(AddEditProfileUiAction.ImageUriSelected("file:///early-obsolete"))
        action(AddEditProfileUiAction.ImageUriSelected("file:///early-selected"))
    }

    private fun assertRejected(state: AddEditProfileUiState, serialized: String?) {
        assertEquals("Premature Save must not persist a default or existing profile", emptyList<ShootingProfile>(), repository.writes)
        assertNull("Premature Save must not activate", repository.activeProfile.value)
        assertEquals(emptyList<String?>(), images.started)
        assertEquals(emptyList<String?>(), images.completed)
        assertEquals("Rejection preserves all visible edits/errors/modal/busy/success state", state, vm.uiState.value)
        assertEquals("Rejection preserves the exact serialized draft", serialized, handle.get<String>("profile_form_draft"))
        assertFalse(vm.uiState.value.saveSuccess)
    }

    private fun hydratedExplicitSave() {
        val hydrated = vm.uiState.value
        assertEquals("existing", hydrated.id); assertTrue(hydrated.isEditing)
        assertEquals("Early title", hydrated.profileTitle)
        assertEquals("20", hydrated.barrelTwistInches); assertEquals("25", hydrated.zeroTemperatureCelsius)
        assertEquals("168", hydrated.bulletGrain); assertEquals("2800", hydrated.velocityValue)
        assertEquals("1.2", hydrated.bulletLengthInches); assertEquals("42.0", hydrated.zeroLatitudeDegrees)
        assertEquals("file:///early-selected", hydrated.selectedImageUri)
        assertTrue(hydrated.isModified); assertFalse(hydrated.isSaving); assertFalse(hydrated.saveSuccess)
        assertEquals("existing", requireNotNull(draft()).profileId)
        assertEquals("Early title", requireNotNull(draft()).profileTitle)
        assertTrue("Rejected Save is never automatically queued after hydration", repository.writes.isEmpty())
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals("Persistence plus existing activation write", 2, repository.writes.size)
        repository.writes.forEach { saved ->
            assertEquals("existing", saved.id); assertEquals("Early title", saved.title)
            assertEquals("168", saved.bulletGrain); assertEquals("2800", saved.velocityFps)
            assertEquals(20f, saved.barrelTwistInches, 0f); assertEquals(1.2f, saved.bulletLengthInches, 0f)
            assertEquals(25f, saved.zeroTemperatureCelsius, 0f); assertEquals(42f, saved.zeroLatitudeDegrees, 0f)
            assertEquals(995f, saved.zeroPressureHpa, 0f); assertEquals(61f, saved.zeroRelativeHumidityPercent, 0f)
            assertEquals(18f, saved.zeroPowderTempCelsius, 0f); assertEquals(3f, saved.zeroLookAngleDegrees, 0f)
            assertEquals(123f, saved.zeroAzimuthDegrees, 0f); assertEquals(2f, saved.zeroCrosswindMps, 0f)
            assertEquals(.01f, saved.zeroOffsetElevationMeters, 0f); assertEquals(-.02f, saved.zeroOffsetWindageMeters, 0f)
            assertEquals("G7", saved.dragModelName); assertEquals(1.75f, saved.powderTempSensitivityFpsPerF, 0f)
            assertEquals(1.025f, saved.trueClickValueRatio, 0f); assertEquals("retained-reticle", saved.defaultReticleId)
            assertEquals("file:///early-selected", saved.imageUri)
        }
        assertEquals("existing", requireNotNull(repository.activeProfile.value).id)
        assertEquals("Early title", requireNotNull(repository.activeProfile.value).title)
        assertEquals(emptyList<String?>(), images.started)
        assertEquals(emptyList<String?>(), images.completed)
        assertTrue(vm.uiState.value.saveSuccess); assertNull(draft())
    }

    @Test fun predispatchInitThenEditsThenSaveRejectsAndLaterExplicitSaveKeepsExistingMetadata() {
        repository.profiles = listOf(storedProfile())
        action(AddEditProfileUiAction.InitWithProfile("existing"))
        earlyEdits()
        val state = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        action(AddEditProfileUiAction.SaveProfile)
        assertRejected(state, serialized)
        drain(); hydratedExplicitSave()
    }

    @Test fun profileReadPendingSaveRejectsAndHydratedExplicitSaveUsesExistingId() {
        val gate = CompletableDeferred<List<ShootingProfile>>()
        repository.profiles = listOf(storedProfile()); repository.reads.add(gate)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(1, repository.readStarts); assertEquals(0, settings.readStarts)
        earlyEdits()
        val state = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertRejected(state, serialized)
        gate.complete(listOf(storedProfile())); drain(); hydratedExplicitSave()
    }

    @Test fun settingsReadPendingSaveRejectsAndHydratedExplicitSaveUsesExistingId() {
        val gate = CompletableDeferred<UserSettings>()
        repository.profiles = listOf(storedProfile()); settings.reads.add(gate)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        assertEquals(1, repository.readStarts); assertEquals(1, settings.readStarts)
        earlyEdits()
        val state = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertRejected(state, serialized)
        gate.complete(UserSettings()); drain(); hydratedExplicitSave()
    }

    @Test fun constructorDefaultFormAllowsValidExplicitSaveWithoutDeletingImages() {
        earlyEdits()
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(2, repository.writes.size)
        assertEquals("Early title", requireNotNull(repository.activeProfile.value).title)
        assertEquals("file:///early-selected", requireNotNull(repository.activeProfile.value).imageUri)
        assertEquals(emptyList<String?>(), images.started)
        assertEquals(emptyList<String?>(), images.completed)
        assertTrue(vm.uiState.value.saveSuccess); assertNull(draft())
    }

    @Test fun saveAfterResetWithoutReentryRejectsWithoutDefaultProfileEffects() {
        load(); action(AddEditProfileUiAction.ResetForm); earlyEdits()
        val state = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        action(AddEditProfileUiAction.SaveProfile); drain(); assertRejected(state, serialized)
    }

    @Test fun newProfileInitializerPendingAlsoRejectsUntilExplicitReadySave() {
        val gate = CompletableDeferred<UserSettings>(); settings.reads.add(gate)
        action(AddEditProfileUiAction.InitWithProfile(null)); drain(); earlyEdits()
        val state = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        action(AddEditProfileUiAction.SaveProfile); drain(); assertRejected(state, serialized)
        gate.complete(UserSettings()); drain()
        assertTrue(repository.writes.isEmpty()); assertNull(repository.activeProfile.value)
        assertEquals("Early title", vm.uiState.value.profileTitle)
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(2, repository.writes.size); assertTrue(vm.uiState.value.saveSuccess)
    }

    @Test fun initializerPublishingDuringHistoricallyAcceptedSaveCannotLoseBusyOrThrowOnSecondClick() {
        val read = CompletableDeferred<List<ShootingProfile>>()
        val write = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.profiles = listOf(storedProfile()); repository.reads.add(read)
        repository.writeGates["Early title"] = write
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain(); earlyEdits()
        action(AddEditProfileUiAction.SaveProfile); drain()
        val prematureWriteCount = repository.writes.size
        read.complete(listOf(storedProfile())); drain()
        // Bounded historical defect probe: repaired rejection never waits for an early write.
        if (prematureWriteCount > 0) {
            val serialized = handle.get<String>("profile_form_draft")
            val second = runCatching { action(AddEditProfileUiAction.SaveProfile) }
            assertNull("Second busy Save must be a benign rejection, not a synchronous exception", second.exceptionOrNull())
            assertTrue("Initializer publication must retain a held same-generation save busy flag", vm.uiState.value.isSaving)
            assertEquals(prematureWriteCount, repository.writes.size)
            assertEquals(serialized, handle.get<String>("profile_form_draft"))
        }
        assertEquals("Initializer-pending Save must be rejected", 0, prematureWriteCount)
        assertFalse(vm.uiState.value.isSaving); assertFalse(vm.uiState.value.saveSuccess)
        assertNull(repository.activeProfile.value)
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals("existing", repository.writes.single().id); assertTrue(vm.uiState.value.isSaving)
        val held = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        assertNull(runCatching { action(AddEditProfileUiAction.SaveProfile) }.exceptionOrNull())
        drain(); assertEquals(held, vm.uiState.value); assertEquals(serialized, handle.get<String>("profile_form_draft"))
        assertEquals(1, repository.writes.size)
        write.complete(Result.Success(Unit)); drain()
        assertEquals(2, repository.writes.size); assertTrue(repository.writes.all { it.id == "existing" })
        assertTrue(vm.uiState.value.saveSuccess); assertFalse(vm.uiState.value.isSaving)
    }

    @Test fun readyHeldSaveSecondClickBenignlyRejectsAndKeepsFullBusyState() {
        load(); action(AddEditProfileUiAction.TitleChanged("Held ready"))
        val gate = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.writeGates["Held ready"] = gate
        action(AddEditProfileUiAction.SaveProfile); drain()
        val held = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        assertTrue(held.isSaving); assertFalse(held.isSaveEnabled)
        assertNull(runCatching { action(AddEditProfileUiAction.SaveProfile) }.exceptionOrNull())
        drain(); assertEquals(held, vm.uiState.value); assertEquals(serialized, handle.get<String>("profile_form_draft"))
        assertEquals(1, repository.writes.size); assertNull(repository.activeProfile.value)
        gate.complete(Result.Success(Unit)); drain()
        assertEquals(2, repository.writes.size); assertTrue(vm.uiState.value.saveSuccess)
        assertFalse(vm.uiState.value.isSaving); assertNull(draft())
    }
}
