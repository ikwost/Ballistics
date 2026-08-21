package com.eli.testai.ui.ballistics

import app.cash.turbine.test
import com.eli.testai.core.model.AmmoTrajectoryPreset
import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.ShotGroup
import com.eli.testai.core.model.ShotGroupResult
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.TrajectoryUnitSystem
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveBallisticTrajectoryDataUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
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
        val observeActiveProfile = ObserveActiveProfileUseCase(repository)
        viewModel = BallisticTableViewModel(
            useCases = BallisticUseCases(
                calculateBallisticTrajectory = useCase,
                observeActiveProfile = observeActiveProfile,
                observeBallisticTrajectoryData = ObserveBallisticTrajectoryDataUseCase(
                    observeActiveProfileUseCase = observeActiveProfile,
                    calculateBallisticTrajectoryUseCase = useCase,
                    defaultDispatcher = testDispatcher
                )
            ),
            savedStateHandle = androidx.lifecycle.SavedStateHandle()
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Success with default params`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Initial state should be Success", state is BallisticTableUiState.Success)

        val successState = state as BallisticTableUiState.Success
        assertEquals(100f, successState.params.zeroDistance, 0.1f)
        assertEquals(AmmoTrajectoryPreset.NATO_556_M855, successState.params.ammoPreset)
    }

    @Test
    fun `SelectAmmoPreset updates ammo preset and recalculates`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.SelectAmmoPreset(AmmoTrajectoryPreset.WIN_308_M118LR))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(AmmoTrajectoryPreset.WIN_308_M118LR, state.params.ammoPreset)
        assertEquals(790f, state.params.muzzleVelocityMps, 0.1f)
    }

    @Test
    fun `ToggleUnitSystem switches between Metric and Imperial`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.ToggleUnitSystem(TrajectoryUnitSystem.IMPERIAL))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertEquals(TrajectoryUnitSystem.IMPERIAL, state.params.unitSystem)
    }

    @Test
    fun `AddCustomDistance inserts valid custom distance`() = runTest {
        backgroundScope.launch(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("175"))
        viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value as BallisticTableUiState.Success
        assertTrue("Custom 175m distance should be added", state.params.customDistances.contains(175f))
    }

    @Test
    fun `AddCustomDistance with invalid input adds user message`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            awaitItem() // Loading
            awaitItem() // Initial Success
            
            viewModel.onAction(BallisticTableUiAction.UpdateCustomDistanceInput("-50"))
            awaitItem() // UpdateCustomDistanceInput Success state
            
            viewModel.onAction(BallisticTableUiAction.AddCustomDistance)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = awaitItem() as BallisticTableUiState.Success
            assertTrue("User message should be added", state.userMessages.isNotEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
