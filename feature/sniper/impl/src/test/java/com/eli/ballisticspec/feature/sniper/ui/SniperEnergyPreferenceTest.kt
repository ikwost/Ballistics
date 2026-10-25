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
class SniperEnergyPreferenceTest {
    private val dispatcher = StandardTestDispatcher()
    private val settings = MutableStateFlow(UserSettings())
    private val repository: UserSettingsRepository = mockk()
    private val observeProfile: ObserveActiveProfileUseCase = mockk()
    private val sensors: DeviceSensorRepository = mockk()
    private val calculate: CalculateSniperSolutionUseCase = mockk()
    private val solution: SniperFiringSolution = mockk(relaxed = true)
    private lateinit var vm: SniperViewModel
    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        every { repository.userSettings } returns settings
        every { observeProfile() } returns flowOf(null)
        every { sensors.observeSensors() } returns emptyFlow()
        coEvery { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) } returns solution
        vm = SniperViewModel(observeProfile, calculate, GetReticleDefinitionsUseCase(), sensors,
            mockk<FetchOnlineAtmosphericDataUseCase>(), defaultDispatcher = dispatcher, userSettingsRepository = repository)
    }
    @After fun teardown() { Dispatchers.resetMain() }
    @Test fun energyOnlyPublishesWithoutChangingCanonicalStateOrSchedulingSolves() = runTest(dispatcher) {
        advanceUntilIdle()
        vm.onAction(SniperUiAction.UpdateManualTemperature(20f))
        advanceUntilIdle()
        coVerify(atLeast = 1) { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
        for (distance in DistanceUnit.entries) {
            settings.value = settings.value.copy(distanceUnit = distance)
            advanceUntilIdle()
            val before = vm.uiState.value
            clearMocks(calculate, answers = false)
            for (energy in listOf(EnergyUnit.JOULES, EnergyUnit.FOOT_POUNDS, EnergyUnit.JOULES)) {
                settings.value = settings.value.copy(energyUnit = energy)
                advanceUntilIdle()
                val after = vm.uiState.value
                assertEquals(energy, after.energyUnit)
                assertEquals(before.copy(energyUnit = energy), after)
                assertSame(before.solution, after.solution)
            }
            coVerify(exactly = 0) { calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(), targetInput = any(), windBracket = any()) }
        }
    }
}
