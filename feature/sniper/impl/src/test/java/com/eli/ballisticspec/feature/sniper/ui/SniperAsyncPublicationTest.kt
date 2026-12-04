package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.TargetGeometryType
import com.eli.ballisticspec.core.model.WezSimulationResult
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.domain.ble.BlePeripheralData
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.domain.sensor.DeviceSensorSnapshot
import com.eli.ballisticspec.domain.usecase.CalculateSniperSolutionUseCase
import com.eli.ballisticspec.domain.usecase.FetchOnlineAtmosphericDataUseCase
import com.eli.ballisticspec.domain.usecase.GetReticleDefinitionsUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.SimulateWezHitProbabilityUseCase
import com.eli.ballisticspec.domain.util.MonteCarloWezSimulator
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SniperAsyncPublicationTest {
    private val dispatcher = StandardTestDispatcher()
    private val observeProfile: ObserveActiveProfileUseCase = mockk()
    private val sensor: DeviceSensorRepository = mockk()
    private val calculate: CalculateSniperSolutionUseCase = mockk()
    private val simulate: SimulateWezHitProbabilityUseCase = mockk()
    private val weather: FetchOnlineAtmosphericDataUseCase = mockk()
    private val ble: BlePeripheralRepository = mockk()
    private val bleData = MutableStateFlow<BlePeripheralData?>(null)
    private val primary: SniperFiringSolution = mockk(relaxed = true)
    private lateinit var viewModel: SniperViewModel

    @Before fun setup() {
        Dispatchers.setMain(dispatcher)
        every { observeProfile() } returns flowOf(null)
        every { sensor.observeSensors() } returns emptyFlow()
        every { ble.liveData } returns bleData
        coEvery {
            calculate.invoke(
                profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()
            )
        } returns primary
        viewModel = SniperViewModel(
            observeActiveProfileUseCase = observeProfile,
            calculateSniperSolutionUseCase = calculate,
            getReticleDefinitionsUseCase = GetReticleDefinitionsUseCase(),
            deviceSensorRepository = sensor,
            fetchOnlineAtmosphericDataUseCase = weather,
            defaultDispatcher = dispatcher,
            simulateWezHitProbabilityUseCase = simulate,
            blePeripheralRepository = ble
        )
    }

    @After fun teardown() { Dispatchers.resetMain() }

    @Test fun `pending solve immediately withdraws old values and cannot simulate`() = runTest(dispatcher) {
        runCurrent(); advanceTimeBy(30); runCurrent()
        assertSame(primary, viewModel.uiState.value.solution)
        val release = CompletableDeferred<Unit>()
        coEvery { calculate.invoke(any(), any(), any(), any(), any()) } coAnswers {
            release.await()
            primary
        }
        try {
            viewModel.onAction(SniperUiAction.UpdateDistance(800f))
            assertEquals(null, viewModel.uiState.value.solution)
            assertTrue(viewModel.uiState.value.isCalculatingSolution)
            viewModel.onAction(SniperUiAction.TriggerShotSimulation)
            assertEquals(false, viewModel.uiState.value.isSimulatingShotTof)
            advanceTimeBy(30); runCurrent()
            assertEquals(null, viewModel.uiState.value.solution)
            release.complete(Unit); runCurrent()
            assertSame(primary, viewModel.uiState.value.solution)
            assertEquals(false, viewModel.uiState.value.isCalculatingSolution)
        } finally { release.complete(Unit); runCurrent() }
    }

    @Test fun `simulation is single flight and old completion cannot end a later flight`() = runTest(dispatcher) {
        runCurrent(); advanceTimeBy(30); runCurrent()
        every { primary.flightTimeSeconds } returns 1f
        viewModel.onAction(SniperUiAction.TriggerShotSimulation)
        assertTrue(viewModel.uiState.value.isSimulatingShotTof)
        runCurrent(); advanceTimeBy(250); runCurrent()
        viewModel.onAction(SniperUiAction.TriggerShotSimulation)
        advanceTimeBy(750); runCurrent()
        assertEquals(false, viewModel.uiState.value.isSimulatingShotTof)
        viewModel.onAction(SniperUiAction.TriggerShotSimulation)
        runCurrent(); advanceTimeBy(250); runCurrent()
        assertTrue(viewModel.uiState.value.isSimulatingShotTof)
        viewModel.onAction(SniperUiAction.UpdateDistance(800f))
        assertEquals(false, viewModel.uiState.value.isSimulatingShotTof)
        advanceTimeBy(30); runCurrent()
        viewModel.onAction(SniperUiAction.TriggerShotSimulation)
        runCurrent(); advanceTimeBy(720); runCurrent()
        assertTrue(viewModel.uiState.value.isSimulatingShotTof)
        advanceTimeBy(280); runCurrent()
        assertEquals(false, viewModel.uiState.value.isSimulatingShotTof)
    }

    @Test fun `invalid flight times cannot start simulation`() = runTest(dispatcher) {
        runCurrent(); advanceTimeBy(30); runCurrent()
        listOf(0f, -1f, Float.NaN, Float.POSITIVE_INFINITY).forEach { time ->
            every { primary.flightTimeSeconds } returns time
            viewModel.onAction(SniperUiAction.TriggerShotSimulation)
            assertEquals(false, viewModel.uiState.value.isSimulatingShotTof)
        }
    }

    @Test fun `invalid actual WEZ request retains trajectory and valid request recovers`() = runTest(dispatcher) {
        runCurrent(); advanceTimeBy(30); runCurrent()
        val actual = com.eli.ballisticspec.domain.util.SniperBallisticsSolver.solve(
            dragModel = com.eli.ballisticspec.core.model.DragModel.G7,
            ballisticCoefficient = .243f, bulletWeightGrains = 175f, calibratedMuzzleVelocityMps = 800f,
            powderTempSensitivityFpsPerF = 0f, totalSightHeightInches = 1.5f,
            zeroConditions = com.eli.ballisticspec.core.model.ZeroConditions(100f),
            currentAtmosphere = com.eli.ballisticspec.core.model.AtmosphericConditions.standardSeaLevel(),
            targetInput = SniperTargetInput(distanceMeters = 457.2f), windBracket = WindBracket())
        coEvery { simulate.invoke(nominalSolution = any(), targetDistanceMeters = any(),
            targetDimensions = any(), uncertainties = any()) } coAnswers {
            MonteCarloWezSimulator.simulate(actual, arg(1), arg(2), arg(3))
        }
        viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.IPSC_A,
            WezUncertainties(windSpeedSdMps = Float.NaN)))
        runCurrent()
        assertSame(primary, viewModel.uiState.value.solution)
        assertEquals(null, viewModel.uiState.value.wezSimulationResult)
        viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.IPSC_A, WezUncertainties()))
        runCurrent()
        assertTrue(viewModel.uiState.value.wezSimulationResult != null)
        assertSame(primary, viewModel.uiState.value.solution)
    }

    @Test fun `ordinary WEZ rejection remains unavailable and later request recovers`() = runTest(dispatcher) {
        runCurrent(); advanceTimeBy(30); runCurrent()
        val success: WezSimulationResult = mockk(relaxed = true)
        coEvery { simulate.invoke(nominalSolution = any(), targetDistanceMeters = any(),
            targetDimensions = any(), uncertainties = any()) } coAnswers {
            if (arg<TargetDimensions>(2).widthCm == 30f) throw IllegalArgumentException("Unsupported WEZ")
            success
        }
        viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.GONG_12_INCH.copy(widthCm = 30f), WezUncertainties()))
        runCurrent()
        assertSame(primary, viewModel.uiState.value.solution)
        assertEquals(null, viewModel.uiState.value.wezSimulationResult)
        viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.IPSC_A, WezUncertainties()))
        runCurrent()
        assertSame(success, viewModel.uiState.value.wezSimulationResult)
    }

    @Test fun `old noncooperative WEZ failure cannot clear newer success`() = runTest(dispatcher) {
        runCurrent(); advanceTimeBy(30); runCurrent()
        val started = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val success: WezSimulationResult = mockk(relaxed = true)
        coEvery { simulate.invoke(nominalSolution = any(), targetDistanceMeters = any(),
            targetDimensions = any(), uncertainties = any()) } coAnswers {
            if (arg<TargetDimensions>(2).widthCm == 30f) {
                started.complete(Unit)
                withContext(NonCancellable) { release.await() }
                throw IllegalArgumentException("Old unsupported WEZ")
            }
            success
        }
        try {
            viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.IPSC_A.copy(widthCm = 30f), WezUncertainties()))
            runCurrent(); assertTrue(started.isCompleted)
            viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.IPSC_A, WezUncertainties()))
            runCurrent(); assertSame(success, viewModel.uiState.value.wezSimulationResult)
        } finally { release.complete(Unit); runCurrent() }
        assertSame(success, viewModel.uiState.value.wezSimulationResult)
        assertSame(primary, viewModel.uiState.value.solution)
    }

    @Test fun `WEZ cancellation cannot publish a result and later request recovers`() = runTest(dispatcher) {
        runCurrent(); advanceTimeBy(30); runCurrent()
        val success: WezSimulationResult = mockk(relaxed = true)
        coEvery { simulate.invoke(nominalSolution = any(), targetDistanceMeters = any(),
            targetDimensions = any(), uncertainties = any()) } coAnswers {
            if (arg<TargetDimensions>(2).widthCm == 30f) throw CancellationException("Cancelled WEZ")
            success
        }
        viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.IPSC_A.copy(widthCm = 30f), WezUncertainties()))
        runCurrent()
        assertEquals(null, viewModel.uiState.value.wezSimulationResult)
        viewModel.onAction(SniperUiAction.RunWezSimulation(TargetDimensions.IPSC_A, WezUncertainties()))
        runCurrent()
        assertSame(success, viewModel.uiState.value.wezSimulationResult)
    }

    @Test fun `range card solve uses its stored azimuth and wind`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()

        val calls = mutableListOf<Pair<SniperTargetInput, WindBracket>>()
        coEvery {
            calculate.invoke(
                profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()
            )
        } coAnswers {
            calls += arg<SniperTargetInput>(3) to arg<WindBracket>(4)
            primary
        }
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("A", "card", "A", 600f, inclinationDegrees = 5f,
                azimuthDegrees = 90f, windSpeedMps = 7f)
        )))
        advanceTimeBy(30)
        runCurrent()

        val cardCall = calls.last { it.first.distanceMeters == 600f }
        assertEquals(5f, cardCall.first.lookAngleDegrees, 0f)
        assertEquals(90f, cardCall.first.azimuthHeadingDegrees, 0f)
        assertEquals(7f, cardCall.second.speedAverageMps, 0f)
        assertSame(primary, viewModel.uiState.value.rangeCardTargets.single().solution)
    }

    @Test fun `loading and switching cards retains global wind for a card without override`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("A", "card", "A", 600f, azimuthDegrees = 90f, windSpeedMps = 7f),
            TargetEntry("B", "card", "B", 700f, azimuthDegrees = 270f, windSpeedMps = null)
        )))
        assertEquals("A", viewModel.uiState.value.activeTargetId)
        assertEquals(600f, viewModel.uiState.value.targetInput.distanceMeters, 0f)
        assertEquals(7f, viewModel.uiState.value.windBracket.speedAverageMps, 0f)

        viewModel.onAction(SniperUiAction.SelectRangeCardTarget("B"))
        assertEquals(700f, viewModel.uiState.value.targetInput.distanceMeters, 0f)
        assertEquals(270f, viewModel.uiState.value.targetInput.azimuthHeadingDegrees, 0f)
        assertEquals(4.47f, viewModel.uiState.value.windBracket.speedAverageMps, 0f)
    }

    @Test fun `stored north azimuth zero is not inherited from an earlier heading`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        viewModel.onAction(SniperUiAction.UpdateAzimuthHeading(45f))
        advanceTimeBy(30)
        runCurrent()

        val cardHeadings = mutableListOf<Float>()
        coEvery {
            calculate.invoke(
                profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()
            )
        } coAnswers {
            cardHeadings += arg<SniperTargetInput>(3).azimuthHeadingDegrees
            primary
        }
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("N", "card", "North", 600f, azimuthDegrees = 0f)
        )))
        advanceTimeBy(30)
        runCurrent()
        assertEquals(0f, viewModel.uiState.value.targetInput.azimuthHeadingDegrees, 0f)
        assertTrue(cardHeadings.isNotEmpty())
        assertTrue(cardHeadings.all { it == 0f })
    }

    @Test fun `compass wind direction is relative to each range card heading`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        viewModel.onAction(SniperUiAction.UpdateGeographicWindDirection(90f))
        viewModel.onAction(SniperUiAction.SetWindReferenceMode(WindReferenceMode.COMPASS_NORTH))
        val calls = mutableListOf<Pair<Float, WindBracket>>()
        coEvery {
            calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any())
        } coAnswers {
            calls += arg<SniperTargetInput>(3).distanceMeters to arg<WindBracket>(4)
            primary
        }
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("N", "card", "North", 600f, azimuthDegrees = 0f),
            TargetEntry("E", "card", "East", 700f, azimuthDegrees = 90f)
        )))
        advanceTimeBy(30)
        runCurrent()
        assertEquals(3f, calls.last { it.first == 600f }.second.directionClockHour, 0f)
        assertEquals(12f, calls.last { it.first == 700f }.second.directionClockHour, 0f)
        viewModel.onAction(SniperUiAction.SelectRangeCardTarget("E"))
        assertEquals(12f, viewModel.uiState.value.windBracket.directionClockHour, 0f)
    }

    @Test fun `clearing stage cards restores global wind at the retained heading`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        viewModel.onAction(SniperUiAction.UpdateGeographicWindDirection(90f))
        viewModel.onAction(SniperUiAction.SetWindReferenceMode(WindReferenceMode.COMPASS_NORTH))
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("E", "card", "East", 700f, azimuthDegrees = 90f, windSpeedMps = 12f)
        )))
        assertEquals(12f, viewModel.uiState.value.windBracket.directionClockHour, 0f)
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(emptyList()))
        assertEquals(90f, viewModel.uiState.value.targetInput.azimuthHeadingDegrees, 0f)
        assertEquals(4.47f, viewModel.uiState.value.windBracket.speedAverageMps, 0f)
        assertEquals(12f, viewModel.uiState.value.windBracket.directionClockHour, 0f)
    }

    @Test fun `deselecting card preserves global direct clock direction`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        viewModel.onAction(SniperUiAction.UpdateWindDirection(9f))
        assertEquals(9f, viewModel.uiState.value.windBracket.directionClockHour, 0f)
        viewModel.onAction(SniperUiAction.AddRangeCardTarget("A", 600f))
        val id = viewModel.uiState.value.rangeCardTargets.single().id
        viewModel.onAction(SniperUiAction.SelectRangeCardTarget(id))
        assertEquals(9f, viewModel.uiState.value.windBracket.directionClockHour, 0f)
        viewModel.onAction(SniperUiAction.SelectRangeCardTarget(id))
        assertEquals(null, viewModel.uiState.value.activeTargetId)
        assertEquals(9f, viewModel.uiState.value.windBracket.directionClockHour, 0f)
    }

    @Test fun `selected card gust and its row use one global gust policy`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("A", "card", "A", 600f, windSpeedMps = 7f),
            TargetEntry("B", "card", "B", 700f, windSpeedMps = null)
        )))
        viewModel.onAction(SniperUiAction.UpdateWindSpeed(7f, 11f))
        val calls = mutableListOf<Pair<Float, WindBracket>>()
        coEvery {
            calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any())
        } coAnswers {
            calls += arg<SniperTargetInput>(3).distanceMeters to arg<WindBracket>(4)
            primary
        }
        advanceTimeBy(30)
        runCurrent()
        val aCalls = calls.filter { it.first == 600f }
        assertEquals(2, aCalls.size)
        assertTrue(aCalls.all { it.second.speedAverageMps == 7f && it.second.speedGustMps == 11f })
        val bCall = calls.single { it.first == 700f }
        assertEquals(4.47f, bCall.second.speedAverageMps, 0f)
        assertEquals(11f, bCall.second.speedGustMps, 0f)
    }

    @Test fun `BLE auto advance applies next card wind override`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("A", "card", "A", 600f, windSpeedMps = 7f),
            TargetEntry("B", "card", "B", 700f, windSpeedMps = 12f)
        )))
        assertEquals(7f, viewModel.uiState.value.windBracket.speedAverageMps, 0f)
        bleData.value = BlePeripheralData(deviceName = "rangefinder", targetRangeMeters = 650f)
        runCurrent()
        assertEquals("B", viewModel.uiState.value.activeTargetId)
        assertEquals(700f, viewModel.uiState.value.targetInput.distanceMeters, 0f)
        assertEquals(12f, viewModel.uiState.value.windBracket.speedAverageMps, 0f)
    }

    @Test fun `deleting an inactive card during its actual row solve cannot republish it`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        val rowStarted = CompletableDeferred<Unit>()
        val releaseRow = CompletableDeferred<Unit>()
        coEvery {
            calculate.invoke(profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any())
        } coAnswers {
            if (arg<SniperTargetInput>(3).distanceMeters == 600f) {
                rowStarted.complete(Unit)
                withContext(NonCancellable) { releaseRow.await() }
            }
            primary
        }
        try {
            viewModel.onAction(SniperUiAction.AddRangeCardTarget("inactive", 600f))
            advanceTimeBy(30)
            runCurrent()
            assertTrue(rowStarted.isCompleted)
            val id = viewModel.uiState.value.rangeCardTargets.single().id
            viewModel.onAction(SniperUiAction.DeleteRangeCardTarget(id))
            assertTrue(viewModel.uiState.value.rangeCardTargets.isEmpty())
        } finally {
            releaseRow.complete(Unit)
            runCurrent()
        }
        assertTrue(viewModel.uiState.value.rangeCardTargets.isEmpty())
    }

    @Test fun `deleting a card during its solve cannot resurrect it`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()

        val cardStarted = CompletableDeferred<Unit>()
        val releaseCard = CompletableDeferred<Unit>()
        coEvery {
            calculate.invoke(
                profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()
            )
        } coAnswers {
            if (arg<SniperTargetInput>(3).distanceMeters == 600f) {
                cardStarted.complete(Unit)
                withContext(NonCancellable) { releaseCard.await() }
            }
            primary
        }
        viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
            TargetEntry("A", "card", "A", 600f)
        )))
        advanceTimeBy(30)
        runCurrent()
        assertTrue(cardStarted.isCompleted)
        viewModel.onAction(SniperUiAction.DeleteRangeCardTarget("A"))
        assertTrue(viewModel.uiState.value.rangeCardTargets.isEmpty())

        releaseCard.complete(Unit)
        runCurrent()
        assertTrue(viewModel.uiState.value.rangeCardTargets.isEmpty())
        assertEquals(null, viewModel.uiState.value.activeTargetId)
    }

    @Test fun `WEZ launch keeps solution and range from one state snapshot`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        assertSame(primary, viewModel.uiState.value.solution)
        val capturedRanges = mutableListOf<Float>()
        val wezResult: WezSimulationResult = mockk(relaxed = true)
        coEvery {
            simulate.invoke(
                nominalSolution = any(), targetDistanceMeters = any(),
                targetDimensions = any(), uncertainties = any()
            )
        } coAnswers {
            assertSame(primary, arg<SniperFiringSolution>(0))
            capturedRanges += arg<Float>(1)
            wezResult
        }
        val dimensions = TargetDimensions(TargetGeometryType.CIRCULAR_GONG, 30f, 30f)
        viewModel.onAction(SniperUiAction.RunWezSimulation(dimensions, WezUncertainties()))
        viewModel.onAction(SniperUiAction.UpdateDistance(800f))
        runCurrent()
        assertTrue(capturedRanges.isEmpty() || capturedRanges == listOf(457.2f))
        assertEquals(null, viewModel.uiState.value.wezSimulationResult)
    }

    @Test fun `older noncooperative WEZ completion cannot replace a newer result`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        val startedA = CompletableDeferred<Unit>()
        val releaseA = CompletableDeferred<Unit>()
        val resultA: WezSimulationResult = mockk(relaxed = true)
        val resultB: WezSimulationResult = mockk(relaxed = true)
        coEvery {
            simulate.invoke(
                nominalSolution = any(), targetDistanceMeters = any(),
                targetDimensions = any(), uncertainties = any()
            )
        } coAnswers {
            if (arg<TargetDimensions>(2).widthCm == 30f) {
                startedA.complete(Unit)
                withContext(NonCancellable) { releaseA.await() }
                resultA
            } else resultB
        }
        try {
            viewModel.onAction(SniperUiAction.RunWezSimulation(
                TargetDimensions(TargetGeometryType.CIRCULAR_GONG, 30f, 30f), WezUncertainties()
            ))
            runCurrent()
            assertTrue(startedA.isCompleted)
            viewModel.onAction(SniperUiAction.RunWezSimulation(
                TargetDimensions(TargetGeometryType.CIRCULAR_GONG, 40f, 40f), WezUncertainties()
            ))
            runCurrent()
            assertSame(resultB, viewModel.uiState.value.wezSimulationResult)
        } finally {
            releaseA.complete(Unit)
            runCurrent()
        }
        assertSame(resultB, viewModel.uiState.value.wezSimulationResult)
    }

    @Test fun `new WEZ request clears the previous result while it is pending`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        val resultA: WezSimulationResult = mockk(relaxed = true)
        val resultB: WezSimulationResult = mockk(relaxed = true)
        val releaseB = CompletableDeferred<Unit>()
        coEvery {
            simulate.invoke(nominalSolution = any(), targetDistanceMeters = any(),
                targetDimensions = any(), uncertainties = any())
        } coAnswers {
            if (arg<TargetDimensions>(2).widthCm == 30f) resultA
            else {
                releaseB.await()
                resultB
            }
        }
        viewModel.onAction(SniperUiAction.RunWezSimulation(
            TargetDimensions(TargetGeometryType.CIRCULAR_GONG, 30f, 30f), WezUncertainties()
        ))
        runCurrent()
        assertSame(resultA, viewModel.uiState.value.wezSimulationResult)
        try {
            viewModel.onAction(SniperUiAction.RunWezSimulation(
                TargetDimensions(TargetGeometryType.CIRCULAR_GONG, 40f, 40f), WezUncertainties()
            ))
            assertEquals(null, viewModel.uiState.value.wezSimulationResult)
        } finally {
            releaseB.complete(Unit)
            runCurrent()
        }
        assertSame(resultB, viewModel.uiState.value.wezSimulationResult)
    }

    @Test fun `old noncooperative solver failure cannot clear newer success`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        val startedA = CompletableDeferred<Unit>()
        val releaseA = CompletableDeferred<Unit>()
        coEvery {
            calculate.invoke(
                profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()
            )
        } coAnswers {
            if (arg<SniperTargetInput>(3).distanceMeters == 800f) {
                startedA.complete(Unit)
                withContext(NonCancellable) { releaseA.await() }
                error("Old unsupported request")
            }
            primary
        }
        try {
            viewModel.onAction(SniperUiAction.UpdateDistance(800f))
            advanceTimeBy(30)
            runCurrent()
            assertTrue(startedA.isCompleted)
            viewModel.onAction(SniperUiAction.UpdateDistance(900f))
            advanceTimeBy(30)
            runCurrent()
            assertSame(primary, viewModel.uiState.value.solution)
        } finally {
            releaseA.complete(Unit)
            runCurrent()
        }
        assertSame(primary, viewModel.uiState.value.solution)
        assertEquals(900f, viewModel.uiState.value.targetInput.distanceMeters, 0f)
    }

    @Test fun `unsupported range card retains valid primary solution`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        coEvery {
            calculate.invoke(
                profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()
            )
        } coAnswers {
            if (arg<SniperTargetInput>(3).distanceMeters == 600f) error("Unsupported card")
            primary
        }
        viewModel.onAction(SniperUiAction.AddRangeCardTarget("A", 600f))
        advanceTimeBy(30)
        runCurrent()
        assertSame(primary, viewModel.uiState.value.solution)
        assertEquals(null, viewModel.uiState.value.rangeCardTargets.single().solution)
    }

    @Test fun `editing a card with the same id rejects its older noncooperative answer`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        val startedOld = CompletableDeferred<Unit>()
        val releaseOld = CompletableDeferred<Unit>()
        val oldAnswer: SniperFiringSolution = mockk(relaxed = true)
        val newAnswer: SniperFiringSolution = mockk(relaxed = true)
        coEvery {
            calculate.invoke(
                profile = any(), zeroConditions = any(), currentAtmosphere = any(),
                targetInput = any(), windBracket = any()
            )
        } coAnswers {
            if (arg<SniperTargetInput>(3).distanceMeters == 600f) {
                startedOld.complete(Unit)
                withContext(NonCancellable) { releaseOld.await() }
                oldAnswer
            } else newAnswer
        }
        try {
            viewModel.onAction(SniperUiAction.LoadMatchStageTargets(listOf(
                TargetEntry("A", "card", "A", 600f)
            )))
            advanceTimeBy(30)
            runCurrent()
            assertTrue(startedOld.isCompleted)

            viewModel.onAction(SniperUiAction.UpdateDistance(700f))
            advanceTimeBy(30)
            runCurrent()
            assertEquals("A", viewModel.uiState.value.rangeCardTargets.single().id)
            assertEquals(700f, viewModel.uiState.value.rangeCardTargets.single().distanceMeters, 0f)
            assertSame(newAnswer, viewModel.uiState.value.rangeCardTargets.single().solution)
        } finally {
            releaseOld.complete(Unit)
            runCurrent()
        }
        assertSame(newAnswer, viewModel.uiState.value.solution)
        assertSame(newAnswer, viewModel.uiState.value.rangeCardTargets.single().solution)
    }

    @Test fun `motion recalculation preserves stale solution and does not flag isCalculatingSolution`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        assertSame(primary, viewModel.uiState.value.solution)
        assertEquals(false, viewModel.uiState.value.isCalculatingSolution)

        val release = CompletableDeferred<Unit>()
        coEvery { calculate.invoke(any(), any(), any(), any(), any()) } coAnswers {
            release.await()
            primary
        }

        try {
            viewModel.recalculateSolution(isMotionUpdate = true)
            // Motion update should keep isCalculatingSolution = false to prevent blue flashing UI
            assertEquals(false, viewModel.uiState.value.isCalculatingSolution)
            // It should hold staleSolution so reticle and HUD DOPE card do not collapse
            assertSame(primary, viewModel.uiState.value.staleSolution)
            assertSame(primary, viewModel.uiState.value.displaySolution)
        } finally {
            release.complete(Unit)
            runCurrent()
        }
        assertEquals(false, viewModel.uiState.value.isCalculatingSolution)
        assertSame(primary, viewModel.uiState.value.solution)
        assertEquals(null, viewModel.uiState.value.staleSolution)
    }

    @Test fun `motion recalculation keeps simulation trigger functional via staleSolution without getting stuck`() = runTest(dispatcher) {
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        every { primary.flightTimeSeconds } returns 1.0f
        val updated: SniperFiringSolution = mockk(relaxed = true)
        every { updated.flightTimeSeconds } returns 1.05f

        val release = CompletableDeferred<Unit>()
        coEvery { calculate.invoke(any(), any(), any(), any(), any()) } coAnswers {
            release.await()
            updated
        }

        try {
            viewModel.recalculateSolution(isMotionUpdate = true)
            assertEquals(null, viewModel.uiState.value.solution)
            assertSame(primary, viewModel.uiState.value.staleSolution)
            assertEquals(false, viewModel.uiState.value.isCalculatingSolution)

            viewModel.onAction(SniperUiAction.TriggerShotSimulation)
            assertTrue(viewModel.uiState.value.isSimulatingShotTof)
        } finally {
            release.complete(Unit)
            runCurrent()
        }

        assertSame(updated, viewModel.uiState.value.solution)
        assertEquals(null, viewModel.uiState.value.staleSolution)
        assertTrue(viewModel.uiState.value.isSimulatingShotTof)

        advanceTimeBy(1000)
        runCurrent()
        assertEquals(false, viewModel.uiState.value.isSimulatingShotTof)
    }

    @Test fun `sensor azimuth and roll wraparound within hysteresis does not trigger motion recalculation`() = runTest(dispatcher) {
        val sensorFlow = MutableStateFlow(
            DeviceSensorSnapshot(
                pitchInclineDegrees = 5f,
                rollCantDegrees = 179.8f,
                azimuthHeadingDegrees = 359.5f
            )
        )
        every { sensor.observeSensors() } returns sensorFlow
        val localVm = SniperViewModel(
            observeActiveProfileUseCase = observeProfile,
            calculateSniperSolutionUseCase = calculate,
            getReticleDefinitionsUseCase = GetReticleDefinitionsUseCase(),
            deviceSensorRepository = sensor,
            fetchOnlineAtmosphericDataUseCase = weather,
            defaultDispatcher = dispatcher,
            simulateWezHitProbabilityUseCase = simulate,
            blePeripheralRepository = ble
        )
        localVm.onAction(SniperUiAction.StartSensorStreaming)
        runCurrent()
        advanceTimeBy(30)
        runCurrent()
        clearMocks(calculate, answers = false)

        // Wrap across 360->0 azimuth (0.7 deg) and +180->-180 roll (0.3 deg) stay within hysteresis
        sensorFlow.value = DeviceSensorSnapshot(
            pitchInclineDegrees = 5f,
            rollCantDegrees = -179.9f,
            azimuthHeadingDegrees = 0.2f
        )
        runCurrent()
        coVerify(exactly = 0) { calculate.invoke(any(), any(), any(), any(), any()) }
        assertSame(primary, localVm.uiState.value.solution)

        // Real 2.8 deg azimuth turn triggers motion recalculation cleanly
        sensorFlow.value = DeviceSensorSnapshot(
            pitchInclineDegrees = 5f,
            rollCantDegrees = -179.9f,
            azimuthHeadingDegrees = 3.0f
        )
        runCurrent()
        coVerify(exactly = 1) { calculate.invoke(any(), any(), any(), any(), any()) }
        assertSame(primary, localVm.uiState.value.solution)
    }
}
