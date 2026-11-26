package com.eli.ballisticspec.shottimer.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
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
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import com.eli.ballisticspec.shottimer.ui.state.DrillTimingMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
class ShotTimerDraftRestoreAndSaveTest {
    private val testDispatcher = StandardTestDispatcher()
    private val draftFlow = MutableStateFlow<ShotTimerSession?>(null)
    private val savedSessions = mutableListOf<ShotTimerSession>()
    private var draftClears = 0

    private val repo = object : ShotTimerRepository {
        override fun getLatestDraftStream(): Flow<ShotTimerSession?> = draftFlow
        override fun getSessionsStream(): Flow<List<ShotTimerSession>> = flowOf(emptyList())
        override fun getSessionByIdStream(sessionId: String): Flow<ShotTimerSession?> = flowOf(null)
        override suspend fun saveDraft(session: ShotTimerSession): Result<Unit, com.eli.ballisticspec.core.model.DataError.LocalDatabase> {
            draftFlow.value = session
            return Result.Success(Unit)
        }
        override suspend fun clearDraft(): Result<Unit, com.eli.ballisticspec.core.model.DataError.LocalDatabase> {
            draftClears++
            draftFlow.value = null
            return Result.Success(Unit)
        }
        override suspend fun saveSession(session: ShotTimerSession): Result<Unit, com.eli.ballisticspec.core.model.DataError.LocalDatabase> {
            savedSessions += session
            return Result.Success(Unit)
        }
        override suspend fun deleteSession(sessionId: String): Result<Unit, com.eli.ballisticspec.core.model.DataError.LocalDatabase> =
            Result.Success(Unit)
    }

    private lateinit var useCases: ShotTimerUseCases

