package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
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
class SniperWindSpeedPreferenceTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MutableStateFlow(UserSettings())
    private val repository: UserSettingsRepository = mockk()
    private val observeProfile: ObserveActiveProfileUseCase = mockk()
    private val sensors: DeviceSensorRepository = mockk()
    private val calculate: CalculateSniperSolutionUseCase = mockk()
    private val solution: SniperFiringSolution = mockk(relaxed = true)
    private lateinit var viewModel: SniperViewModel

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        every { repository.userSettings } returns settings
        every { observeProfile() } returns flowOf(null)
        every { sensors.observeSensors() } returns emptyFlow()
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
            targetInput = any(), windBracket = any()) } returns solution
        viewModel = SniperViewModel(observeProfile, calculate, GetReticleDefinitionsUseCase(), sensors,
            mockk<FetchOnlineAtmosphericDataUseCase>(), defaultDispatcher = dispatcher,
            userSettingsRepository = repository)
    }

    @After fun teardown() { Dispatchers.resetMain() }

    @Test fun `all wind preferences publish live independently of both distance preferences`() = runTest(dispatcher) {
        advanceUntilIdle()
        for (distance in DistanceUnit.entries) for (wind in WindSpeedUnit.entries) {
            settings.value = settings.value.copy(distanceUnit = distance, windSpeedUnit = wind)
            advanceUntilIdle()
            assertEquals(wind, viewModel.uiState.value.windSpeedUnit)
            assertEquals(distance == DistanceUnit.METERS, viewModel.uiState.value.isMetric)
        }
    }

    @Test fun `preference changes preserve canonical wind provenance direction and solve count`() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.UpdateWindSpeed(4.5f, .7f))
        viewModel.onAction(SniperUiAction.UpdateWindDirection(9f))
        advanceUntilIdle()
        val before = viewModel.uiState.value
        coVerify(atLeast = 1) { calculate.invoke(profile = any(), zeroConditions = any(),
            currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
        clearMocks(calculate, answers = false)
        for (distance in DistanceUnit.entries) for (wind in WindSpeedUnit.entries) {
            settings.value = settings.value.copy(distanceUnit = distance, windSpeedUnit = wind)
            advanceUntilIdle()
            val after = viewModel.uiState.value
            assertEquals(before.windBracket, after.windBracket)
            assertEquals(before.windProvenance, after.windProvenance)
            assertEquals(before.windReferenceMode, after.windReferenceMode)
            assertEquals(before.isWindDirectionLocked, after.isWindDirectionLocked)
            assertEquals(before.aerodynamicJumpMil, after.aerodynamicJumpMil, 0f)
            assertSame(before.solution, after.solution)
        }
        coVerify(exactly = 0) { calculate.invoke(profile = any(), zeroConditions = any(),
            currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
    }
}
