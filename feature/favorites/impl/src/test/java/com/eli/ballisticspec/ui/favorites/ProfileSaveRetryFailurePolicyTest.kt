package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.common.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileSaveRetryFailurePolicyTest {
    private val dispatcher=StandardTestDispatcher()
    private lateinit var f: PartialProfileWriteFixture
    @Before fun before() { Dispatchers.setMain(dispatcher); f=PartialProfileWriteFixture() }
    @After fun after() { f.close(); Dispatchers.resetMain() }
    @Test fun newSave_settingsFailure_retryCompletesOneSameIdRecord() = runTest(dispatcher) {
        testScheduler.runCurrent()
        f.form.onAction(AddEditProfileUiAction.InitWithProfile(null))
        testScheduler.runCurrent()
        f.form.onAction(AddEditProfileUiAction.TitleChanged("Retry rifle"))
        f.form.onAction(AddEditProfileUiAction.VelocityChanged("2800"))
        f.form.onAction(AddEditProfileUiAction.GrainChanged("168"))
        f.form.onAction(AddEditProfileUiAction.BcChanged("0.5"))
        f.settings.failUpdate=true
        f.form.onAction(AddEditProfileUiAction.SaveProfile)
        testScheduler.runCurrent()
        val saved=f.profiles.rows.value.single()
        assertFalse(f.form.uiState.value.saveSuccess)
        assertFalse(f.form.uiState.value.isSaving)
        assertEquals(R.string.err_profile_save_failed, f.form.uiState.value.nameErrorResId)
        f.settings.failUpdate=false
        f.form.onAction(AddEditProfileUiAction.SaveProfile)
        testScheduler.runCurrent()
        assertEquals(listOf(saved.id), f.profiles.rows.value.map { it.id })
        assertEquals("All persistence attempts belong to the same new profile", setOf(saved.id), f.profiles.writes.map { it.id }.toSet())
        assertTrue("Retry must finish rather than reject its own title as duplicate", f.form.uiState.value.saveSuccess)
        assertNull(f.form.uiState.value.nameErrorResId)
        assertEquals(2, f.settings.updates)
    }
}
