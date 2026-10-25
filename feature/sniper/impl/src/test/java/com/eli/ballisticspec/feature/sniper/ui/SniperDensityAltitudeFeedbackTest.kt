package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class SniperDensityAltitudeFeedbackTest {
    private val dispatcher = StandardTestDispatcher()
    private val calculate: CalculateSniperSolutionUseCase = mockk()
    private val solution: SniperFiringSolution = mockk(relaxed = true)
    private lateinit var vm: SniperViewModel
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        val observe: ObserveActiveProfileUseCase = mockk()
        val sensors: DeviceSensorRepository = mockk()
        every { observe() } returns flowOf(null)
        every { sensors.observeSensors() } returns emptyFlow()
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } returns solution
        vm = SniperViewModel(observe, calculate, GetReticleDefinitionsUseCase(), sensors,
            mockk<FetchOnlineAtmosphericDataUseCase>(), defaultDispatcher = dispatcher)
    }
    @After fun teardown() { Dispatchers.resetMain() }
    private fun verifySolves(count: Int) {
        coVerify(exactly = count) { calculate.invoke(profile = any(), zeroConditions = any(),
            currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
    }
    @Test fun rejectionPreservesWholeStateExceptFeedbackAndDoesNotSolve() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateManualTemperature(20f)); advanceUntilIdle()
        vm.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
        val before = vm.uiState.value
        assertSame(solution, before.solution)
        clearMocks(calculate, answers = false)
        for ((action, reason) in listOf(
            SniperUiAction.ApplyDensityAltitude(Float.NaN, 20f) to DensityAltitudeRejection.InvalidInput,
            SniperUiAction.ApplyDensityAltitude(-609.6f, 50f) to DensityAltitudeRejection.UnsupportedCombination)) {
            vm.onAction(action); advanceUntilIdle()
            assertEquals(before.copy(densityAltitudeRejection = reason), vm.uiState.value)
            assertSame(before.solution, vm.uiState.value.solution)
        }
        verifySolves(0)
    }
    @Test fun editDismissAndReopenClearWithoutSolvesAndSuccessSolvesOnce() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateManualTemperature(20f)); advanceUntilIdle()
        clearMocks(calculate, answers = false)
        vm.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
        repeat(3) { index ->
            vm.onAction(SniperUiAction.ApplyDensityAltitude(-609.6f, 50f))
            assertEquals(DensityAltitudeRejection.UnsupportedCombination, vm.uiState.value.densityAltitudeRejection)
            vm.onAction(when(index) {
                0 -> SniperUiAction.EditDensityAltitudeDraft
                1 -> SniperUiAction.SetDensityAltitudeDialogVisible(false)
                else -> SniperUiAction.SetDensityAltitudeDialogVisible(true)
            })
            assertNull(vm.uiState.value.densityAltitudeRejection)
        }
        advanceUntilIdle(); verifySolves(0)
        vm.onAction(SniperUiAction.ApplyDensityAltitude(1000f, 30f)); advanceUntilIdle()
        assertFalse(vm.uiState.value.showDensityAltitudeDialog)
        assertNull(vm.uiState.value.densityAltitudeRejection)
        assertEquals(DataProvenance.CALCULATED_TOOL, vm.uiState.value.pressureProvenance)
        assertEquals(DataProvenance.CALCULATED_TOOL, vm.uiState.value.temperatureProvenance)
        assertEquals(DataProvenance.MANUAL_INPUT, vm.uiState.value.humidityProvenance)
        verifySolves(1)
    }
    @Test fun existingManualHumidityActionAllowsRecoveryWithLatestHumidity() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateManualHumidity(Float.NaN)); advanceUntilIdle()
        vm.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
        val before = vm.uiState.value
        clearMocks(calculate, answers = false)
        vm.onAction(SniperUiAction.ApplyDensityAltitude(0f, 30f)); advanceUntilIdle()
        assertEquals(before.copy(densityAltitudeRejection = DensityAltitudeRejection.InvalidHumidity), vm.uiState.value)
        verifySolves(0)
        vm.onAction(SniperUiAction.UpdateManualHumidity(100f)); advanceUntilIdle()
        clearMocks(calculate, answers = false)
        vm.onAction(SniperUiAction.ApplyDensityAltitude(0f, 30f)); advanceUntilIdle()
        assertEquals(1082.0514f, vm.uiState.value.atmosphere.stationPressureHpa, 0.002f)
        assertEquals(100f, vm.uiState.value.atmosphere.relativeHumidityPercent, 0f)
        assertNull(vm.uiState.value.densityAltitudeRejection)
        verifySolves(1)
    }
}
