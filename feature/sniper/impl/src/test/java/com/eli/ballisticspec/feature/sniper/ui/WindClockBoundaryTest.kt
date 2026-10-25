package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.ble.*
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.usecase.*
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WindClockBoundaryTest {
    private val dispatcher = StandardTestDispatcher()
    private val calculate: CalculateSniperSolutionUseCase = mockk()
    private lateinit var vm: SniperViewModel
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        val observe: ObserveActiveProfileUseCase = mockk()
        val sensor: DeviceSensorRepository = mockk()
        val ble: BlePeripheralRepository = mockk()
        every { observe() } returns flowOf(ShootingProfile(
            id = "w13-profile", title = "W13 fixed software fixture", distanceYards = 100f,
            caliberName = "308_WIN", unitSymbol = "INCHES", turretIncrementName = "MIL_TENTH",
            rifleName = "Fixture", bulletGrain = "175", velocityFps = "2600", dragModelName = "G7",
            ballisticCoefficient = .243f, zeroDistanceYards = 100f, defaultReticleId = "mil_dot"
        ))
        every { sensor.observeSensors() } returns emptyFlow()
        every { ble.liveData } returns MutableStateFlow<BlePeripheralData?>(null)
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) } returns mockk(relaxed = true)
        vm = SniperViewModel(observe, calculate, GetReticleDefinitionsUseCase(), sensor, mockk(relaxed = true), dispatcher, blePeripheralRepository = ble)
    }
    @After fun teardown() { Dispatchers.resetMain() }
    private fun direction(input: Float, hour: Float, degrees: Float) = runTest(dispatcher) {
        advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateWindDirection(input))
        assertEquals(hour, vm.uiState.value.windBracket.directionClockHour, 0f)
        assertEquals(degrees, vm.uiState.value.windBracket.directionDegrees, 0f)
        assertEquals(DataProvenance.MANUAL_INPUT, vm.uiState.value.windProvenance)
        advanceUntilIdle()
    }
    @Test fun zeroMapsToTwelve() = direction(0f, 12f, 0f)
    @Test fun negativeWholeTurnMapsToTwelve() = direction(-12f, 12f, 0f)
    @Test fun wrappedPositiveHourMapsToThree() = direction(15f, 3f, 90f)
    @Test fun negativeHourMapsToNine() = direction(-3f, 9f, 270f)
    @Test fun hugeClockDoesNotOverflow() = direction(Math.nextDown(Float.MAX_VALUE), 8f, 240f)
    @Test fun ordinaryRightCrosswindRetainsPositiveAj() = runTest(dispatcher) {
        val primary: SniperFiringSolution = mockk(relaxed = true) {
            every { aerodynamicJumpMil } returns .1f
        }
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) } returns primary
        advanceUntilIdle(); vm.onAction(SniperUiAction.UpdateWindSpeed(10f, 15f))
        vm.onAction(SniperUiAction.UpdateWindDirection(3f))
        advanceUntilIdle()
        assertEquals(.1f, vm.uiState.value.aerodynamicJumpMil, 2e-8f)
        assertEquals(10f, vm.uiState.value.windBracket.speedAverageMps, 0f)
        assertEquals(15f, vm.uiState.value.windBracket.speedGustMps, 0f)
        advanceUntilIdle()
    }
    private fun rejects(input: Float) = runTest(dispatcher) {
        advanceUntilIdle()
        val before = vm.uiState.value
        coVerify(atLeast = 1) { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
        clearMocks(calculate, answers = false)
        vm.onAction(SniperUiAction.UpdateWindDirection(input))
        assertSame("full state and provenance preserved", before, vm.uiState.value)
        advanceUntilIdle()
        coVerify(exactly = 0) { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
    }
    @Test fun nanActionIsIgnored() = rejects(Float.NaN)
    @Test fun positiveInfinityActionIsIgnored() = rejects(Float.POSITIVE_INFINITY)
    @Test fun negativeInfinityActionIsIgnored() = rejects(Float.NEGATIVE_INFINITY)
    @Test fun compassWestAgainstNorthAndWestRetainsGeographicRelation() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateGeographicWindDirection(270f))
        vm.onAction(SniperUiAction.SetWindReferenceMode(WindReferenceMode.COMPASS_NORTH))
        vm.onAction(SniperUiAction.UpdateAzimuthHeading(0f))
        assertEquals(9f, vm.uiState.value.windBracket.directionClockHour, 0f)
        vm.onAction(SniperUiAction.UpdateAzimuthHeading(270f))
        assertEquals(12f, vm.uiState.value.windBracket.directionClockHour, 0f)
        advanceUntilIdle()
    }
}
