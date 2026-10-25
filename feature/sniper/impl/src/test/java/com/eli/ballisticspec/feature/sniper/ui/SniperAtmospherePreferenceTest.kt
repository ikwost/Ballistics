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
class SniperAtmospherePreferenceTest {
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

    @Test fun `all independent atmosphere settings publish without changing physical state or recalculation`() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.UpdateManualTemperature(20f))
        viewModel.onAction(SniperUiAction.UpdateManualPressure(1013.25f))
        advanceUntilIdle()
        val before = viewModel.uiState.value
        coVerify(atLeast = 1) { calculate.invoke(profile = any(), zeroConditions = any(),
            currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
        clearMocks(calculate, answers = false)
        for (distance in DistanceUnit.entries) for (wind in WindSpeedUnit.entries)
            for (temperature in TemperatureUnit.entries) for (pressure in PressureUnit.entries)
                for (altitude in AltitudeUnit.entries) {
                    settings.value = settings.value.copy(distanceUnit = distance, windSpeedUnit = wind,
                        temperatureUnit = temperature, pressureUnit = pressure, altitudeUnit = altitude)
                    advanceUntilIdle()
                    val after = viewModel.uiState.value
                    assertEquals(temperature, after.temperatureUnit)
                    assertEquals(pressure, after.pressureUnit)
                    assertEquals(altitude, after.altitudeUnit)
                    assertEquals(wind, after.windSpeedUnit)
                    assertEquals(distance == DistanceUnit.METERS, after.isMetric)
                    assertEquals(before.atmosphere, after.atmosphere)
                    assertEquals(before.pressureProvenance, after.pressureProvenance)
                    assertEquals(before.temperatureProvenance, after.temperatureProvenance)
                    assertEquals(before.humidityProvenance, after.humidityProvenance)
                    assertEquals(before.windBracket, after.windBracket)
                    assertEquals(before.zeroConditions, after.zeroConditions)
                    assertSame(before.solution, after.solution)
                }
        coVerify(exactly = 0) { calculate.invoke(profile = any(), zeroConditions = any(),
            currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
    }
}