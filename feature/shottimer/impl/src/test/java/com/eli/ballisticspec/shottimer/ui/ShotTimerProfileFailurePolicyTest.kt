package com.eli.ballisticspec.shottimer.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.ShotTimerDraftOwnership
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class ShotTimerProfileFailurePolicyTest {
    private val dispatcher = StandardTestDispatcher()
    private val cases = mockk<ShotTimerUseCases>(relaxed = true)
    private val messages = AppSnackbarManager()
    private val store = ViewModelStore()
    private lateinit var scope: CoroutineScope
    private lateinit var vm: ShotTimerViewModel
    private val profile = ShootingProfile("stored", "Stored", 100f, "308_WIN", "INCHES", "MOA_QUARTER", "Rifle", "168", "2800")
    @Before fun before() {
        Dispatchers.setMain(dispatcher)
        every { cases.observeActiveProfile() } returns flowOf(null)
        every { cases.getShootingProfiles() } returns flowOf(listOf(profile))
        every { cases.observeUserSettings() } returns flowOf(UserSettings())
        every { cases.observeLatestDraft() } returns flowOf(null)
        every { cases.observeLatestDraft.ownership } returns ShotTimerDraftOwnership.forRepository(mockk(relaxed = true))
        every { cases.observeSessions() } returns flowOf(emptyList())
        every { cases.calculateShotSplits } returns CalculateShotSplitsUseCase()
        vm = ShotTimerViewModel(cases, messages, SavedStateHandle())
        store.put("timer", vm)
        scope = CoroutineScope(SupervisorJob() + dispatcher)
        scope.launch { vm.uiState.collect() }
        vm.onAction(ShotTimerUiAction.SetCustomRifle("My rifle", "My caliber"))
        dispatcher.scheduler.runCurrent()
    }
    @After fun after() { store.clear(); scope.cancel(); Dispatchers.resetMain() }
    private fun state() = vm.uiState.value as ShotTimerUiState.Ready
    @Test fun failedSelection_preservesCustomRifleAndReportsFailure() {
        coEvery { cases.selectActiveProfile(profile) } returns Result.Error(UnitSynchronizationError.SETTINGS_WRITE_FAILED)
        vm.onAction(ShotTimerUiAction.SelectProfile(profile))
        dispatcher.scheduler.runCurrent()
        assertEquals("My rifle", state().displayRifleName)
        assertEquals("My caliber", state().displayCaliberName)
        assertTrue(state().isCustomRifle)
        assertEquals(listOf(AppSnackbar.Favorites.FailedToLoadProfiles), messages.messages.value.map { it.snackbar })
    }
    @Test fun pendingSelection_retainsCustomRifleUntilSuccessfulCompletion() {
        val answer = CompletableDeferred<Result<Unit, UnitSynchronizationError>>()
        coEvery { cases.selectActiveProfile(profile) } coAnswers { answer.await() }
        vm.onAction(ShotTimerUiAction.SelectProfile(profile))
        dispatcher.scheduler.runCurrent()
        assertTrue(state().isCustomRifle)
        answer.complete(Result.Success(Unit))
        dispatcher.scheduler.runCurrent()
        assertFalse(state().isCustomRifle)
        assertTrue(messages.messages.value.isEmpty())
    }
    @Test fun cancelledSelection_retainsCustomRifleWithoutFailureMessage() {
        coEvery { cases.selectActiveProfile(profile) } throws CancellationException("cancelled boundary")
        vm.onAction(ShotTimerUiAction.SelectProfile(profile))
        dispatcher.scheduler.runCurrent()
        assertTrue(state().isCustomRifle)
        assertEquals("My rifle", state().displayRifleName)
        assertTrue(messages.messages.value.isEmpty())
    }
}
