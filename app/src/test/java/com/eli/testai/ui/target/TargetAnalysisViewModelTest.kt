package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TargetAnalysisViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: TargetAnalysisViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val calculateUseCase = CalculateShotGroupUseCase()
        val savedStateHandle = SavedStateHandle()
        viewModel = TargetAnalysisViewModel(savedStateHandle, calculateUseCase)
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun getSuccessState(): TargetAnalysisUiState.Success {
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertTrue("Expected Success state but was $state", state is TargetAnalysisUiState.Success)
        return state as TargetAnalysisUiState.Success
    }

    @Test
    fun `initial state is CALIBRATE_SCALE with empty impacts`() {
        val state = getSuccessState()
        assertEquals(AnalysisMode.CALIBRATE_SCALE, state.mode)
        assertEquals(0, state.impacts.size)
        assertNull(state.targetImageUri)
        assertNull(state.result)
    }

    @Test
    fun `SetMode updates mode in state`() {
        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
        assertEquals(AnalysisMode.MARK_IMPACTS, getSuccessState().mode)

        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT))
        assertEquals(AnalysisMode.SET_AIM_POINT, getSuccessState().mode)
    }

    @Test
    fun `SetTargetImageUri updates targetImageUri in state`() {
        val testUri = "file:///cache/target_test.jpg"
        viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri(testUri))
        assertEquals(testUri, getSuccessState().targetImageUri)

        viewModel.onAction(TargetAnalysisUiAction.ClearTargetImage)
        assertNull(getSuccessState().targetImageUri)
    }

    @Test
    fun `SetReferenceP1 and SetReferenceP2 sets scale calibration`() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        assertEquals(p1, getSuccessState().calibration.referenceP1)

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        assertEquals(p2, getSuccessState().calibration.referenceP2)
    }

    @Test
    fun `AddImpact adds bullet impact and calculates ballistics when P1 and P2 set`() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))

        val shot1 = Offset(150f, 150f)
        val shot2 = Offset(160f, 150f)

        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot1))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot2))

        val state = getSuccessState()
        assertEquals(2, state.impacts.size)
        assertNotNull(state.result)
        assertEquals(2, state.result?.shotCount)
    }

    @Test
    fun `UndoImpact undos P2 then P1 before undoing group impacts`() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))

        // First Undo removes P2
        viewModel.onAction(TargetAnalysisUiAction.UndoImpact)
        assertNull(getSuccessState().calibration.referenceP2)
        assertNotNull(getSuccessState().calibration.referenceP1)

        // Second Undo removes P1
        viewModel.onAction(TargetAnalysisUiAction.UndoImpact)
        assertNull(getSuccessState().calibration.referenceP1)
    }

    @Test
    fun `SelectCaliber updates caliber in calibration`() {
        viewModel.onAction(TargetAnalysisUiAction.SelectCaliber(CaliberPreset.CAL_308_WIN))
        assertEquals(CaliberPreset.CAL_308_WIN, getSuccessState().calibration.caliber)
    }

    @Test
    fun `ToggleGroupRow toggles group row visibility state`() {
        org.junit.Assert.assertFalse(getSuccessState().showGroupRow)
        viewModel.onAction(TargetAnalysisUiAction.ToggleGroupRow)
        assertTrue(getSuccessState().showGroupRow)
    }

    @Test
    fun `UpdateZeroDistance and UpdateSightHeight update calibration`() {
        viewModel.onAction(TargetAnalysisUiAction.UpdateZeroDistance(100f))
        assertEquals(100f, getSuccessState().calibration.zeroDistanceValue, 0.01f)

        viewModel.onAction(TargetAnalysisUiAction.UpdateSightHeight(2.9f))
        assertEquals(2.9f, getSuccessState().calibration.sightHeightInches, 0.01f)
    }
}
