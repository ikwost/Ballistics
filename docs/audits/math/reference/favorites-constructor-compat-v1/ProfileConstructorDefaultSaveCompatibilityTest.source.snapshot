package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.VelocityUnit
import kotlinx.coroutines.CompletableDeferred
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/** Established default new-form Save contract, before any Init action. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileConstructorDefaultSaveCompatibilityTest : ProfilePublicationFixture() {
    @Test fun constructorDefaultValidSaveGeneratesIdentityActivatesAndPublishesOwnedSuccess() {
        drain()
        assertNull(vm.uiState.value.id)
        assertFalse(vm.uiState.value.isEditing)
        action(AddEditProfileUiAction.TitleChanged("Constructor rifle"))
        action(AddEditProfileUiAction.VelocityChanged("2900"))
        action(AddEditProfileUiAction.GrainChanged("168"))
        action(AddEditProfileUiAction.BcChanged("0.5"))
        action(AddEditProfileUiAction.DistanceChanged("200"))
        action(AddEditProfileUiAction.ZeroDistanceChanged("100"))
        action(AddEditProfileUiAction.NotesChanged("Default form compatibility"))
        action(AddEditProfileUiAction.ImageUriSelected("file:///constructor-selected"))
        val gate = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.writeGates["Constructor rifle"] = gate
        action(AddEditProfileUiAction.SaveProfile)
        drain()
        assertEquals("A valid constructor/default form authorizes persistence", 1, repository.writes.size)
        val saved = repository.writes.single()
        assertEquals(saved.id, UUID.fromString(saved.id).toString())
        assertEquals("Constructor rifle", saved.title)
        assertEquals("168", saved.bulletGrain)
        assertEquals("2900", saved.velocityFps)
        assertEquals(VelocityUnit.FEET_PER_SECOND.name, saved.velocityUnitName)
        assertEquals(0.5f, saved.ballisticCoefficient, 0f)
        assertEquals(200f, saved.distanceYards, 0f)
        assertEquals(100f, saved.zeroDistanceYards, 0f)
        assertEquals(DistanceUnit.YARDS.name, saved.distanceUnitName)
        assertEquals("Default form compatibility", saved.notes)
        assertEquals("file:///constructor-selected", saved.imageUri)
        assertTrue(vm.uiState.value.isSaving)
        assertFalse(vm.uiState.value.saveSuccess)
        assertNull(repository.activeProfile.value)
        assertNotNull(draft())
        gate.complete(Result.Success(Unit))
        drain()
        assertEquals(2, repository.writes.size)
        assertEquals(saved, repository.profiles.single())
        assertEquals(saved, repository.activeProfile.value)
        assertEquals(saved.id, repository.writes.last().id)
        assertTrue(vm.uiState.value.saveSuccess)
        assertFalse(vm.uiState.value.isSaving)
        assertNull(draft())
        assertTrue(images.completed.isEmpty())
        action(AddEditProfileUiAction.SaveSuccessConsumed)
        assertFalse(vm.uiState.value.saveSuccess)
    }
}
