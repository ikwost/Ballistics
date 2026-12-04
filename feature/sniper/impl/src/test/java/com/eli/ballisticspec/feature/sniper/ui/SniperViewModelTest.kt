package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.VerticalDirection
import com.eli.ballisticspec.core.model.velocityUnit
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import io.mockk.every
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.Assert.assertTrue
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SniperViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val observeActiveProfileUseCase: ObserveActiveProfileUseCase = mockk()
    private val calculateSniperSolutionUseCase = CalculateSniperSolutionUseCase(testDispatcher)
    private val getReticleDefinitionsUseCase = GetReticleDefinitionsUseCase()
    private val deviceSensorRepository: DeviceSensorRepository = mockk()
    private val weatherRepository: WeatherRepository = mockk()
    private val fetchOnlineAtmosphericDataUseCase = FetchOnlineAtmosphericDataUseCase(weatherRepository)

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

    private lateinit var viewModel: SniperViewModel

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

        viewModel = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher,
            stageCountdownClock = object : StageCountdownClock {
                override fun elapsedRealtimeMillis() = testDispatcher.scheduler.currentTime
            }
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init loads reticles, observes profile, and calculates initial solution`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val initialState = viewModel.uiState.value
        assertEquals(4, initialState.reticleDefinitions.size)
        assertEquals("mil_dot", initialState.selectedReticle?.id)
        assertEquals("308 Precision", initialState.activeProfile?.title)
        assertNotNull(initialState.solution)
        assertFalse(initialState.isBarometerAvailable)

        viewModel.onAction(SniperUiAction.StartSensorStreaming)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isBarometerAvailable)
    }

    @Test
    fun `sensor streaming starts on StartSensorStreaming and stops on StopSensorStreaming`() = runTest(testDispatcher) {
        val sensorFlow = MutableStateFlow(
            DeviceSensorSnapshot(
                stationPressureHpa = 1013.25f,
                pitchInclineDegrees = 0.0f,
                rollCantDegrees = 0.0f,
                isBarometerAvailable = true,
                isOrientationAvailable = true
            )
        )
        every { deviceSensorRepository.observeSensors() } returns sensorFlow

        val localVm = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher
        )
        advanceUntilIdle()

        // Must remain idle until HUD lifecycle dispatches StartSensorStreaming
        sensorFlow.value = DeviceSensorSnapshot(
            stationPressureHpa = 980.0f,
            pitchInclineDegrees = 5.0f,
            rollCantDegrees = 2.0f,
            isBarometerAvailable = true,
            isOrientationAvailable = true
        )
        advanceUntilIdle()
        assertEquals(0.0f, localVm.uiState.value.targetInput.lookAngleDegrees, 0.01f)
        assertFalse(localVm.uiState.value.isBarometerAvailable)

        // StartSensorStreaming activates collection
        localVm.onAction(SniperUiAction.StartSensorStreaming)
        advanceUntilIdle()
        assertEquals(5.0f, localVm.uiState.value.targetInput.lookAngleDegrees, 0.01f)
        assertEquals(980.0f, localVm.uiState.value.atmosphere.stationPressureHpa, 0.01f)
        assertTrue(localVm.uiState.value.isBarometerAvailable)

        // StopSensorStreaming cancels collection and ignores subsequent sensor updates
        localVm.onAction(SniperUiAction.StopSensorStreaming)
        advanceUntilIdle()
        sensorFlow.value = DeviceSensorSnapshot(
            stationPressureHpa = 950.0f,
            pitchInclineDegrees = 12.0f,
            rollCantDegrees = 4.0f,
            isBarometerAvailable = true,
            isOrientationAvailable = true
        )
        advanceUntilIdle()
        assertEquals(5.0f, localVm.uiState.value.targetInput.lookAngleDegrees, 0.01f)
        assertEquals(980.0f, localVm.uiState.value.atmosphere.stationPressureHpa, 0.01f)

        // Re-starting resumes collection
        localVm.onAction(SniperUiAction.StartSensorStreaming)
        advanceUntilIdle()
        assertEquals(12.0f, localVm.uiState.value.targetInput.lookAngleDegrees, 0.01f)
        assertEquals(950.0f, localVm.uiState.value.atmosphere.stationPressureHpa, 0.01f)
    }

    @Test
    fun `metric profile zero distance remains metres in sniper conditions`() = runTest(testDispatcher) {
        every { observeActiveProfileUseCase() } returns flowOf(
            testProfile.copy(distanceUnitName = DistanceUnit.METERS.name, zeroDistanceYards = 100f)
        )
        val metricViewModel = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher
        )
        advanceUntilIdle()

        assertEquals(100f, metricViewModel.uiState.value.zeroConditions.zeroDistanceMeters, 0.0001f)
    }

    @Test
    fun `trued fps applied to metric session remains tagged meters per second`() = runTest(testDispatcher) {
        val metricProfile = testProfile.copy(velocityFps = "800", velocityUnitName = VelocityUnit.METERS_PER_SECOND.name)
        every { observeActiveProfileUseCase() } returns flowOf(metricProfile)
        val metricViewModel = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher
        )
        advanceUntilIdle()

        metricViewModel.onAction(SniperUiAction.ApplyTruedVelocity(2600f, saveToProfile = false))
        advanceUntilIdle()

        val active = metricViewModel.uiState.value.activeProfile!!
        assertEquals(VelocityUnit.METERS_PER_SECOND, active.velocityUnit)
        assertEquals(792.48f, active.velocityFps.toFloat(), 0.0001f)
    }

    @Test
    fun `trued fps saved to metric profile keeps raw unit and fps profile keeps fps`() = runTest(testDispatcher) {
        val metricProfile = testProfile.copy(velocityFps = "800", velocityUnitName = VelocityUnit.METERS_PER_SECOND.name)
        every { observeActiveProfileUseCase() } returns flowOf(metricProfile)
        val repository: TargetRepository = mockk()
        val saved = slot<ShootingProfile>()
        coEvery { repository.saveShootingProfile(capture(saved)) } returns Result.Success(Unit)
        coEvery { repository.setActiveShootingProfile(any()) } returns Unit
        val metricViewModel = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher,
            targetRepository = repository
        )
        advanceUntilIdle()

        metricViewModel.onAction(SniperUiAction.ApplyTruedVelocity(2600f, saveToProfile = true))
        advanceUntilIdle()
        coVerify(exactly = 1) { repository.saveShootingProfile(any()) }
        assertEquals(792.48f, saved.captured.velocityFps.toFloat(), 0.0001f)

        viewModel.onAction(SniperUiAction.ApplyTruedVelocity(2600f, saveToProfile = false))
        advanceUntilIdle()
        assertEquals("2600", viewModel.uiState.value.activeProfile?.velocityFps)
    }

    @Test
    fun `returned save error never activates trued velocity or BC`() = runTest(testDispatcher) {
        val messages = com.eli.ballisticspec.core.ui.AppSnackbarManager()
        val repository: TargetRepository = mockk()
        coEvery { repository.saveShootingProfile(any()) } returns Result.Error(com.eli.ballisticspec.core.model.DataError.LocalDatabase.WRITE_FAILED)
        coEvery { repository.setActiveShootingProfile(any()) } returns Unit
        val model = SniperViewModel(
            observeActiveProfileUseCase, calculateSniperSolutionUseCase, getReticleDefinitionsUseCase,
            deviceSensorRepository, fetchOnlineAtmosphericDataUseCase, testDispatcher,
            targetRepository = repository, appSnackbarManager = messages
        )
        advanceUntilIdle()
        model.onAction(SniperUiAction.ApplyTruedVelocity(2700f, true))
        advanceUntilIdle()
        assertEquals("2700", model.uiState.value.activeProfile?.velocityFps)
        assertEquals(com.eli.ballisticspec.core.ui.AppSnackbar.Sniper.ProfileSaveFailed, messages.messages.value.single().snackbar)
        messages.onMessageConsumed(messages.messages.value.single().id)
        model.onAction(SniperUiAction.ApplyTruedBc(0.3f, true))
        advanceUntilIdle()
        assertEquals(0.3f, model.uiState.value.activeProfile!!.ballisticCoefficient)
        assertEquals(com.eli.ballisticspec.core.ui.AppSnackbar.Sniper.ProfileSaveFailed, messages.messages.value.single().snackbar)
        coVerify(exactly = 2) { repository.saveShootingProfile(any()) }
        coVerify(exactly = 0) { repository.setActiveShootingProfile(any()) }
    }

    @Test
    fun `nonfinite truing actions do not change active profile`() = runTest(testDispatcher) {
        advanceUntilIdle()
        val before = viewModel.uiState.value.activeProfile
        viewModel.onAction(SniperUiAction.ApplyTruedVelocity(Float.NaN, saveToProfile = false))
        viewModel.onAction(SniperUiAction.ApplyTruedBc(Float.POSITIVE_INFINITY, saveToProfile = false))
        advanceUntilIdle()
        assertEquals(before, viewModel.uiState.value.activeProfile)
    }

    @Test
    fun `UpdateDistance recalculates firing solution with increased elevation drop`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val initialDrop = viewModel.uiState.value.solution?.elevationMil ?: 0f

        viewModel.onAction(SniperUiAction.UpdateDistance(distanceMeters = 800f))
        advanceUntilIdle()

        val updatedDrop = viewModel.uiState.value.solution?.elevationMil ?: 0f
        assertEquals(800f, viewModel.uiState.value.targetInput.distanceMeters, 0.01f)
        assertTrue("Elevation drop at 800m must be greater than initial drop", updatedDrop > initialDrop)
    }

    @Test
    fun `unreached range clears old solution and valid edit recovers`() = runTest(testDispatcher) {
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.solution)

        viewModel.onAction(SniperUiAction.UpdateDistance(distanceMeters = 100_000f))
        advanceUntilIdle()
        assertEquals(100_000f, viewModel.uiState.value.targetInput.distanceMeters, 0.01f)
        assertEquals(null, viewModel.uiState.value.solution)

        viewModel.onAction(SniperUiAction.UpdateDistance(distanceMeters = 800f))
        advanceUntilIdle()
        assertEquals(800f, viewModel.uiState.value.targetInput.distanceMeters, 0.01f)
        assertNotNull(viewModel.uiState.value.solution)
    }

    @Test
    fun `UpdateWindDirection adjusts windage bracket calculation`() = runTest(testDispatcher) {
        advanceUntilIdle()

        // 3 o'clock 90 deg crosswind
        viewModel.onAction(SniperUiAction.UpdateWindDirection(clockHour = 3.0f))
        advanceUntilIdle()

        val crosswindDeflection = viewModel.uiState.value.solution?.windageMilAvg ?: 0f

        // 12 o'clock headwind (no lateral crosswind)
        viewModel.onAction(SniperUiAction.UpdateWindDirection(clockHour = 12.0f))
        advanceUntilIdle()

        val headwindDeflection = viewModel.uiState.value.solution?.windageMilAvg ?: 0f
        assertTrue("Crosswind should produce significantly more deflection than headwind", crosswindDeflection > headwindDeflection)
    }

    @Test
    fun `ToggleSensorLock freezes sensor updates`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.ToggleSensorLock(locked = true))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isSensorLocked)
    }

    @Test
    fun `SelectReticle and ToggleDisplayMode switch UI modes successfully`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.SelectReticle("christmas_tree_mil"))
        advanceUntilIdle()
        assertEquals("christmas_tree_mil", viewModel.uiState.value.selectedReticle?.id)

        viewModel.onAction(SniperUiAction.ToggleDisplayMode)
        advanceUntilIdle()
        assertEquals(ReticleDisplayMode.LARGE_DIAL_VIEW, viewModel.uiState.value.displayMode)
    }

    @Test
    fun `AddRangeCardTarget adds stage target and computes individual DOPE solution`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.AddRangeCardTarget(name = "T1", distanceMeters = 600f, lookAngleDegrees = 5f))
        advanceUntilIdle()

        val cards = viewModel.uiState.value.rangeCardTargets
        assertEquals(1, cards.size)
        assertEquals("T1", cards[0].name)
        assertEquals(600f, cards[0].distanceMeters, 0.01f)
        assertNotNull("Target card must have computed firing solution", cards[0].solution)
        assertTrue("Elevation at 600m should be positive", (cards[0].solution?.elevationMil ?: 0f) > 0f)
    }

    @Test
    fun `UpdateMovingTarget computes dynamic lead holdover`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.UpdateMovingTarget(speedMps = 4.0f, headingDegrees = 90.0f))
        advanceUntilIdle()

        val leadMil = viewModel.uiState.value.solution?.movingTargetLeadMil ?: 0f
        assertTrue("Moving target speed of 4 m/s must produce positive lead holdover", leadMil > 1.0f)
    }

    @Test
    fun `UpdateScopeMagnification scales SFP reticle zoom`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.UpdateScopeMagnification(magnification = 20.0f))
        advanceUntilIdle()

        assertEquals(20.0f, viewModel.uiState.value.scopeMagnification, 0.01f)
        assertEquals(20.0f, viewModel.uiState.value.selectedReticle?.currentMagnification ?: 0f, 0.01f)
    }

    @Test
    fun `RunWezSimulation executes Monte Carlo simulation and updates wezSimulationResult`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val target = com.eli.ballisticspec.core.model.TargetDimensions.forType(com.eli.ballisticspec.core.model.TargetGeometryType.CIRCULAR_GONG)
        val uncertainties = com.eli.ballisticspec.core.model.WezUncertainties()

        viewModel.onAction(SniperUiAction.RunWezSimulation(target, uncertainties))
        advanceUntilIdle()

        val result = viewModel.uiState.value.wezSimulationResult
        assertNotNull("WEZ simulation result must not be null after execution", result)
        assertEquals(1000, result?.totalRounds)
        assertTrue("Hit probability should be between 0 and 100", (result?.hitProbabilityPercent ?: -1f) in 0f..100f)
    }

    @Test
    fun `SetDisplayMode to LARGE_DIAL_VIEW updates state and maintains valid dial solutions`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.SetDisplayMode(ReticleDisplayMode.LARGE_DIAL_VIEW))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ReticleDisplayMode.LARGE_DIAL_VIEW, state.displayMode)
        assertNotNull(state.solution)
        assertTrue(state.solution!!.dialClicksElevation >= 0)
        assertEquals(VerticalDirection.UP, state.solution!!.dialDirectionElevation)
    }

    @Test
    fun `ToggleStageTimer starts timer and ResetStageTimer resets countdown`() = runTest(testDispatcher) {
        advanceUntilIdle()

        // Initial state: not running
        assertEquals(false, viewModel.uiState.value.isStageTimerRunning)

        // Start timer
        viewModel.onAction(SniperUiAction.ToggleStageTimer)
        assertEquals(true, viewModel.uiState.value.isStageTimerRunning)
        assertEquals(90, viewModel.uiState.value.stageTimerSecondsRemaining)

        // Pause timer
        viewModel.onAction(SniperUiAction.ToggleStageTimer)
        assertEquals(false, viewModel.uiState.value.isStageTimerRunning)

        // Reset timer
        viewModel.onAction(SniperUiAction.ResetStageTimer)
        assertEquals(false, viewModel.uiState.value.isStageTimerRunning)
        assertEquals(90, viewModel.uiState.value.stageTimerSecondsRemaining)
    }

    @Test
    fun `ToggleViewerExpanded toggles split screen viewer state`() = runTest(testDispatcher) {
        advanceUntilIdle()

        assertEquals(false, viewModel.uiState.value.isViewerExpanded)
        viewModel.onAction(SniperUiAction.ToggleViewerExpanded)
        assertEquals(true, viewModel.uiState.value.isViewerExpanded)
        viewModel.onAction(SniperUiAction.ToggleViewerExpanded)
        assertEquals(false, viewModel.uiState.value.isViewerExpanded)
    }

    @Test
    fun `ApplyDensityAltitude computes station pressure with CALCULATED_TOOL provenance`() = runTest(testDispatcher) {
        advanceUntilIdle()

        // Apply DA of 1000 meters and 20°C
        viewModel.onAction(SniperUiAction.ApplyDensityAltitude(daMeters = 1000f, temperatureCelsius = 20f))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(DataProvenance.CALCULATED_TOOL, state.pressureProvenance)
        assertEquals(DataProvenance.CALCULATED_TOOL, state.temperatureProvenance)
        // The existing moist-density model yields a lower station pressure at 1000 m DA.
        assertTrue("Calculated pressure should be less than sea level pressure", state.atmosphere.stationPressureHpa < 1013.25f)
        assertTrue("Calculated pressure should be realistic", state.atmosphere.stationPressureHpa in 850f..950f)
    }

    @Test fun `density altitude zero at 30 Celsius with dry air requires 1066 point 015 hPa`() = runTest(testDispatcher) {
        assertDensityAltitudePressure(0f, 30f, 0f, 1066.015f)
    }

    @Test fun `density altitude zero at 30 Celsius with 50 percent RH requires 1074 point 033 hPa`() = runTest(testDispatcher) {
        assertDensityAltitudePressure(0f, 30f, 50f, 1074.0332f)
    }

    @Test fun `density altitude zero at 30 Celsius with saturated air requires 1082 point 051 hPa`() = runTest(testDispatcher) {
        assertDensityAltitudePressure(0f, 30f, 100f, 1082.0514f)
    }

    @Test fun `positive and negative density altitude invert the same moist model`() = runTest(testDispatcher) {
        assertDensityAltitudePressure(1000f, 30f, 50f, 975.386f)
        assertDensityAltitudePressure(6096f, 30f, 50f, 575.9962f)
        assertDensityAltitudePressure(-609.6f, -30f, 0f, 906.19916f)
    }

    @Test fun `unsupported high pressure leaves atmosphere provenance dialog and solution intact then recovers`() = runTest(testDispatcher) {
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.UpdateManualHumidity(100f))
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
        val before = viewModel.uiState.value
        viewModel.onAction(SniperUiAction.ApplyDensityAltitude(-609.6f, 50f))
        advanceUntilIdle()
        val rejected = viewModel.uiState.value
        assertEquals(before.atmosphere, rejected.atmosphere)
        assertEquals(before.pressureProvenance, rejected.pressureProvenance)
        assertEquals(before.temperatureProvenance, rejected.temperatureProvenance)
        assertEquals(true, rejected.showDensityAltitudeDialog)
        assertSame(before.solution, rejected.solution)

        viewModel.onAction(SniperUiAction.UpdateManualHumidity(50f))
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.ApplyDensityAltitude(1000f, 30f))
        advanceUntilIdle()
        assertEquals(975.386f, viewModel.uiState.value.atmosphere.stationPressureHpa, 0.002f)
        assertEquals(false, viewModel.uiState.value.showDensityAltitudeDialog)
    }

    @Test fun `unsupported low pressure and nonfinite inputs leave prior environment unchanged`() = runTest(testDispatcher) {
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.UpdateManualHumidity(0f))
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
        for (action in listOf(
            SniperUiAction.ApplyDensityAltitude(10_000f, -50f),
            SniperUiAction.ApplyDensityAltitude(Float.NaN, 20f),
            SniperUiAction.ApplyDensityAltitude(Float.POSITIVE_INFINITY, 20f),
            SniperUiAction.ApplyDensityAltitude(Float.NEGATIVE_INFINITY, 20f),
            SniperUiAction.ApplyDensityAltitude(0f, Float.NaN),
            SniperUiAction.ApplyDensityAltitude(0f, Float.POSITIVE_INFINITY)
        )) {
            val before = viewModel.uiState.value
            viewModel.onAction(action)
            advanceUntilIdle()
            val after = viewModel.uiState.value
            assertEquals(before.atmosphere, after.atmosphere)
            assertEquals(before.pressureProvenance, after.pressureProvenance)
            assertEquals(before.temperatureProvenance, after.temperatureProvenance)
            assertEquals(true, after.showDensityAltitudeDialog)
            assertSame(before.solution, after.solution)
        }
    }

    @Test fun `moist model pressure endpoints round trip through Float density altitude`() = runTest(testDispatcher) {
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.UpdateManualHumidity(50f))
        advanceUntilIdle()
        for (pressure in listOf(300f, 1200f)) {
            val da = SniperBallisticsSolver.computeAtmosphere(pressure, 30f, 50f).densityAltitudeMeters
            viewModel.onAction(SniperUiAction.ApplyDensityAltitude(da, 30f))
            advanceUntilIdle()
            assertEquals(pressure, viewModel.uiState.value.atmosphere.stationPressureHpa, 0.002f)
        }
    }

    @Test fun `Float pressure endpoints hold across supported temperature and humidity corners`() = runTest(testDispatcher) {
        advanceUntilIdle()
        for (temperature in listOf(-50f, 15f, 30f, 60f)) {
            for (humidity in listOf(0f, 50f, 100f)) {
                viewModel.onAction(SniperUiAction.UpdateManualHumidity(humidity))
                for (pressure in listOf(300f, 1200f)) {
                    val targetDa = SniperBallisticsSolver.computeAtmosphere(
                        pressure, temperature, humidity
                    ).densityAltitudeMeters
                    viewModel.onAction(SniperUiAction.ApplyDensityAltitude(targetDa, temperature))
                    val actual = viewModel.uiState.value.atmosphere
                    assertEquals("T=$temperature RH=$humidity endpoint=$pressure", pressure,
                        actual.stationPressureHpa, 0.002f)
                    assertEquals("T=$temperature RH=$humidity endpoint=$pressure", targetDa,
                        actual.densityAltitudeMeters, 0.02f)
                }
            }
        }
        advanceUntilIdle()
    }

    @Test fun `Float density altitudes just outside both pressure endpoints are rejected`() = runTest(testDispatcher) {
        advanceUntilIdle()
        for (temperature in listOf(-50f, 15f, 30f, 60f)) {
            for (humidity in listOf(0f, 50f, 100f)) {
                viewModel.onAction(SniperUiAction.UpdateManualHumidity(humidity))
                val daAt300 = SniperBallisticsSolver.computeAtmosphere(
                    300f, temperature, humidity
                ).densityAltitudeMeters
                val daAt1200 = SniperBallisticsSolver.computeAtmosphere(
                    1200f, temperature, humidity
                ).densityAltitudeMeters
                for (outsideDa in listOf(Math.nextUp(daAt300), Math.nextDown(daAt1200))) {
                    viewModel.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
                    val before = viewModel.uiState.value
                    viewModel.onAction(SniperUiAction.ApplyDensityAltitude(outsideDa, temperature))
                    val after = viewModel.uiState.value
                    assertEquals("T=$temperature RH=$humidity DA=$outsideDa", before.atmosphere, after.atmosphere)
                    assertEquals(before.pressureProvenance, after.pressureProvenance)
                    assertEquals(before.temperatureProvenance, after.temperatureProvenance)
                    assertEquals(true, after.showDensityAltitudeDialog)
                    assertSame(before.solution, after.solution)
                }
            }
        }
        advanceUntilIdle()
    }

    private suspend fun kotlinx.coroutines.test.TestScope.assertDensityAltitudePressure(
        densityAltitudeMeters: Float,
        temperatureCelsius: Float,
        humidityPercent: Float,
        expectedPressureHpa: Float
    ) {
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.UpdateManualHumidity(humidityPercent))
        advanceUntilIdle()
        viewModel.onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
        viewModel.onAction(SniperUiAction.ApplyDensityAltitude(densityAltitudeMeters, temperatureCelsius))
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(expectedPressureHpa, state.atmosphere.stationPressureHpa, 0.002f)
        assertEquals(densityAltitudeMeters, state.atmosphere.densityAltitudeMeters, 0.02f)
        assertEquals(humidityPercent, state.atmosphere.relativeHumidityPercent, 0.001f)
        assertEquals(false, state.showDensityAltitudeDialog)
    }

    @Test
    fun `Wind Direction Lock invariant recalculates clock hour and aerodynamic jump when target azimuth changes`() = runTest(testDispatcher) {
        advanceUntilIdle()

        // Set wind to 270° (West) at 5 m/s
        viewModel.onAction(SniperUiAction.UpdateWindSpeed(averageMps = 5f, gustMps = 6f))
        viewModel.onAction(SniperUiAction.UpdateGeographicWindDirection(degrees = 270f))
        viewModel.onAction(SniperUiAction.SetWindDirectionLocked(locked = true))
        advanceUntilIdle()

        // Target pointing North (360° / 0°) -> Wind from West (270°) is 9 o'clock (crosswind)
        viewModel.onAction(SniperUiAction.UpdateAzimuthHeading(degrees = 0f))
        advanceUntilIdle()

        assertEquals(9.0f, viewModel.uiState.value.windBracket.directionClockHour, 0.1f)
        assertTrue("Aerodynamic jump should be non-zero for crosswind", viewModel.uiState.value.aerodynamicJumpMil != 0.0f)

        // Target pan to West (270°) -> Wind from West is now 12 o'clock (headwind)
        viewModel.onAction(SniperUiAction.UpdateAzimuthHeading(degrees = 270f))
        advanceUntilIdle()

        assertEquals(12.0f, viewModel.uiState.value.windBracket.directionClockHour, 0.1f)
        assertEquals(0.0f, viewModel.uiState.value.aerodynamicJumpMil, 0.01f)
    }

    @Test
    fun `Moving target speed estimator applies correct speed and heading`() = runTest(testDispatcher) {
        advanceUntilIdle()

        // Target at 500m
        viewModel.onAction(SniperUiAction.UpdateDistance(distanceMeters = 500f))
        viewModel.onAction(SniperUiAction.UpdateStopwatchSubtension(value = 2.0f)) // 2 MIL
        advanceUntilIdle()

        // Apply a pre-computed speed
        viewModel.onAction(SniperUiAction.UpdateMovingTarget(speedMps = 3.5f, headingDegrees = 90.0f))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(3.5f, state.targetInput.targetSpeedMps, 0.01f)
        assertEquals(90.0f, state.targetInput.targetHeadingDegrees, 0.01f)
        assertTrue(state.solution != null)
        assertTrue("Lead should be non-zero for moving target", state.solution!!.movingTargetLeadMil > 0.1f)
    }

    @Test
    fun `Subtension mode toggle and dialed turret update state properly`() = runTest(testDispatcher) {
        advanceUntilIdle()

        assertEquals(false, viewModel.uiState.value.isSubtensionRangeMode)
        viewModel.onAction(SniperUiAction.ToggleSubtensionRangeMode)
        assertEquals(true, viewModel.uiState.value.isSubtensionRangeMode)

        viewModel.onAction(SniperUiAction.UpdateDialedTurret(elevationMil = 3.5f, windageMil = 0.8f))
        val state = viewModel.uiState.value
        assertEquals(3.5f, state.dialedElevationMil, 0.01f)
        assertEquals(0.8f, state.dialedWindageMil, 0.01f)
    }

    @Test
    fun `SelectRangeCardTarget toggles active blue selection and restores defaults on re-tap`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.AddRangeCardTarget(name = "Target A", distanceMeters = 400f, lookAngleDegrees = 2f))
        viewModel.onAction(SniperUiAction.AddRangeCardTarget(name = "Target B", distanceMeters = 600f, lookAngleDegrees = 5f))
        advanceUntilIdle()

        val targets = viewModel.uiState.value.rangeCardTargets
        assertEquals(2, targets.size)
        val targetA = targets[0]
        val targetB = targets[1]

        // Tap Target A -> Active Blue selection
        viewModel.onAction(SniperUiAction.SelectRangeCardTarget(targetA.id))
        advanceUntilIdle()
        assertEquals(targetA.id, viewModel.uiState.value.activeTargetId)
        assertEquals(400f, viewModel.uiState.value.targetInput.distanceMeters, 0.01f)
        assertEquals(2f, viewModel.uiState.value.targetInput.lookAngleDegrees, 0.01f)

        // Tap Target A again -> Deselects active selection (restores null)
        viewModel.onAction(SniperUiAction.SelectRangeCardTarget(targetA.id))
        advanceUntilIdle()
        assertEquals(null, viewModel.uiState.value.activeTargetId)

        // Tap Target B -> Selects Target B
        viewModel.onAction(SniperUiAction.SelectRangeCardTarget(targetB.id))
        advanceUntilIdle()
        assertEquals(targetB.id, viewModel.uiState.value.activeTargetId)
        assertEquals(600f, viewModel.uiState.value.targetInput.distanceMeters, 0.01f)
    }

    @Test
    fun `adjustments while target is active blue apply exclusively to that target`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.AddRangeCardTarget(name = "Target A", distanceMeters = 400f, lookAngleDegrees = 0f))
        viewModel.onAction(SniperUiAction.AddRangeCardTarget(name = "Target B", distanceMeters = 600f, lookAngleDegrees = 0f))
        advanceUntilIdle()

        val targetA = viewModel.uiState.value.rangeCardTargets[0]
        val targetB = viewModel.uiState.value.rangeCardTargets[1]

        // Select Target A
        viewModel.onAction(SniperUiAction.SelectRangeCardTarget(targetA.id))
        advanceUntilIdle()

        // Adjust distance and look angle
        viewModel.onAction(SniperUiAction.UpdateDistance(distanceMeters = 450f))
        viewModel.onAction(SniperUiAction.UpdateLookAngle(degrees = 3.5f))
        viewModel.onAction(SniperUiAction.UpdateWindSpeed(averageMps = 6.0f, gustMps = 8.0f))
        advanceUntilIdle()

        val updatedTargets = viewModel.uiState.value.rangeCardTargets
        val updatedA = updatedTargets.find { it.id == targetA.id }!!
        val updatedB = updatedTargets.find { it.id == targetB.id }!!

        // Target A has updated parameters
        assertEquals(450f, updatedA.distanceMeters, 0.01f)
        assertEquals(3.5f, updatedA.lookAngleDegrees, 0.01f)
        assertEquals(6.0f, updatedA.windSpeedMps!!, 0.01f)

        // Target B is completely unchanged
        assertEquals(600f, updatedB.distanceMeters, 0.01f)
        assertEquals(0f, updatedB.lookAngleDegrees, 0.01f)
        assertEquals(null, updatedB.windSpeedMps)
    }

    @Test
    fun `LoadMatchStageTargets populates rangeCardTargets and selects first target`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val entries = listOf(
            com.eli.ballisticspec.core.model.TargetEntry(
                id = "te1", cardId = "c1", label = "Target 1", distanceMeters = 300f,
                inclinationDegrees = 1f, azimuthDegrees = 45f, windSpeedMps = 2f,
                windDirectionClock = 9f, targetWidthCm = 30f, targetHeightCm = 30f,
                targetShape = "CIRCLE", sortOrder = 0
            ),
            com.eli.ballisticspec.core.model.TargetEntry(
                id = "te2", cardId = "c1", label = "Target 2", distanceMeters = 550f,
                inclinationDegrees = 2f, azimuthDegrees = 50f, windSpeedMps = 3f,
                windDirectionClock = 10f, targetWidthCm = 40f, targetHeightCm = 40f,
                targetShape = "CIRCLE", sortOrder = 1
            )
        )

        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(entries))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.rangeCardTargets.size)
        assertEquals("Target 1", state.rangeCardTargets[0].name)
        assertEquals(300f, state.rangeCardTargets[0].distanceMeters, 0.01f)
        assertEquals("te1", state.activeTargetId)
    }

    @Test
    fun `AdjustWindSpeedStep adjusts average wind speed and gust proportionally`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val initialAvg = viewModel.uiState.value.windBracket.speedAverageMps
        viewModel.onAction(SniperUiAction.AdjustWindSpeedStep(2.0f))
        advanceUntilIdle()

        val updatedState = viewModel.uiState.value
        assertEquals(initialAvg + 2.0f, updatedState.windBracket.speedAverageMps, 0.01f)
        assertEquals((initialAvg + 2.0f) * 1.4f, updatedState.windBracket.speedGustMps, 0.01f)
    }

    @Test
    fun `InvertWindDirection flips clock hour by 180 degrees`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.onAction(SniperUiAction.UpdateWindDirection(3.0f))
        advanceUntilIdle()
        assertEquals(3.0f, viewModel.uiState.value.windBracket.directionClockHour)

        viewModel.onAction(SniperUiAction.InvertWindDirection)
        advanceUntilIdle()
        assertEquals(9.0f, viewModel.uiState.value.windBracket.directionClockHour)

        viewModel.onAction(SniperUiAction.InvertWindDirection)
        advanceUntilIdle()
        assertEquals(3.0f, viewModel.uiState.value.windBracket.directionClockHour)
    }

    @Test
    fun `FetchOnlineWeather error populates banner and DismissWeatherError or retry clears it`() = runTest(testDispatcher) {
        val deterministicWeatherUseCase = FetchOnlineAtmosphericDataUseCase(weatherRepository, testDispatcher)
        val localVm = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = deterministicWeatherUseCase,
            defaultDispatcher = testDispatcher,
            stageCountdownClock = object : StageCountdownClock {
                override fun elapsedRealtimeMillis() = testDispatcher.scheduler.currentTime
            }
        )
        advanceUntilIdle()

        coEvery { weatherRepository.fetchCurrentAtmosphericData(any(), any()) } returns Result.Error(DataError.Network.NO_INTERNET)
        localVm.onAction(SniperUiAction.FetchOnlineWeather)
        advanceUntilIdle()
        assertNotNull(localVm.uiState.value.weatherErrorMessage)

        localVm.onAction(SniperUiAction.DismissWeatherError)
        advanceUntilIdle()
        assertEquals(null, localVm.uiState.value.weatherErrorMessage)

        coEvery { weatherRepository.fetchCurrentAtmosphericData(any(), any()) } returns Result.Error(DataError.Network.TIMEOUT)
        localVm.onAction(SniperUiAction.FetchOnlineWeather)
        advanceUntilIdle()
        assertNotNull(localVm.uiState.value.weatherErrorMessage)

        val fetchedAtmo = AtmosphericConditions.standardSeaLevel().copy(temperatureCelsius = 27.5f)
        coEvery { weatherRepository.fetchCurrentAtmosphericData(any(), any()) } returns Result.Success(fetchedAtmo)
        localVm.onAction(SniperUiAction.FetchOnlineWeather)
        advanceUntilIdle()
        assertEquals(null, localVm.uiState.value.weatherErrorMessage)
        assertEquals(27.5f, localVm.uiState.value.atmosphere.temperatureCelsius, 0.01f)
        assertEquals(DataProvenance.INTERNET_WEATHER, localVm.uiState.value.temperatureProvenance)
    }

    @Test
    fun `metric settings without active profile initializes 100m zero and 500m target distance`() = runTest(testDispatcher) {
        every { observeActiveProfileUseCase() } returns flowOf(null)
        val userSettingsRepository = mockk<com.eli.ballisticspec.domain.repository.UserSettingsRepository>()
        every { userSettingsRepository.userSettings } returns flowOf(
            com.eli.ballisticspec.core.model.UserSettings(distanceUnit = DistanceUnit.METERS)
        )
        val metricViewModel = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher,
            userSettingsRepository = userSettingsRepository
        )
        advanceUntilIdle()

        assertTrue(metricViewModel.uiState.value.isMetric)
        assertEquals(100f, metricViewModel.uiState.value.zeroConditions.zeroDistanceMeters, 0.0001f)
        assertEquals(500f, metricViewModel.uiState.value.targetInput.distanceMeters, 0.0001f)
    }

    @Test
    fun `app-wide themeMode and nightVisionColor update SniperUiState reactively`() = runTest(testDispatcher) {
        val settingsFlow = kotlinx.coroutines.flow.MutableStateFlow(
            com.eli.ballisticspec.core.model.UserSettings(
                themeMode = com.eli.ballisticspec.core.model.ThemeMode.LIGHT,
                nightVisionColor = com.eli.ballisticspec.core.model.NightVisionColor.RED
            )
        )
        val userSettingsRepository = object : com.eli.ballisticspec.domain.repository.UserSettingsRepository {
            override val userSettings = settingsFlow
            override suspend fun updateSettings(
                transform: (com.eli.ballisticspec.core.model.UserSettings) -> com.eli.ballisticspec.core.model.UserSettings
            ) {
                settingsFlow.value = transform(settingsFlow.value)
            }
            override suspend fun resetToDefaults() {
                settingsFlow.value = com.eli.ballisticspec.core.model.UserSettings()
            }
        }

        val reactiveViewModel = SniperViewModel(
            observeActiveProfileUseCase = observeActiveProfileUseCase,
            calculateSniperSolutionUseCase = calculateSniperSolutionUseCase,
            getReticleDefinitionsUseCase = getReticleDefinitionsUseCase,
            deviceSensorRepository = deviceSensorRepository,
            fetchOnlineAtmosphericDataUseCase = fetchOnlineAtmosphericDataUseCase,
            defaultDispatcher = testDispatcher,
            userSettingsRepository = userSettingsRepository
        )
        advanceUntilIdle()

        assertEquals(com.eli.ballisticspec.core.model.ThemeMode.LIGHT, reactiveViewModel.uiState.value.themeMode)
        assertEquals(com.eli.ballisticspec.core.model.NightVisionColor.RED, reactiveViewModel.uiState.value.nightVisionColor)

        for (color in com.eli.ballisticspec.core.model.NightVisionColor.entries) {
            settingsFlow.value = settingsFlow.value.copy(
                themeMode = com.eli.ballisticspec.core.model.ThemeMode.NIGHT_VISION,
                nightVisionColor = color
            )
            advanceUntilIdle()
            assertEquals(com.eli.ballisticspec.core.model.ThemeMode.NIGHT_VISION, reactiveViewModel.uiState.value.themeMode)
            assertEquals(color, reactiveViewModel.uiState.value.nightVisionColor)
        }

        settingsFlow.value = settingsFlow.value.copy(themeMode = com.eli.ballisticspec.core.model.ThemeMode.DARK)
        advanceUntilIdle()
        assertEquals(com.eli.ballisticspec.core.model.ThemeMode.DARK, reactiveViewModel.uiState.value.themeMode)
    }
}
