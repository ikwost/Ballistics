package com.eli.testai.core.designsystem.ui.ballistics

import app.cash.turbine.test
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeTargetRepository : TargetRepository {
    private val _activeProfile = MutableStateFlow<ShootingProfile?>(null)
    override val activeProfile: StateFlow<ShootingProfile?> = _activeProfile

    override suspend fun setActiveShootingProfile(profile: ShootingProfile?) {
        _activeProfile.value = profile
    }

    override fun getShootingProfiles(): Flow<List<ShootingProfile>> = MutableStateFlow(emptyList())

    override suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase> {
        _activeProfile.value = profile
        return Result.Success(Unit)
    }

    override suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }

    override suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase> {
        return Result.Success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class BallisticTableViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var useCase: CalculateBallisticTrajectoryUseCase
    private lateinit var repository: TargetRepository
    private lateinit var viewModel: BallisticTableViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        useCase = CalculateBallisticTrajectoryUseCase(testDispatcher)
        repository = FakeTargetRepository()
        viewModel = BallisticTableViewModel(useCase, repository)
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

    @Test
    fun `AddCustomDistance with invalid input emits ShowSnackbar event`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiEvent.test {
            viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("-50"))
            viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertTrue("Event should be ShowSnackbar", event is BallisticTableUiEvent.ShowSnackbar)
            val msg = (event as BallisticTableUiEvent.ShowSnackbar).message
            assertTrue("Message should be StringResource", msg is com.eli.testai.core.designsystem.ui.util.UiText.StringResource)
            assertEquals(com.eli.testai.R.string.invalid_distance_error, (msg as com.eli.testai.core.designsystem.ui.util.UiText.StringResource).resId)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ShareTable emits ShareTableAsImage event`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiEvent.test {
            viewModel.onAction(BallisticTableUiAction.ShareTable)
            testDispatcher.scheduler.advanceUntilIdle()

            val event = awaitItem()
            assertTrue("Event should be ShareTableAsImage", event is BallisticTableUiEvent.ShareTableAsImage)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

