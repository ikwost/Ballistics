package com.eli.ballisticspec.ui.ballistics

import androidx.lifecycle.SavedStateHandle
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BallisticEnergyPreferenceTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MutableStateFlow(UserSettings(unitSystem = MeasurementUnitSystem.METRIC, distanceUnit = DistanceUnit.METERS))
    private val calculate = mockk<CalculateBallisticTrajectoryUseCase>()
    private lateinit var vm: BallisticTableViewModel
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        val profile = mockk<ObserveActiveProfileUseCase>()
        val calibration = mockk<ObserveActiveCalibrationUseCase>()
        val observeSettings = mockk<ObserveUserSettingsUseCase>()
        every { profile() } returns flowOf(null)
        every { calibration() } returns MutableStateFlow(TargetCalibration())
        every { observeSettings() } returns settings
        coEvery { calculate(any()) } answers {
            val p = firstArg<BallisticTrajectoryParams>()
            Result.Success(BallisticTrajectoryResult(p, emptyList(), nearZeroDistance = null,
                farZeroDistance = p.zeroDistance, apexDistance = 50f, apexHeightDeviation = 1f))
        }
        vm = BallisticTableViewModel(BallisticUseCases(calculate, profile, observeSettings, calibration), SavedStateHandle())
    }
    @After fun teardown() { Dispatchers.resetMain() }
    @Test fun energyOnlyUpdatesPreserveSolvedSnapshotBeforeAndAfterLocalOverride() = runTest(dispatcher) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        advanceUntilIdle()
        coVerify(atLeast = 1) { calculate(any()) }
        assertEquals(MeasurementUnitSystem.METRIC, (vm.uiState.value as BallisticTableUiState.Success).unitSystem)
        for (localOverride in listOf(false, true)) {
            if (localOverride) {
                vm.onAction(BallisticTableUiAction.ToggleUnitSystem(MeasurementUnitSystem.IMPERIAL))
                advanceUntilIdle()
                coVerify(atLeast = 1) { calculate(any()) }
            }
            val before = vm.uiState.value as BallisticTableUiState.Success
            clearMocks(calculate, answers = false)
            for (energy in listOf(EnergyUnit.JOULES, EnergyUnit.FOOT_POUNDS, EnergyUnit.JOULES)) {
                settings.value = settings.value.copy(energyUnit = energy)
                advanceUntilIdle()
                val after = vm.uiState.value as BallisticTableUiState.Success
                assertEquals(energy, after.energyUnit)
                assertEquals(before.params, after.params)
                assertSame(before.result, after.result)
                assertEquals(DistanceUnit.METERS, settings.value.distanceUnit)
                if (localOverride) assertEquals(MeasurementUnitSystem.IMPERIAL, after.unitSystem)
            }
            coVerify(exactly = 0) { calculate(any()) }
        }
    }
}
