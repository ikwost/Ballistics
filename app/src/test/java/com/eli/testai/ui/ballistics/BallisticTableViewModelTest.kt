package com.eli.testai.ui.ballistics

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(ExperimentalCoroutinesApi::class)
class BallisticTableViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var useCase: CalculateBallisticTrajectoryUseCase
    private lateinit var context: Context
    private lateinit var viewModel: BallisticTableViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        useCase = CalculateBallisticTrajectoryUseCase(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        viewModel = BallisticTableViewModel(useCase, context)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Success with default params`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Initial state should be Success", state is BallisticTableUiState.Success)

        val successState = state as BallisticTableUiState.Success
        assertEquals(100f, successState.params.zeroDistance, 0.1f)
        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, successState.params.ammoPreset)
    }

    @Test
    fun `SelectAmmoPreset updates ammo preset and recalculates`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.SelectAmmoPreset(AmmoTrajectoryPreset.WIN_308_M118LR))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, state.params.ammoPreset)
        assertEquals(790f, state.params.muzzleVelocityMps, 0.1f)
    }

    @Test
    fun `ToggleUnitSystem switches between Metric and Imperial`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(TrajectoryUnitSystem.IMPERIAL))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(TrajectoryUnitSystem.IMPERIAL, state.params.unitSystem)
    }

    @Test
    fun `AddCustomDistance inserts valid custom distance`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("175"))
        viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertTrue("Custom 175m distance should be added", state.params.customDistances.contains(175f))
    }
}
