package com.eli.ballisticspec.ui.favorites

import android.net.Uri
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.data.repository.AndroidImageFileRepository
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.usecase.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files

/** Real cleanup/use-case/repository and disposable bytes; independent IO queue controls unlink. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileImageRetentionTest : ProfilePublicationFixture() {
    private val io = StandardTestDispatcher(TestCoroutineScheduler())
    private lateinit var directory: File
    private lateinit var cleanup: CleanUpTempImageUseCase
    private lateinit var owner: ViewModelStore
    private val originalBytes = byteArrayOf(0, 17, 42, 127, -1)

    @Before fun realImages() {
        directory = Files.createTempDirectory(RuntimeEnvironment.getApplication().cacheDir.toPath(), "favorites-retention-").toFile()
        cleanup = CleanUpTempImageUseCase(AndroidImageFileRepository(RuntimeEnvironment.getApplication(), io))
        vm = AddEditProfileViewModel(cases.copy(cleanUpTempImage = cleanup), handle)
        owner = ViewModelStore().apply { put("real-images", vm) }
    }

    @After fun closeRealImages() {
        owner.clear()
        directory.deleteRecursively()
    }

    private fun photo(name: String): File = File(directory, "profile_photo_$name.jpg").apply { writeBytes(originalBytes) }
    private fun uri(file: File): String = Uri.fromFile(file).toString()
    private fun survives(vararg files: File) = files.forEach {
        assertTrue("Retain existing form image bytes: ${it.name}", it.isFile)
        assertArrayEquals(originalBytes, it.readBytes())
    }
    private fun drainIoAndMain() { repeat(6) { io.scheduler.runCurrent(); drain() } }

    @Test fun saveReplacementRetainsBaselineIntermediateAndSelectedBytes() {
        val x = photo("baseline"); val y = photo("intermediate"); val z = photo("selected")
        load(storedProfile().copy(imageUri = uri(x)))
        action(AddEditProfileUiAction.ImageUriSelected(uri(y)))
        action(AddEditProfileUiAction.ImageUriSelected(uri(z)))
        action(AddEditProfileUiAction.SaveProfile); drain(); drainIoAndMain()
        assertEquals(uri(z), repository.profiles.single().imageUri)
        assertEquals(repository.profiles.single(), repository.activeProfile.value)
        assertTrue(vm.uiState.value.saveSuccess); assertFalse(vm.uiState.value.isSaving); assertNull(draft())
        survives(x, y, z)
    }

    @Test fun saveRemovalRetainsFormerImageBytesAndPersistsNull() {
        val x = photo("removed")
        load(storedProfile().copy(imageUri = uri(x)))
        action(AddEditProfileUiAction.RemoveImage)
        action(AddEditProfileUiAction.SaveProfile); drain(); drainIoAndMain()
        assertNull(repository.profiles.single().imageUri)
        assertTrue(vm.uiState.value.saveSuccess); assertNull(vm.uiState.value.selectedImageUri); assertNull(draft())
        survives(x)
    }

    @Test fun discardRetainsAllEnteredUrisIncludingAnotherProfilesImage() {
        val x = photo("stored"); val y = photo("shared"); val z = photo("discarded")
        val saved = storedProfile().copy(imageUri = uri(x))
        val other = storedProfile("other", "Other").copy(imageUri = uri(y))
        repository.profiles = listOf(saved, other)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        action(AddEditProfileUiAction.ImageUriSelected(uri(y)))
        action(AddEditProfileUiAction.ImageUriSelected(uri(z)))
        action(AddEditProfileUiAction.DiscardDraft); drain(); drainIoAndMain()
        assertEquals(listOf(saved, other), repository.profiles); assertTrue(repository.writes.isEmpty())
        assertEquals(AddEditProfileUiState(), vm.uiState.value); assertNull(draft())
        survives(x, y, z)
    }

    @Test fun resetAndReuseRetainsBytesAfterDelayedOldSaveAndIoQueueDrain() {
        val x = photo("reused"); val y = photo("A_selected")
        load(storedProfile().copy(imageUri = uri(x)))
        action(AddEditProfileUiAction.TitleChanged("A"))
        action(AddEditProfileUiAction.ImageUriSelected(uri(y)))
        val a = CompletableDeferred<Result<Unit, DataError.LocalDatabase>>()
        repository.writeGates["A"] = a
        action(AddEditProfileUiAction.SaveProfile); drain()
        assertEquals(uri(y), repository.writes.single().imageUri); survives(x, y)
        a.complete(Result.Success(Unit)); drain() // Old policy queues an actual IO delete here.
        assertEquals(uri(y), repository.profiles.single().imageUri)
        survives(x, y)
        action(AddEditProfileUiAction.ResetForm)
        action(AddEditProfileUiAction.InitWithProfile("existing")); drain()
        action(AddEditProfileUiAction.TitleChanged("B"))
        action(AddEditProfileUiAction.ImageUriSelected(uri(x)))
        val current = vm.uiState.value; val serialized = handle.get<String>("profile_form_draft")
        drainIoAndMain()
        assertEquals(current, vm.uiState.value); assertEquals(serialized, handle.get<String>("profile_form_draft"))
        assertEquals(uri(x), vm.uiState.value.selectedImageUri); assertFalse(vm.uiState.value.saveSuccess)
        assertEquals("A", repository.activeProfile.value?.title)
        survives(x, y)
    }

    @Test fun partialSettingsFailureRetainsBytesAndRetryUsesSameNewProfileIdentity() {
        val x = photo("retry_old"); val y = photo("retry_selected")
        var fail = true
        val failingSettings = object : UserSettingsRepository {
            override val userSettings = MutableStateFlow(UserSettings())
            override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
                if (fail) throw java.io.IOException("settings after completed profile writes")
                userSettings.value = transform(userSettings.value)
            }
            override suspend fun resetToDefaults() { userSettings.value = UserSettings() }
        }
        val session = object : ActiveSessionRepository {
            override val activeCalibration = MutableStateFlow(TargetCalibration())
            override fun updateCalibration(calibration: TargetCalibration) { activeCalibration.value = calibration }
            override fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration) { activeCalibration.value = transform(activeCalibration.value) }
            override fun resetCalibration() { activeCalibration.value = TargetCalibration() }
        }
        owner.clear()
        vm = AddEditProfileViewModel(cases.copy(
            saveFavoriteProfile = SaveFavoriteProfileUseCase(repository, SelectActiveProfileUseCase(repository, failingSettings, session)),
            cleanUpTempImage = cleanup, observeUserSettings = ObserveUserSettingsUseCase(failingSettings)
        ), handle)
        owner.put("retry", vm)
        action(AddEditProfileUiAction.InitWithProfile(null)); drain()
        action(AddEditProfileUiAction.TitleChanged("Retry"))
        action(AddEditProfileUiAction.ImageUriSelected(uri(x)))
        action(AddEditProfileUiAction.ImageUriSelected(uri(y)))
        action(AddEditProfileUiAction.SaveProfile); drain(); drainIoAndMain()
        val id = repository.profiles.single().id
        assertEquals(uri(y), repository.profiles.single().imageUri)
        assertFalse(vm.uiState.value.saveSuccess); assertFalse(vm.uiState.value.isSaving)
        assertEquals(com.eli.ballisticspec.core.common.R.string.err_profile_save_failed, vm.uiState.value.nameErrorResId)
        assertNotNull(draft()); survives(x, y)
        fail = false
        action(AddEditProfileUiAction.SaveProfile); drain(); drainIoAndMain()
        assertEquals(listOf(id), repository.profiles.map { it.id })
        assertEquals(setOf(id), repository.writes.map { it.id }.toSet())
        assertEquals(uri(y), repository.activeProfile.value?.imageUri)
        assertTrue(vm.uiState.value.saveSuccess); assertFalse(vm.uiState.value.isSaving); assertNull(draft())
        survives(x, y)
    }

    @Test fun explicitCleanupOutsideFavoritesStillUnlinksAcceptedQueuedFile() {
        val x = photo("explicit_cleanup")
        var completed = false
        val deletion = CoroutineScope(dispatcher).launch { cleanup(uri(x)); completed = true }
        drain()
        assertTrue(deletion.isActive); assertFalse(completed); survives(x)
        // A caller can retain/reuse the URI while the already accepted repository delete is queued.
        load(storedProfile().copy(imageUri = uri(x)))
        assertEquals(uri(x), vm.uiState.value.selectedImageUri)
        drainIoAndMain()
        assertTrue(completed); assertFalse(x.exists())
        assertEquals(uri(x), vm.uiState.value.selectedImageUri)
    }
}
