package com.eli.ballisticspec.shottimer.service

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.usecase.*
import com.eli.ballisticspec.shottimer.ui.*
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShotTimerDraftPublicationTest {
    private class PublishingRepository : ShotTimerRepository {
        val draft = MutableStateFlow<ShotTimerSession?>(null)
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        override fun getLatestDraftStream(): Flow<ShotTimerSession?> = draft
        override fun getSessionsStream(): Flow<List<ShotTimerSession>> = flowOf(emptyList())
        override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> = flowOf(null)
        override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> {
            draft.value = session
            entered.complete(Unit)
            release.await()
            return Result.Success(Unit)
        }
        override suspend fun clearDraft(): Result<Unit, DataError.LocalDatabase> {
            draft.value = null
            return Result.Success(Unit)
        }
        override suspend fun saveSession(session: ShotTimerSession): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
        override suspend fun deleteSession(sessionId: String): Result<Unit, DataError.LocalDatabase> = Result.Success(Unit)
    }

    private fun publication(reset: Boolean) = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val repo = PublishingRepository()
        val save = SaveShotTimerDraftUseCase(repo)
        val observe = ObserveLatestShotTimerDraftUseCase(repo)
        val owner = save.ownership.invalidate()
        val active = mockk<ObserveActiveProfileUseCase>()
        val profiles = mockk<GetShootingProfilesUseCase>()
        val settings = mockk<ObserveUserSettingsUseCase>()
        every { active() } returns flowOf(null)
        every { profiles() } returns flowOf(emptyList())
        every { settings() } returns flowOf(UserSettings())
        val vm = ShotTimerViewModel(ShotTimerUseCases(
            SaveShotTimerSessionUseCase(repo), save, ClearShotTimerDraftUseCase(repo), observe,
            CalculateShotSplitsUseCase(), mockk(), profiles, active, settings,
            ObserveShotTimerSessionsUseCase(repo), DeleteShotTimerSessionUseCase(repo)),
            AppSnackbarManager(), SavedStateHandle())
        val store = ViewModelStore().apply { put("timer", vm) }
        val states = mutableListOf<TimerState>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.uiState.collect { states += (it as ShotTimerUiState.Ready).timerState }
        }
        val shots = listOf(ShotRecord("shot-A", "A", 1, 600L, 600L))
        val draft = ShotTimerSession("A", "published", 1000L, 600L, 1, 600L, 0L, 0L, 0L,
            isDraft = true, shots = shots)
        var write: Deferred<Result<Unit, DataError.LocalDatabase>>? = null
        try {
            runCurrent()
            assertEquals(TimerState.Idle, (vm.uiState.value as ShotTimerUiState.Ready).timerState)
            write = async { save.saveOwned(owner, draft) }
            runCurrent()
            assertTrue(repo.entered.isCompleted)
            assertFalse(write.isCompleted)
            assertEquals(draft, repo.draft.value)
            assertEquals(TimerState.Idle, (vm.uiState.value as ShotTimerUiState.Ready).timerState)
            if (reset) { vm.onAction(ShotTimerUiAction.ResetTimer); runCurrent() }
            repo.release.complete(Unit)
            runCurrent()
            assertEquals(Result.Success(Unit), write.await())
            val ready = vm.uiState.value as ShotTimerUiState.Ready
            if (reset) {
                assertNull(repo.draft.value)
                assertEquals(TimerState.Idle, ready.timerState)
                assertFalse(states.any { it is TimerState.Stopped })
            } else {
                assertEquals(
                    TimerState.Stopped(
                        totalTimeMillis = 600L,
                        shotCount = 1,
                        splits = shots,
                        isParExceeded = false,
                        drillPreset = DrillPreset.FREE_PRACTICE
                    ),
                    ready.timerState
                )
                assertEquals(shots, ready.splits)
                assertEquals(600L, ready.metrics.totalTimeMs)
            }
        } finally {
            repo.release.complete(Unit)
            runCurrent()
            write?.join()
            collector.cancel()
            store.clear()
            runCurrent()
            Dispatchers.resetMain()
        }
    }

    @Test fun currentOwnerEmissionBeforeSuccessfulReturnRestoresUnboundIdleViewModel() = publication(false)
    @Test fun resetDuringPublicationHoldRejectsCompletionAndRestoration() = publication(true)
}
