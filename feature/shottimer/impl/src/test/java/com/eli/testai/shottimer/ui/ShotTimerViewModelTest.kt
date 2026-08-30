package com.eli.testai.shottimer.ui

import app.cash.turbine.test
import com.eli.testai.core.model.RangeEnvironment
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.StartDelayMode
import com.eli.testai.core.model.TimerOperatingMode
import com.eli.testai.core.model.TimerState
import com.eli.testai.core.model.UserSettings
import com.eli.testai.domain.usecase.CalculateShotSplitsUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.SaveShotTimerSessionUseCase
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
import org.junit.Before
import org.junit.Test

import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class ShotTimerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val saveSessionUseCase: SaveShotTimerSessionUseCase = mockk()
    private val calculateShotSplitsUseCase = CalculateShotSplitsUseCase()
    private val selectActiveProfileUseCase: SelectActiveProfileUseCase = mockk(relaxed = true)
    private val getShootingProfilesUseCase: GetShootingProfilesUseCase = mockk()
    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase = mockk()
    private val observeUserSettingsUseCase: ObserveUserSettingsUseCase = mockk()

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
        every { observeUserSettingsUseCase() } returns flowOf(UserSettings())
        coEvery { saveSessionUseCase(any()) } returns Result.Success(Unit)

        viewModel = ShotTimerViewModel(
            saveSessionUseCase = saveSessionUseCase,
            calculateShotSplitsUseCase = calculateShotSplitsUseCase,
            selectActiveProfileUseCase = selectActiveProfileUseCase,
            getShootingProfilesUseCase = getShootingProfilesUseCase,
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            observeUserSettingsUseCase = observeUserSettingsUseCase
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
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
    fun testSelectGunTypePresetSetsDisplayRifle() = runTest(testDispatcher) {
        viewModel.uiState.test {
            awaitItem() // initial
            awaitItem() // loaded

            viewModel.onAction(ShotTimerUiAction.SelectGunTypePreset(com.eli.testai.core.model.GunTypePreset.BOLT_ACTION))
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
}


