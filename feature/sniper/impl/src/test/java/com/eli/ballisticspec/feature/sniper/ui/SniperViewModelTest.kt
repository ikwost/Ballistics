package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.domain.repository.WeatherRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import io.mockk.every
import io.mockk.mockk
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
            defaultDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `init loads reticles, observes profile, and calculates initial solution`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(4, state.reticleDefinitions.size)
        assertEquals("mil_dot", state.selectedReticle?.id)
        assertEquals("308 Precision", state.activeProfile?.title)
        assertNotNull(state.solution)
        assertTrue(state.isBarometerAvailable)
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
        assertEquals("UP", state.solution!!.dialDirectionElevation)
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
        // 1000m DA at standard lapse rate should yield ~898 hPa
        assertTrue("Calculated pressure should be less than sea level pressure", state.atmosphere.stationPressureHpa < 1013.25f)
        assertTrue("Calculated pressure should be realistic", state.atmosphere.stationPressureHpa in 850f..950f)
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
}
