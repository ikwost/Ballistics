package com.eli.ballisticspec.shottimer.ui

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.model.UserSettings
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
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShotTimerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val saveSessionUseCase: SaveShotTimerSessionUseCase = mockk()
    private val saveDraftUseCase: SaveShotTimerDraftUseCase = mockk(relaxed = true)
    private val clearDraftUseCase: ClearShotTimerDraftUseCase = mockk(relaxed = true)
    private val observeLatestDraftUseCase: ObserveLatestShotTimerDraftUseCase = mockk()
    private val calculateShotSplitsUseCase = CalculateShotSplitsUseCase()
    private val selectActiveProfileUseCase: SelectActiveProfileUseCase = mockk(relaxed = true)
    private val getShootingProfilesUseCase: GetShootingProfilesUseCase = mockk()
    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase = mockk()
    private val observeUserSettingsUseCase: ObserveUserSettingsUseCase = mockk()
    private val settings = MutableStateFlow(UserSettings())
    private val observeSessionsUseCase: ObserveShotTimerSessionsUseCase = mockk()
    private val deleteSessionUseCase: DeleteShotTimerSessionUseCase = mockk()

    private lateinit var useCases: ShotTimerUseCases
    private lateinit var viewModel: ShotTimerViewModel

    private val testProfile = ShootingProfile(
        id = "p1",
        title = "AR-15 Custom",
        rifleName = "AR-15",
        caliberName = "5.56 NATO",
        distanceYards = 100f,
        unitSymbol = "in",
        turretIncrementName = "1/4 MOA",
        bulletGrain = "77",
        velocityFps = "2750"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { observeActiveProfileUseCase() } returns flowOf(null)
        every { getShootingProfilesUseCase() } returns flowOf(listOf(testProfile))
        every { observeUserSettingsUseCase() } returns settings
        every { observeLatestDraftUseCase() } returns flowOf(null)
        every { observeLatestDraftUseCase.ownership } returns
            com.eli.ballisticspec.domain.usecase.ShotTimerDraftOwnership.forRepository(mockk(relaxed = true))
        every { observeSessionsUseCase() } returns flowOf(emptyList())
        coEvery { saveSessionUseCase(any()) } returns Result.Success(Unit)
        coEvery { saveDraftUseCase(any()) } returns Result.Success(Unit)
        coEvery { clearDraftUseCase() } returns Result.Success(Unit)
        coEvery { selectActiveProfileUseCase(any()) } returns Result.Success(Unit)

        useCases = ShotTimerUseCases(
            saveSession = saveSessionUseCase,
            saveDraft = saveDraftUseCase,
            clearDraft = clearDraftUseCase,
            observeLatestDraft = observeLatestDraftUseCase,
            calculateShotSplits = calculateShotSplitsUseCase,
            selectActiveProfile = selectActiveProfileUseCase,
            getShootingProfiles = getShootingProfilesUseCase,
            observeActiveProfile = observeActiveProfileUseCase,
            observeUserSettings = observeUserSettingsUseCase,
            observeSessions = observeSessionsUseCase,
            deleteSession = deleteSessionUseCase
        )

        val savedStateHandle = androidx.lifecycle.SavedStateHandle()
        val appSnackbarManager = com.eli.ballisticspec.core.ui.AppSnackbarManager()

        viewModel = ShotTimerViewModel(
            useCases = useCases,
            appSnackbarManager = appSnackbarManager,
            savedStateHandle = savedStateHandle
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun bulletWeightPreferenceUpdatesOnlyReadoutStateWithoutTimerOrProfileSideEffects() = runTest(testDispatcher) {
        val controller = mockk<ShotTimerController>(relaxed = true)
        every { controller.timerState } returns MutableStateFlow<TimerState>(TimerState.Recording(1500L, 0))
        every { controller.liveRmsFlow } returns MutableStateFlow(.42f)
        viewModel.bindController(controller)
        val originalConfig = viewModel.configManager.config
        viewModel.uiState.test {
            awaitItem()
            val before = awaitItem() as ShotTimerUiState.Ready
            settings.value = settings.value.copy(bulletWeightUnit = com.eli.ballisticspec.core.model.BulletWeightUnit.GRAMS)
            val grams = awaitItem() as ShotTimerUiState.Ready
            assertEquals(before.copy(bulletWeightUnit = com.eli.ballisticspec.core.model.BulletWeightUnit.GRAMS), grams)
            assertEquals(originalConfig, viewModel.configManager.config)
            settings.value = settings.value.copy(bulletWeightUnit = com.eli.ballisticspec.core.model.BulletWeightUnit.GRAINS)
            assertEquals(before, awaitItem())
        }
        coVerify(exactly = 0) { selectActiveProfileUseCase(any()) }
        io.mockk.verify(exactly = 0) {
            controller.startTimerStage(any(), any(), any(), any(), any(), any(), any(), any(), any())
            controller.updateSensitivityThreshold(any())
            controller.startSensitivityMonitoring(any())
            controller.stopSensitivityMonitoring()
            controller.stopTimerStage()
            controller.resetTimerStage()
        }
    }

    @Test
    fun testInitialUiState() = runTest(testDispatcher) {
        viewModel.uiState.test {
            val initialState = awaitItem() as ShotTimerUiState.Ready
            assertEquals(TimerState.Idle, initialState.timerState)
            assertEquals(StartDelayMode.RANDOM_1_3S, initialState.delayMode)
            assertEquals(0.80f, initialState.sensitivityThreshold)
            assertEquals(100, initialState.echoLockoutMs)
            assertEquals(RangeEnvironment.OUTDOOR_FAST, initialState.rangeEnvironment)
            assertEquals(TimerOperatingMode.LIVE_FIRE, initialState.operatingMode)

            val loadedState = awaitItem() as ShotTimerUiState.Ready
            assertEquals(1, loadedState.availableProfiles.size)
            assertEquals("AR-15 Custom", loadedState.availableProfiles[0].title)
        }
    }

    @Test
    fun testBindControllerConnectsFlows() = runTest(testDispatcher) {
        val mockController = mockk<ShotTimerController>(relaxed = true)
        val mockStateFlow = MutableStateFlow<TimerState>(TimerState.Recording(1500L, 2, emptyList()))
        val mockRmsFlow = MutableStateFlow(0.42f)
        every { mockController.timerState } returns mockStateFlow
        every { mockController.liveRmsFlow } returns mockRmsFlow

        viewModel.uiState.test {
            // Initial item before binding
            awaitItem()

            viewModel.bindController(mockController)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem() as ShotTimerUiState.Ready
            assertTrue(state.timerState is TimerState.Recording)
            assertEquals(2, (state.timerState as TimerState.Recording).shotCount)
            assertEquals(0L, (state.timerState as TimerState.Recording).elapsedMillis)
        }

        viewModel.elapsedMillisFlow.test {
            assertEquals(1500L, awaitItem())
        }

        viewModel.liveRmsFlow.test {
            assertEquals(0.42f, awaitItem())
        }

        viewModel.unbindController()
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(0.0f, viewModel.liveRmsFlow.value)
    }

    @Test
    fun testSelectProfileInvokesUseCase() = runTest(testDispatcher) {
        viewModel.onAction(ShotTimerUiAction.SelectProfile(testProfile))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { selectActiveProfileUseCase(testProfile) }
    }

    @Test
    fun testActionChangesSettingsState() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            viewModel.onAction(ShotTimerUiAction.SelectDelayMode(StartDelayMode.FIXED_2S))
            val state1 = awaitItem() as ShotTimerUiState.Ready
            assertEquals(StartDelayMode.FIXED_2S, state1.delayMode)

            viewModel.onAction(ShotTimerUiAction.SelectSensitivity(0.65f))
            val state2 = awaitItem() as ShotTimerUiState.Ready
            assertEquals(0.65f, state2.sensitivityThreshold)

            viewModel.onAction(ShotTimerUiAction.SelectOperatingMode(TimerOperatingMode.DRY_FIRE))
            val state3 = awaitItem() as ShotTimerUiState.Ready
            assertEquals(TimerOperatingMode.DRY_FIRE, state3.operatingMode)

            viewModel.onAction(ShotTimerUiAction.SelectParTime(2500L))
            val state4 = awaitItem() as ShotTimerUiState.Ready
            assertEquals(2500L, state4.parTimeMillis)
        }
    }

    @Test
    fun invalidSensitivityActionDoesNotReachLiveMonitor() = runTest(testDispatcher) {
        val controller = mockk<ShotTimerController>(relaxed = true)
        every { controller.timerState } returns MutableStateFlow(TimerState.Idle)
        every { controller.liveRmsFlow } returns MutableStateFlow(0f)
        viewModel.bindController(controller)

        viewModel.onAction(ShotTimerUiAction.SelectSensitivity(0.65f))
        viewModel.onAction(ShotTimerUiAction.SelectSensitivity(Float.NaN))

        io.mockk.verify(exactly = 1) { controller.updateSensitivityThreshold(0.65f) }
        io.mockk.verify(exactly = 0) {
            controller.updateSensitivityThreshold(match { it.isNaN() })
            controller.startSensitivityMonitoring(any())
        }
        assertEquals(0.65f, viewModel.configManager.config.sensitivityThreshold, 0f)
    }

    @Test
    fun restoredDraftWithNegativeParIsNotMarkedLate() = runTest(testDispatcher) {
        val shot = ShotRecord(
            id = "shot-1",
            sessionId = "draft-1",
            shotNumber = 1,
            splitTimeMillis = 1_000L,
            absoluteTimeMillis = 1_000L
        )
        val draft = ShotTimerSession(
            id = "draft-1",
            title = "Draft",
            timestampEpochMillis = 1L,
            totalTimeMillis = 1_000L,
            shotCount = 1,
            firstShotMillis = 1_000L,
            averageSplitMillis = 0L,
            bestSplitMillis = 0L,
            worstSplitMillis = 0L,
            parTimeMillis = -1L,
            isDraft = true,
            shots = listOf(shot)
        )
        every { observeLatestDraftUseCase() } returns flowOf(draft)
        val restored = ShotTimerViewModel(
            useCases = useCases,
            appSnackbarManager = com.eli.ballisticspec.core.ui.AppSnackbarManager(),
            savedStateHandle = androidx.lifecycle.SavedStateHandle()
        )

        testDispatcher.scheduler.advanceUntilIdle()
        val state = restored.serviceCoordinator.serviceState.value.timerState as TimerState.Stopped
        assertEquals(1_000L, state.totalTimeMillis)
        assertEquals(false, state.isParExceeded)
        assertNull(restored.configManager.config.parTimeMillis)
    }

    @Test
    fun testSelectGunTypePresetSetsDisplayRifle() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            viewModel.onAction(ShotTimerUiAction.SelectGunTypePreset(com.eli.ballisticspec.core.model.GunTypePreset.BOLT_ACTION))
            val state = awaitItem() as ShotTimerUiState.Ready
            assertEquals("Bolt-Action Precision", state.displayRifleName)
            assertEquals(true, state.isCustomRifle)
        }
    }

    @Test
    fun testSetCustomRifleSetsDisplayRifle() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            viewModel.onAction(ShotTimerUiAction.SetCustomRifle(rifleName = "Tikka T3x 6.5", caliberName = "6.5 Creedmoor"))
            val state = awaitItem() as ShotTimerUiState.Ready
            assertEquals("Tikka T3x 6.5", state.displayRifleName)
            assertEquals("6.5 Creedmoor", state.displayCaliberName)
            assertEquals(true, state.isCustomRifle)
        }
    }

    @Test
    fun testSaveSessionInvokesUseCase() = runTest(testDispatcher) {
        viewModel.onAction(ShotTimerUiAction.SaveSession(title = "Test Drill", notes = "Good splits", linkTargetAnalysisId = null))
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { saveSessionUseCase(match { it.title == "Test Drill" && it.notes == "Good splits" }) }
    }

    @Test
    fun testSelectDrillPresetUpdatesPresetAndParTime() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            viewModel.onAction(ShotTimerUiAction.SelectDrillPreset(com.eli.ballisticspec.core.model.DrillPreset.BILL_DRILL))
            val state = awaitItem() as ShotTimerUiState.Ready
            assertEquals(com.eli.ballisticspec.core.model.DrillPreset.BILL_DRILL, state.drillPreset)
            assertEquals(3000L, state.parTimeMillis)
        }
    }

    @Test
    fun testGenerateFormattedShareTextProducesCleanReport() = runTest(testDispatcher) {
        val shot1 = ShotRecord(id = "s1", sessionId = "sess", shotNumber = 1, splitTimeMillis = 1100L, absoluteTimeMillis = 1100L)
        val shot2 = ShotRecord(id = "s2", sessionId = "sess", shotNumber = 2, splitTimeMillis = 200L, absoluteTimeMillis = 1300L)
        val readyState = ShotTimerUiState.Ready(
            timerState = TimerState.Stopped(1300L, 2, listOf(shot1, shot2)),
            activeProfile = null,
            displayRifleName = "AR-15",
            displayCaliberName = "5.56 NATO",
            isCustomRifle = true,
            availableProfiles = persistentListOf(),
            sensitivityThreshold = 0.80f,
            echoLockoutMs = 100,
            delayMode = StartDelayMode.FIXED_2S,
            parTimeMillis = 2000L,
            rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
            operatingMode = TimerOperatingMode.LIVE_FIRE,
            drillPreset = com.eli.ballisticspec.core.model.DrillPreset.BILL_DRILL,
            highVisHud = false,
            splits = persistentListOf(shot1, shot2),
            metrics = CalculateShotSplitsUseCase.SplitMetrics(1300L, 1100L, 200L, 200L, 200L)
        )

        val report = viewModel.generateFormattedShareText(readyState)
        assertTrue(report.contains("ðŸŽ¯ BallisticSpec Shot Timer Report"))
        assertTrue(report.contains("Bill Drill"))
        assertTrue(report.contains("AR-15 (5.56 NATO)"))
        assertTrue(report.contains("Total Time: 1.30s"))
    }

    @Test
    fun testResetTimerResetsServiceState() = runTest(testDispatcher) {
        viewModel.onAction(ShotTimerUiAction.ResetTimer)
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value as ShotTimerUiState.Ready
        assertEquals(TimerState.Idle, state.timerState)
    }

    @Test
    fun testFreePracticeClearsParTimeInUiState() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            // Set Bill Drill (3000L par)
            viewModel.onAction(ShotTimerUiAction.SelectDrillPreset(com.eli.ballisticspec.core.model.DrillPreset.BILL_DRILL))
            val state1 = awaitItem() as ShotTimerUiState.Ready
            assertEquals(3000L, state1.parTimeMillis)

            // Switch to Free Practice
            viewModel.onAction(ShotTimerUiAction.SelectDrillPreset(com.eli.ballisticspec.core.model.DrillPreset.FREE_PRACTICE))
            val state2 = awaitItem() as ShotTimerUiState.Ready
            assertNull(state2.parTimeMillis)
        }
    }

    @Test
    fun testStartTimerPassesCorrectDelayForFixedAndInstantModes() = runTest(testDispatcher) {
        val mockController = mockk<ShotTimerController>(relaxed = true)
        val mockStateFlow = MutableStateFlow<TimerState>(TimerState.Idle)
        val mockRmsFlow = MutableStateFlow(0.0f)
        every { mockController.timerState } returns mockStateFlow
        every { mockController.liveRmsFlow } returns mockRmsFlow

        viewModel.bindController(mockController)
        testDispatcher.scheduler.advanceUntilIdle()

        // 1. Fixed 2s
        viewModel.onAction(ShotTimerUiAction.SelectDelayMode(StartDelayMode.FIXED_2S))
        viewModel.onAction(ShotTimerUiAction.StartTimer)
        io.mockk.verify(exactly = 1) {
            mockController.startTimerStage(
                delayMs = 2000L,
                sensitivity = 0.80f,
                lockoutMs = 100,
                parTimeMs = null,
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                operatingMode = TimerOperatingMode.LIVE_FIRE
            )
        }
        io.mockk.clearMocks(mockController, answers = false)

        // 2. Fixed 3s
        viewModel.onAction(ShotTimerUiAction.SelectDelayMode(StartDelayMode.FIXED_3S))
        viewModel.onAction(ShotTimerUiAction.StartTimer)
        io.mockk.verify(exactly = 1) {
            mockController.startTimerStage(
                delayMs = 3000L,
                sensitivity = 0.80f,
                lockoutMs = 100,
                parTimeMs = null,
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                operatingMode = TimerOperatingMode.LIVE_FIRE
            )
        }
        io.mockk.clearMocks(mockController, answers = false)

        // 3. Instant 0s
        viewModel.onAction(ShotTimerUiAction.SelectDelayMode(StartDelayMode.INSTANT_0S))
        viewModel.onAction(ShotTimerUiAction.StartTimer)
        io.mockk.verify(exactly = 1) {
            mockController.startTimerStage(
                delayMs = 0L,
                sensitivity = 0.80f,
                lockoutMs = 100,
                parTimeMs = null,
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                operatingMode = TimerOperatingMode.LIVE_FIRE
            )
        }
        io.mockk.clearMocks(mockController, answers = false)

        // 4. Random 1-3s (between 1000 and 3000 ms)
        val slot = io.mockk.slot<Long>()
        viewModel.onAction(ShotTimerUiAction.SelectDelayMode(StartDelayMode.RANDOM_1_3S))
        viewModel.onAction(ShotTimerUiAction.StartTimer)
        io.mockk.verify(exactly = 1) {
            mockController.startTimerStage(
                delayMs = capture(slot),
                sensitivity = 0.80f,
                lockoutMs = 100,
                parTimeMs = null,
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                operatingMode = TimerOperatingMode.LIVE_FIRE
            )
        }
        assertTrue("Delay ${slot.captured} should be between 1000 and 3000ms", slot.captured in 1000L..3000L)
    }
}
