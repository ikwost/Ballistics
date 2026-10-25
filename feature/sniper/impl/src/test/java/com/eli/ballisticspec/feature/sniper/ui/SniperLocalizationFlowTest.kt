package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.domain.match.MatchExchangeManager
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementUiAction
import com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SniperLocalizationFlowTest {

    private val testDispatcher = StandardTestDispatcher()

    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase = mockk()
    private val calculateSniperSolutionUseCase = CalculateSniperSolutionUseCase(testDispatcher)
    private val getReticleDefinitionsUseCase = GetReticleDefinitionsUseCase()
    private val deviceSensorRepository: DeviceSensorRepository = mockk()
    private val weatherRepository: WeatherRepository = mockk()
    private val fetchOnlineAtmosphericDataUseCase = FetchOnlineAtmosphericDataUseCase(weatherRepository, testDispatcher)
    private val sectorRepository: SectorRepository = mockk(relaxed = true)

    private val testProfile = ShootingProfile(
        id = "prof-test",
        title = "308 Precision",
        distanceYards = 100f,
        caliberName = "308_WIN",
        unitSymbol = "INCHES",
        turretIncrementName = "MIL_TENTH",
        rifleName = "Remington 700",
        bulletGrain = "175",
        velocityFps = "2600",
        dragModelName = "G7",
        ballisticCoefficient = 0.243f,
        zeroDistanceYards = 100f,
        defaultReticleId = "mil_dot"
    )

    private lateinit var sniperViewModel: SniperViewModel
    private lateinit var matchViewModel: MatchManagementViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { observeActiveProfileUseCase() } returns flowOf(testProfile)
        every { deviceSensorRepository.observeSensors() } returns flowOf(
            DeviceSensorSnapshot(
                stationPressureHpa = 1013.25f,
                pitchInclineDegrees = 0.0f,
                rollCantDegrees = 0.0f,
                isBarometerAvailable = true
            )
        )

        val sampleSector = Sector(id = "sec-1", name = "PRS Regional", sortOrder = 0)
        val sampleStage = Stage(id = "st-1", sectorId = "sec-1", name = "Stage 1", timeLimitSeconds = 90, description = "Props", sortOrder = 0)
        val sampleCard = TargetCard(id = "c-1", stageId = "st-1", cardName = "DOPE Card")
        val sampleEntry = TargetEntry(id = "e-1", cardId = "c-1", label = "Target A", distanceMeters = 500f, sortOrder = 0)

        val fullSector = SectorWithStages(
            sector = sampleSector,
            stages = listOf(
                StageWithCards(
                    stage = sampleStage,
                    cards = listOf(TargetCardWithEntries(card = sampleCard, entries = listOf(sampleEntry)))
                )
            )
        )
        every { sectorRepository.getSectorsWithStages() } returns flowOf(listOf(fullSector))

        sniperViewModel = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher
        )

        matchViewModel = MatchManagementViewModel(
            sectorRepository = sectorRepository,
            ioDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testWeatherErrorStatesAndDismissal() = runTest(testDispatcher) {
        advanceUntilIdle()

        // 1. Initial State: No error, not fetching
        val initialState = sniperViewModel.uiState.value
        assertFalse(initialState.isFetchingOnlineWeather)
        assertNull(initialState.weatherErrorMessage)

        // 2. Failure: No Internet
        coEvery { weatherRepository.fetchCurrentAtmosphericData(any(), any()) } returns Result.Error(DataError.Network.NO_INTERNET)
        sniperViewModel.onAction(SniperUiAction.FetchOnlineWeather)
        advanceUntilIdle()

        val noInternetState = sniperViewModel.uiState.value
        assertFalse(noInternetState.isFetchingOnlineWeather)
        assertNotNull(noInternetState.weatherErrorMessage)
        assertTrue(noInternetState.weatherErrorMessage is UiText.StringResource)
        assertEquals(
            R.string.sniper_weather_error_no_connection,
            (noInternetState.weatherErrorMessage as UiText.StringResource).resId
        )

        // 3. Dismissal
        sniperViewModel.onAction(SniperUiAction.DismissWeatherError)
        advanceUntilIdle()
        assertNull(sniperViewModel.uiState.value.weatherErrorMessage)

        // 4. Failure: Timeout
        coEvery { weatherRepository.fetchCurrentAtmosphericData(any(), any()) } returns Result.Error(DataError.Network.TIMEOUT)
        sniperViewModel.onAction(SniperUiAction.FetchOnlineWeather)
        advanceUntilIdle()

        val timeoutState = sniperViewModel.uiState.value
        assertNotNull(timeoutState.weatherErrorMessage)
        assertEquals(
            R.string.sniper_weather_error_timeout,
            (timeoutState.weatherErrorMessage as UiText.StringResource).resId
        )

        // 5. Failure: Generic Error
        coEvery { weatherRepository.fetchCurrentAtmosphericData(any(), any()) } returns Result.Error(DataError.Network.SERVER_ERROR)
        sniperViewModel.onAction(SniperUiAction.FetchOnlineWeather)
        advanceUntilIdle()

        val genericState = sniperViewModel.uiState.value
        assertNotNull(genericState.weatherErrorMessage)
        assertEquals(
            R.string.sniper_weather_error_generic,
            (genericState.weatherErrorMessage as UiText.StringResource).resId
        )

        // 6. Success path: Weather received
        val onlineAtmo = AtmosphericConditions(
            stationPressureHpa = 1013.25f,
            temperatureCelsius = 15.0f,
            relativeHumidityPercent = 50.0f
        )
        coEvery { weatherRepository.fetchCurrentAtmosphericData(any(), any()) } returns Result.Success(onlineAtmo)
        sniperViewModel.onAction(SniperUiAction.FetchOnlineWeather)
        advanceUntilIdle()

        val successState = sniperViewModel.uiState.value
        assertFalse(successState.isFetchingOnlineWeather)
        assertNull(successState.weatherErrorMessage)
        assertEquals(DataProvenance.INTERNET_WEATHER, successState.pressureProvenance)
        assertEquals(DataProvenance.INTERNET_WEATHER, successState.temperatureProvenance)
        assertEquals(1013.25f, successState.atmosphere.stationPressureHpa, 0.01f)
    }

    @Test
    fun testReticleControlsAndIlluminationCycle() = runTest(testDispatcher) {
        advanceUntilIdle()

        val s0 = sniperViewModel.uiState.value
        assertTrue(s0.showImpactMarker)
        assertTrue(s0.showTargetSilhouette)
        assertEquals(ReticleIlluminationMode.OFF, s0.reticleIlluminationMode)

        // Toggle impact marker
        sniperViewModel.onAction(SniperUiAction.ToggleImpactMarker)
        assertFalse(sniperViewModel.uiState.value.showImpactMarker)
        sniperViewModel.onAction(SniperUiAction.ToggleImpactMarker)
        assertTrue(sniperViewModel.uiState.value.showImpactMarker)

        // Toggle silhouette
        sniperViewModel.onAction(SniperUiAction.ToggleTargetSilhouette)
        assertFalse(sniperViewModel.uiState.value.showTargetSilhouette)
        sniperViewModel.onAction(SniperUiAction.ToggleTargetSilhouette)
        assertTrue(sniperViewModel.uiState.value.showTargetSilhouette)

        // Illumination cycle: OFF -> RED -> GREEN -> OFF
        sniperViewModel.onAction(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.RED))
        assertEquals(ReticleIlluminationMode.RED, sniperViewModel.uiState.value.reticleIlluminationMode)

        sniperViewModel.onAction(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.GREEN))
        assertEquals(ReticleIlluminationMode.GREEN, sniperViewModel.uiState.value.reticleIlluminationMode)

        sniperViewModel.onAction(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.OFF))
        assertEquals(ReticleIlluminationMode.OFF, sniperViewModel.uiState.value.reticleIlluminationMode)
    }

    @Test
    fun testMatchManagementLocalizedStageCreationAndClipboard() = runTest(testDispatcher) {
        advanceUntilIdle()

        val cardSlot = slot<TargetCard>()
        coEvery { sectorRepository.saveTargetCard(capture(cardSlot)) } returns Unit

        // Create stage with localized default card name
        val localizedCardName = "Karte DOPE"
        matchViewModel.onAction(
            MatchManagementUiAction.CreateStage(
                sectorId = "sec-1",
                name = "Stage 2",
                timeLimitSeconds = 120,
                description = "Obstacle",
                defaultCardName = localizedCardName
            )
        )
        advanceUntilIdle()

        assertTrue(cardSlot.isCaptured)
        assertEquals(localizedCardName, cardSlot.captured.cardName)

        // Export stage payload preserves machine BSPEC1: prefix
        val sectorWithStages = SectorWithStages(
            sector = Sector(id = "sec-exp", name = "Export Match", sortOrder = 0),
            stages = listOf(
                StageWithCards(
                    stage = Stage(id = "st-exp", sectorId = "sec-exp", name = "Export Stage", timeLimitSeconds = 60, description = "Test", sortOrder = 0),
                    cards = listOf(
                        TargetCardWithEntries(
                            card = TargetCard(id = "c-exp", stageId = "st-exp", cardName = localizedCardName),
                            entries = listOf(TargetEntry(id = "e-exp", cardId = "c-exp", label = "Target 1", distanceMeters = 300f, sortOrder = 0))
                        )
                    )
                )
            )
        )
        val serialized = MatchExchangeManager.exportToCompressedBase64(sectorWithStages)
        assertTrue(serialized.startsWith("BSPEC1:"))
        val imported = MatchExchangeManager.importFromCompressedBase64(serialized)
        assertNotNull(imported)
        assertEquals("sec-exp", imported?.sector?.id)
        assertEquals("Export Match", imported?.sector?.name)
        assertEquals(localizedCardName, imported?.stages?.first()?.cards?.first()?.card?.cardName)
        assertEquals("Target 1", imported?.stages?.first()?.cards?.first()?.entries?.first()?.label)
    }

    @Test
    fun testCanonicalResourceIdsExistAndAreDistinct() {
        val resourceIds = listOf(
            R.string.sniper_reticle_impact,
            R.string.sniper_reticle_silhouette,
            R.string.sniper_reticle_illumination_format,
            R.string.sniper_wind_speed_label,
            R.string.sniper_wind_speed_gust_format,
            R.string.sniper_source_da_tool,
            R.string.wez_pass_count,
            R.string.wez_silhouette_ipsc_full,
            R.string.wez_silhouette_nato_e,
            R.string.wez_silhouette_ipsc_a
        )
        assertEquals(10, resourceIds.distinct().size)
    }
}
