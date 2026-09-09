package com.eli.ballisticspec.shottimer.ui.history

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import com.eli.ballisticspec.domain.usecase.ClearShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.GetShootingProfilesUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.ballisticspec.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import com.eli.ballisticspec.shottimer.ui.ShotTimerUseCases
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShotTimerHistoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val observeSessionsUseCase: ObserveShotTimerSessionsUseCase = mockk()
    private val deleteSessionUseCase: DeleteShotTimerSessionUseCase = mockk()
    private val appSnackbarManager = AppSnackbarManager()

    private lateinit var useCases: ShotTimerUseCases
    private lateinit var viewModel: ShotTimerHistoryViewModel

    private val testSession = ShotTimerSession(
        id = "session_1",
        title = "Bill Drill Practice",
        timestampEpochMillis = 1700000000000L,
        totalTimeMillis = 2450L,
        shotCount = 6,
        firstShotMillis = 1200L,
        averageSplitMillis = 250L,
        bestSplitMillis = 200L,
        worstSplitMillis = 300L,
        parTimeMillis = 3000L,
        sensitivityThreshold = 0.80f,
        echoLockoutMs = 100,
        rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
        operatingMode = TimerOperatingMode.LIVE_FIRE,
        fkProfileId = null,
        profileName = "AR-15 / M4",
        fkTargetAnalysisId = null,
        notes = "Clean runs",
        shots = emptyList()
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { observeSessionsUseCase() } returns flowOf(listOf(testSession))
        coEvery { deleteSessionUseCase(any()) } returns Result.Success(Unit)

        useCases = ShotTimerUseCases(
            saveSession = mockk(),
            saveDraft = mockk(),
            clearDraft = mockk(),
            observeLatestDraft = mockk(),
            calculateShotSplits = CalculateShotSplitsUseCase(),
            selectActiveProfile = mockk(relaxed = true),
            getShootingProfiles = mockk(),
            observeActiveProfile = mockk(),
            observeUserSettings = mockk(),
            observeSessions = observeSessionsUseCase,
            deleteSession = deleteSessionUseCase
        )

        viewModel = ShotTimerHistoryViewModel(
            useCases = useCases,
            appSnackbarManager = appSnackbarManager
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateLoadsSessions() = runTest(testDispatcher) {
        viewModel.uiState.test {
            val loading = awaitItem()
            assertEquals(ShotTimerHistoryUiState.Loading, loading)

            val success = awaitItem() as ShotTimerHistoryUiState.Success
            assertEquals(1, success.sessions.size)
            assertEquals("Bill Drill Practice", success.sessions[0].title)
            assertEquals(6, success.sessions[0].shotCount)
        }
    }

    @Test
    fun testDeleteSessionSuccessShowsSnackbar() = runTest(testDispatcher) {
        viewModel.onAction(ShotTimerHistoryUiAction.DeleteSession("session_1"))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { deleteSessionUseCase("session_1") }
        val messages = appSnackbarManager.messages.value
        assertTrue(messages.any { it.snackbar == AppSnackbar.ShotTimer.SessionDeleted })
    }

    @Test
    fun testDeleteSessionFailureShowsErrorSnackbar() = runTest(testDispatcher) {
        coEvery { deleteSessionUseCase("session_fail") } returns Result.Error(DataError.LocalDatabase.WRITE_FAILED)

        viewModel.onAction(ShotTimerHistoryUiAction.DeleteSession("session_fail"))
        testDispatcher.scheduler.advanceUntilIdle()

        val messages = appSnackbarManager.messages.value
        assertTrue(messages.any { it.snackbar == AppSnackbar.ShotTimer.SessionDeleteFailed })
    }
}
