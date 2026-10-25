package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.ble.*
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class AerodynamicJumpPublicationTest {
    private val dispatcher = StandardTestDispatcher()
    private val calculate: CalculateSniperSolutionUseCase = mockk()
    private val profile = ShootingProfile(id = "w17", title = "Software fixture", distanceYards = 100f,
        caliberName = "308_WIN", unitSymbol = "INCHES", turretIncrementName = "MIL_TENTH",
        rifleName = "Fixture", bulletGrain = "175", velocityFps = "2600", dragModelName = "G7",
        ballisticCoefficient = .243f, zeroDistanceYards = 100f, defaultReticleId = "mil_dot",
        barrelTwistInches = 8f, bulletLengthInches = 1.25f)
    private lateinit var vm: SniperViewModel
    private fun solution(aj: Float): SniperFiringSolution = mockk(relaxed = true) {
        every { aerodynamicJumpMil } returns aj
    }
    private fun create(useCase: CalculateSniperSolutionUseCase = calculate, activeProfile: ShootingProfile = profile): SniperViewModel {
        val observe: ObserveActiveProfileUseCase = mockk()
        val sensor: DeviceSensorRepository = mockk()
        val ble: BlePeripheralRepository = mockk()
        every { observe() } returns flowOf(activeProfile)
        every { sensor.observeSensors() } returns emptyFlow()
        every { ble.liveData } returns MutableStateFlow<BlePeripheralData?>(null)
        return SniperViewModel(observe, useCase, GetReticleDefinitionsUseCase(), sensor,
            mockk(relaxed = true), dispatcher, blePeripheralRepository = ble)
    }
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } returns solution(.025f)
        vm = create()
    }
    @After fun teardown() { Dispatchers.resetMain() }
    private fun assertPublished(expected: SniperFiringSolution) {
        assertSame(expected, vm.uiState.value.solution)
        assertEquals(expected.aerodynamicJumpMil.toRawBits(), vm.uiState.value.aerodynamicJumpMil.toRawBits())
    }
    @Test fun initialPrimaryValueIsPublishedExactly() = runTest(dispatcher) {
        assertEquals(0f, vm.uiState.value.aerodynamicJumpMil, 0f)
        advanceUntilIdle()
        assertEquals(.025f.toRawBits(), vm.uiState.value.aerodynamicJumpMil.toRawBits())
    }
    @Test fun windEditIsNeutralWhilePrimaryPausedThenPublishesSignedValue() = runTest(dispatcher) {
        advanceUntilIdle()
        val started = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        val next = solution(-.0375f)
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } coAnswers {
            assertEquals(5f, arg<WindBracket>(4).speedAverageMps, 0f)
            assertEquals(3f, arg<WindBracket>(4).directionClockHour, 0f)
            started.complete(Unit); release.await(); next
        }
        vm.onAction(SniperUiAction.UpdateWindSpeed(5f, 6f))
        vm.onAction(SniperUiAction.UpdateWindDirection(3f))
        assertEquals(0f, vm.uiState.value.aerodynamicJumpMil, 0f)
        advanceTimeBy(30); runCurrent(); assertTrue(started.isCompleted)
        assertNull(vm.uiState.value.solution); assertEquals(0f, vm.uiState.value.aerodynamicJumpMil, 0f)
        release.complete(Unit); runCurrent(); assertPublished(next)
    }
    private fun unavailable(cancelled: Boolean) = runTest(dispatcher) {
        advanceUntilIdle()
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } coAnswers {
            if (cancelled) throw CancellationException("fixture") else throw IllegalArgumentException("fixture")
        }
        vm.onAction(SniperUiAction.UpdateWindDirection(9f)); advanceUntilIdle()
        assertNull(vm.uiState.value.solution); assertEquals(0f, vm.uiState.value.aerodynamicJumpMil, 0f)
        val recovered = solution(-.0375f)
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } returns recovered
        vm.onAction(SniperUiAction.UpdateWindDirection(3f)); advanceUntilIdle(); assertPublished(recovered)
    }
    @Test fun ordinaryFailureClearsAjAndRecoveryPublishes() = unavailable(false)
    @Test fun cancelledPrimaryRemainsNeutralAndRecoveryPublishes() = unavailable(true)
    private fun stale(fails: Boolean) = runTest(dispatcher) {
        advanceUntilIdle()
        val started = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        val newer = solution(-.0375f)
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } coAnswers {
            if (arg<WindBracket>(4).directionClockHour == 9f) {
                started.complete(Unit); withContext(NonCancellable) { release.await() }
                if (fails) throw IllegalArgumentException("stale")
                solution(.025f)
            } else newer
        }
        try {
            vm.onAction(SniperUiAction.UpdateWindDirection(9f)); advanceTimeBy(30); runCurrent()
            assertTrue(started.isCompleted)
            vm.onAction(SniperUiAction.UpdateWindDirection(3f)); advanceTimeBy(30); runCurrent()
            assertPublished(newer)
        } finally { release.complete(Unit); runCurrent() }
        assertPublished(newer)
    }
    @Test fun staleNoncooperativeSuccessCannotOverwriteNewPrimaryAj() = stale(false)
    @Test fun staleNoncooperativeFailureCannotClearNewPrimaryAj() = stale(true)
    @Test fun lateInactiveCardCannotPublishItsAjAsPrimary() = runTest(dispatcher) {
        advanceUntilIdle()
        val started = CompletableDeferred<Unit>(); val release = CompletableDeferred<Unit>()
        val primary = solution(.025f); val card = solution(-.0375f)
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } coAnswers {
            if (arg<SniperTargetInput>(3).distanceMeters == 600f) {
                started.complete(Unit); release.await(); card
            } else primary
        }
        vm.onAction(SniperUiAction.AddRangeCardTarget("inactive", 600f))
        advanceTimeBy(30); runCurrent(); assertTrue(started.isCompleted)
        assertNull(vm.uiState.value.solution); assertEquals(0f, vm.uiState.value.aerodynamicJumpMil, 0f)
        release.complete(Unit); runCurrent()
        assertPublished(primary); assertSame(card, vm.uiState.value.rangeCardTargets.single().solution)
    }
    @Test fun realProfileTwistAndLengthPublishActualSolverAjAtFiveMetersPerSecond() = runTest(dispatcher) {
        val actual = CalculateSniperSolutionUseCase(dispatcher)
        vm = create(actual); advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateWindSpeed(5f, 6f))
        vm.onAction(SniperUiAction.UpdateWindDirection(3f)); advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(8f, state.activeProfile!!.barrelTwistInches!!, 0f)
        assertEquals(1.25f, state.activeProfile!!.bulletLengthInches!!, 0f)
        assertEquals(5f, state.windBracket.speedAverageMps, 0f)
        assertEquals(3f, state.windBracket.directionClockHour, 0f)
        val expected = actual(profile, state.zeroConditions, state.atmosphere, state.targetInput, state.windBracket)
        assertTrue(expected.gyroscopicStabilityFactorSg != 1.5f)
        assertTrue(expected.aerodynamicJumpMil > 0f)
        assertEquals(expected.aerodynamicJumpMil.toRawBits(), state.aerodynamicJumpMil.toRawBits())
        assertEquals(expected.aerodynamicJumpMil.toRawBits(), state.solution!!.aerodynamicJumpMil.toRawBits())
    }

    @Test fun realLeftHandProfilePublishesNegativePrimaryAj() = runTest(dispatcher) {
        val actual = CalculateSniperSolutionUseCase(dispatcher)
        val left = profile.copy(twistDirectionName = "LEFT_HAND")
        vm = create(actual, left); advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateWindSpeed(5f, 6f))
        vm.onAction(SniperUiAction.UpdateWindDirection(3f)); advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals("LEFT_HAND", state.activeProfile!!.twistDirectionName)
        val expected = actual(
            dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
            calibratedMuzzleVelocityMps = UnitConverterUtil.fpsToMps(2600f),
            powderTempSensitivityFpsPerF = 0f, totalSightHeightInches = GunTypePreset.AR15.baseSightHeightInches,
            zeroConditions = state.zeroConditions, currentAtmosphere = state.atmosphere,
            targetInput = state.targetInput, windBracket = state.windBracket,
            barrelTwistInches = 8f, bulletLengthInches = 1.25f,
            caliberDiameterInches = .308f, twistDirectionRight = false
        )
        assertEquals(expected, state.solution)
        assertTrue(state.solution!!.aerodynamicJumpMil < -1e-6f)
        assertTrue(state.solution!!.spinDriftMil < -1e-6f)
        assertEquals(state.solution!!.aerodynamicJumpMil.toRawBits(), state.aerodynamicJumpMil.toRawBits())
    }
}