    private fun sampleDraft(): ShotTimerSession {
        val shots = listOf(
            ShotRecord("s1", "draft-id", 1, 1100L, 1100L),
            ShotRecord("s2", "draft-id", 2, 320L, 1420L)
        )
        return ShotTimerSession(
            id = "draft-id",
            title = "Draft",
            timestampEpochMillis = 100L,
            totalTimeMillis = 1420L,
            shotCount = 2,
            firstShotMillis = 1100L,
            averageSplitMillis = 320L,
            bestSplitMillis = 320L,
            worstSplitMillis = 320L,
            parTimeMillis = 2500L,
            sensitivityThreshold = 0.65f,
            echoLockoutMs = 150,
            rangeEnvironment = RangeEnvironment.INDOOR_REVERB,
            operatingMode = TimerOperatingMode.DRY_FIRE,
            drillPreset = DrillPreset.BILL_DRILL,
            isDraft = true,
            shots = shots,
            stageTimeLimitMillis = 8000L
        )
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        savedSessions.clear()
        draftClears = 0
        draftFlow.value = null
        val observeDraft = ObserveLatestShotTimerDraftUseCase(repo)
        val saveDraft = SaveShotTimerDraftUseCase(repo)
        val clearDraft = ClearShotTimerDraftUseCase(repo)
        val activeProfile = mockk<ObserveActiveProfileUseCase>()
        val profiles = mockk<GetShootingProfilesUseCase>()
        val settings = mockk<ObserveUserSettingsUseCase>()
        val selectProfile = mockk<SelectActiveProfileUseCase>(relaxed = true)
        every { activeProfile() } returns flowOf(null)
        every { profiles() } returns flowOf(emptyList())
        every { settings() } returns flowOf(UserSettings())
        coEvery { selectProfile(any()) } returns Result.Success(Unit)

        useCases = ShotTimerUseCases(
            saveSession = SaveShotTimerSessionUseCase(repo),
            saveDraft = saveDraft,
            clearDraft = clearDraft,
            observeLatestDraft = observeDraft,
            calculateShotSplits = CalculateShotSplitsUseCase(),
            selectActiveProfile = selectProfile,
            getShootingProfiles = profiles,
            observeActiveProfile = activeProfile,
            observeUserSettings = settings,
            observeSessions = ObserveShotTimerSessionsUseCase(repo),
            deleteSession = DeleteShotTimerSessionUseCase(repo)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun raceA_restoredDraftIsNotWipedWhenFreshIdleServiceBindsAndRebinds() = runTest(testDispatcher) {
        val draft = sampleDraft()
        draftFlow.value = draft
        val vm = ShotTimerViewModel(useCases, AppSnackbarManager(), SavedStateHandle())
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(vm.serviceCoordinator.serviceState.value.timerState is TimerState.Stopped)

        // Fresh service after process death / rotation emits Idle: must NOT wipe restored Stopped state.
        val freshController1 = mockk<ShotTimerController>(relaxed = true)
        every { freshController1.timerState } returns MutableStateFlow(TimerState.Idle)
        every { freshController1.liveRmsFlow } returns MutableStateFlow(0f)
        vm.bindController(freshController1)
        testDispatcher.scheduler.advanceUntilIdle()

        val afterBind = vm.serviceCoordinator.serviceState.value.timerState as TimerState.Stopped
        assertEquals(2, afterBind.shotCount)
        assertEquals(draft.shots, afterBind.splits)

        // Rotation unbind + rebind still preserves restored state.
        vm.unbindController()
        val freshController2 = mockk<ShotTimerController>(relaxed = true)
        every { freshController2.timerState } returns MutableStateFlow(TimerState.Idle)
        every { freshController2.liveRmsFlow } returns MutableStateFlow(0f)
        vm.bindController(freshController2)
        testDispatcher.scheduler.advanceUntilIdle()

        val afterRotate = vm.serviceCoordinator.serviceState.value.timerState as TimerState.Stopped
        assertEquals(draft.shots, afterRotate.splits)
    }

    @Test
    fun raceB_boundIdleControllerSaveUsesRestoredDraftAndPreservesImmutableSnapshot() = runTest(testDispatcher) {
        val vm = ShotTimerViewModel(useCases, AppSnackbarManager(), SavedStateHandle())
        val freshController = mockk<ShotTimerController>(relaxed = true)
        every { freshController.timerState } returns MutableStateFlow(TimerState.Idle)
        every { freshController.liveRmsFlow } returns MutableStateFlow(0f)

        // Service connects BEFORE Room emits restored draft.
        vm.bindController(freshController)
        testDispatcher.scheduler.advanceUntilIdle()

        val draft = sampleDraft()
        draftFlow.value = draft
        testDispatcher.scheduler.advanceUntilIdle()

        // Post-stop config edits must NOT corrupt saved session metadata (M3).
        vm.onAction(ShotTimerUiAction.SelectDrillTiming(DrillTimingMode.CUSTOM, 9999L, 12000L))
        vm.onAction(ShotTimerUiAction.SelectOperatingMode(TimerOperatingMode.LIVE_FIRE))

        vm.uiState.test {
            awaitItem()
            testDispatcher.scheduler.advanceUntilIdle()
            val ready = expectMostRecentItem() as ShotTimerUiState.Ready
            assertEquals(2, ready.splits.size)

            vm.onAction(ShotTimerUiAction.SaveSession("", "notes", null, defaultTitle = "Localized Bill Drill"))
            testDispatcher.scheduler.advanceUntilIdle()

            val saved = savedSessions.single()
            assertEquals("Localized Bill Drill", saved.title)
            assertEquals(2, saved.shotCount)
            assertEquals(draft.shots, saved.shots)
            assertEquals(1420L, saved.totalTimeMillis)
            assertEquals(2500L, saved.parTimeMillis)
            assertEquals(8000L, saved.stageTimeLimitMillis)
            assertEquals(TimerOperatingMode.DRY_FIRE, saved.operatingMode)
            assertEquals(RangeEnvironment.INDOOR_REVERB, saved.rangeEnvironment)
            assertEquals(1, draftClears)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun recordingElapsedTicksEmitOnElapsedFlowWithoutRecomposingUiState() = runTest(testDispatcher) {
        val vm = ShotTimerViewModel(useCases, AppSnackbarManager(), SavedStateHandle())
        val controllerState = MutableStateFlow<TimerState>(TimerState.Recording(100L, 0, emptyList()))
        val controller = mockk<ShotTimerController>(relaxed = true)
        every { controller.timerState } returns controllerState
        every { controller.liveRmsFlow } returns MutableStateFlow(0f)

        vm.uiState.test {
            awaitItem() // initial
            vm.bindController(controller)
            testDispatcher.scheduler.advanceUntilIdle()
            val recordingUi = awaitItem() as ShotTimerUiState.Ready
            assertTrue(recordingUi.timerState is TimerState.Recording)

            controllerState.value = TimerState.Recording(140L, 0, emptyList())
            controllerState.value = TimerState.Recording(180L, 0, emptyList())
            testDispatcher.scheduler.advanceUntilIdle()
            expectNoEvents()
        }

        vm.elapsedMillisFlow.test {
            assertEquals(180L, expectMostRecentItem())
        }
    }

    @Test
    fun saveNullTimingStoppedSnapshotDoesNotInheritPostRunSetupEdits() = runTest(testDispatcher) {
        val vm = ShotTimerViewModel(useCases, AppSnackbarManager(), SavedStateHandle())
        draftFlow.value = sampleDraft().copy(parTimeMillis = null, stageTimeLimitMillis = null)
        testDispatcher.scheduler.advanceUntilIdle()

        vm.uiState.test {
            awaitItem()
            vm.onAction(ShotTimerUiAction.SelectDrillTiming(DrillTimingMode.CUSTOM, 9999L, 12000L))
            testDispatcher.scheduler.advanceUntilIdle()
            expectMostRecentItem()

            vm.onAction(ShotTimerUiAction.SaveSession("Custom Run", "", null))
            testDispatcher.scheduler.advanceUntilIdle()

            val saved = savedSessions.single()
            org.junit.Assert.assertNull(saved.parTimeMillis)
            org.junit.Assert.assertNull(saved.stageTimeLimitMillis)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
