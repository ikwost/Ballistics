package com.eli.ballisticspec.feature.hitfactor.ui

import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HitFactorViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val calculateHitFactor = CalculateHitFactorUseCase()
    private val calculateTacticalBreakEven = CalculateTacticalBreakEvenUseCase()
    private val useCases = HitFactorUseCases(
        calculateHitFactor = calculateHitFactor,
        calculateTacticalBreakEven = calculateTacticalBreakEven
    )
    private lateinit var viewModel: HitFactorViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = HitFactorViewModel(useCases)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initialize correctly sets initial time and shots count`() = runTest {
        viewModel.initialize(initialTimeSeconds = 10.50, initialShotsCount = 20)

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(10.50, state.score.stageTimeSeconds, 0.001)
        assertEquals(20, state.score.aHits)
        assertEquals(0, state.score.cHits)
        assertEquals(100, state.score.rawPoints)
        assertEquals(100.0 / 10.50, state.score.hitFactor, 0.0001)
    }

    @Test
    fun `increment and decrement actions update points and hit factor dynamically`() = runTest {
        viewModel.initialize(initialTimeSeconds = 5.00, initialShotsCount = 0)

        viewModel.onAction(HitFactorUiAction.IncrementA) // +5
        viewModel.onAction(HitFactorUiAction.IncrementA) // +5 -> 10 pts
        viewModel.onAction(HitFactorUiAction.IncrementC) // +3 -> 13 pts

        var state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(2, state.score.aHits)
        assertEquals(1, state.score.cHits)
        assertEquals(13, state.score.rawPoints)
        assertEquals(13.0 / 5.00, state.score.hitFactor, 0.0001)

        // Add a miss penalty (-10 pts)
        viewModel.onAction(HitFactorUiAction.IncrementMiss)
        state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(1, state.score.misses)
        assertEquals(3, state.score.rawPoints) // 13 - 10 = 3
        assertEquals(3.0 / 5.00, state.score.hitFactor, 0.0001)

        // Switch to Major Power Factor (C becomes 4 pts)
        viewModel.onAction(HitFactorUiAction.SetPowerFactor(ScoringPowerFactor.MAJOR))
        state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(ScoringPowerFactor.MAJOR, state.score.powerFactor)
        assertEquals(4, state.score.rawPoints) // 2*5 + 1*4 - 10 = 4
        assertEquals(4.0 / 5.00, state.score.hitFactor, 0.0001)
    }

    @Test
    fun `time update modifies hit factor and recalculates break-even analysis`() = runTest {
        viewModel.initialize(initialTimeSeconds = 10.00, initialShotsCount = 10) // 50 pts

        viewModel.onAction(HitFactorUiAction.SetStageTime(5.00)) // 50 pts / 5.0s = 10.0 HF

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(5.00, state.score.stageTimeSeconds, 0.001)
        assertEquals(10.0, state.score.hitFactor, 0.0001)
        assertEquals(2.0 / 10.0, state.tacticalAnalysis?.cToABreakEvenSeconds ?: 0.0, 0.0001)
        assertEquals(15.0 / 10.0, state.tacticalAnalysis?.missMakeupBreakEvenSeconds ?: 0.0, 0.0001)
    }

    @Test
    fun `reset scores clears all hits and penalties to zero`() = runTest {
        viewModel.initialize(initialTimeSeconds = 5.00, initialShotsCount = 10)
        viewModel.onAction(HitFactorUiAction.IncrementMiss)
        viewModel.onAction(HitFactorUiAction.IncrementNoShoot)

        viewModel.onAction(HitFactorUiAction.ResetScores)

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(0, state.score.aHits)
        assertEquals(0, state.score.cHits)
        assertEquals(0, state.score.dHits)
        assertEquals(0, state.score.misses)
        assertEquals(0, state.score.noShoots)
        assertEquals(0, state.score.procedurals)
        assertEquals(0, state.score.rawPoints)
        assertEquals(0.0, state.score.hitFactor, 0.0001)
    }

    @Test
    fun `incrementing a hit counter at Int limit keeps its maximum value`() = runTest {
        viewModel.initialize(initialTimeSeconds = 2.0, initialShotsCount = Int.MAX_VALUE)

        viewModel.onAction(HitFactorUiAction.IncrementA)

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(Int.MAX_VALUE, state.score.aHits)
        assertEquals(Int.MAX_VALUE, state.score.totalHits)
        assertTrue(state.score.hitFactor > 0.0)
    }
}
