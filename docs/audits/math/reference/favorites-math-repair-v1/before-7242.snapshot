package com.eli.ballisticspec.feature.hitfactor.ui

import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HitFactorTimeBoundaryTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: HitFactorViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = HitFactorViewModel(
            HitFactorUseCases(CalculateHitFactorUseCase(), CalculateTacticalBreakEvenUseCase())
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun finiteTimerRouteRetainsTwoDecimalTimeAndScore() {
        viewModel.initialize(initialTimeSeconds = 12.34, initialShotsCount = 6)

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(12.34, state.score.stageTimeSeconds, 0.0)
        assertEquals(12.34, state.initialTimerSeconds!!, 0.0)
        assertEquals("12.34", state.rawTimeString)
        assertEquals(30, state.score.rawPoints)
        assertEquals(30.0 / 12.34, state.score.hitFactor, 1e-12)
    }

    @Test
    fun infiniteTimerRouteUsesOrdinaryDefaultWithoutRetainingTimerValue() {
        viewModel.initialize(initialTimeSeconds = Double.POSITIVE_INFINITY, initialShotsCount = 6)

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(5.0, state.score.stageTimeSeconds, 0.0)
        assertEquals("5.00", state.rawTimeString)
        assertNull(state.initialTimerSeconds)
        assertEquals(6.0, state.score.hitFactor, 0.0)
    }

    @Test
    fun veryLargeFiniteTimerRouteClampsBeforeRounding() {
        viewModel.initialize(initialTimeSeconds = Double.MAX_VALUE, initialShotsCount = 6)

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(999.99, state.score.stageTimeSeconds, 0.0)
        assertEquals(999.99, state.initialTimerSeconds!!, 0.0)
        assertEquals("999.99", state.rawTimeString)
    }

    @Test
    fun tinyPositiveTimerRouteUsesExistingMinimumEditableTime() {
        viewModel.initialize(initialTimeSeconds = .004, initialShotsCount = 6)

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(.01, state.score.stageTimeSeconds, 0.0)
        assertEquals(.01, state.initialTimerSeconds!!, 0.0)
        assertEquals("0.01", state.rawTimeString)
        assertEquals(30.0 / .01, state.score.hitFactor, 1e-9)
    }

    @Test
    fun nanStageActionLeavesScoreAndEditableTimeUnchanged() {
        viewModel.initialize(initialTimeSeconds = 12.34, initialShotsCount = 6)
        val before = viewModel.uiState.value

        viewModel.onAction(HitFactorUiAction.SetStageTime(Double.NaN))

        assertSame(before, viewModel.uiState.value)
    }

    @Test
    fun infiniteStageActionsLeaveScoreAndEditableTimeUnchanged() {
        viewModel.initialize(initialTimeSeconds = 12.34, initialShotsCount = 6)
        val before = viewModel.uiState.value

        viewModel.onAction(HitFactorUiAction.SetStageTime(Double.POSITIVE_INFINITY))
        assertSame(before, viewModel.uiState.value)
        viewModel.onAction(HitFactorUiAction.SetStageTime(Double.NEGATIVE_INFINITY))
        assertSame(before, viewModel.uiState.value)
    }

    @Test
    fun nonfiniteTypedTimeDoesNotChangeScoredSeconds() {
        viewModel.initialize(initialTimeSeconds = 12.34, initialShotsCount = 6)

        viewModel.onAction(HitFactorUiAction.SetRawTimeString("Infinity"))

        val state = viewModel.uiState.value as HitFactorUiState.Ready
        assertEquals(12.34, state.score.stageTimeSeconds, 0.0)
        assertEquals(30.0 / 12.34, state.score.hitFactor, 1e-12)
    }
}
