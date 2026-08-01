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
import org.junit.Assert.assertFalse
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
    fun `SetReferenceP1 preserves referenceP2 when updating P1`() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))

        val newP1 = Offset(120f, 120f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(newP1))

        val state = getSuccessState()
        assertEquals(newP1, state.calibration.referenceP1)
        assertEquals(p2, state.calibration.referenceP2)
    }

    @Test
    fun `UpdateImpactOffset updates position of specific bullet impact`() {
        val shot1 = Offset(100f, 100f)
        val shot2 = Offset(200f, 200f)
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot1))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(shot2))

        val updatedShot1 = Offset(110f, 115f)
        viewModel.onAction(TargetAnalysisUiAction.UpdateImpactOffset(0, updatedShot1))

        val state = getSuccessState()
        assertEquals(2, state.impacts.size)
        assertEquals(updatedShot1, state.impacts[0].offset)
        assertEquals(shot2, state.impacts[1].offset)
    }

    @Test
    fun `SetAimPoint updates active group aim point`() {
        val aim = Offset(500f, 500f)
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))

        val state = getSuccessState()
        assertEquals(aim, state.activeGroup?.aimPoint)
    }

    @Test
    fun `UndoImpact in MARK_IMPACTS mode undoes shot before aim point or calibration`() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(Offset(150f, 150f)))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(Offset(160f, 160f)))

        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
        viewModel.onAction(TargetAnalysisUiAction.UndoImpact)

        val state = getSuccessState()
        assertEquals(0, state.impacts.size)
        assertNotNull(state.activeGroup?.aimPoint)
        assertNotNull(state.calibration.referenceP2)
    }

    @Test
    fun `ResetCalibration clears both reference points`() {
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(Offset(100f, 100f)))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(Offset(200f, 100f)))

        viewModel.onAction(TargetAnalysisUiAction.ResetCalibration)

        val state = getSuccessState()
        assertNull(state.calibration.referenceP1)
        assertNull(state.calibration.referenceP2)
    }

    @Test
    fun `UpdateDistance auto-syncs zeroDistanceValue when initially matched`() {
        assertEquals(100.0f, getSuccessState().calibration.distanceValue, 0.01f)
        assertEquals(100.0f, getSuccessState().calibration.zeroDistanceValue, 0.01f)

        viewModel.onAction(TargetAnalysisUiAction.UpdateDistance(50.0f))

        val state = getSuccessState()
        assertEquals(50.0f, state.calibration.distanceValue, 0.01f)
        assertEquals(50.0f, state.calibration.zeroDistanceValue, 0.01f)
    }

    @Test
    fun `SelectGunType updates gunType, caliber, turret and resets riser`() {
        viewModel.onAction(TargetAnalysisUiAction.SelectGunType(com.eli.testai.domain.model.GunTypePreset.BOLT_ACTION))

        val state = getSuccessState()
        assertEquals(com.eli.testai.domain.model.GunTypePreset.BOLT_ACTION, state.calibration.gunType)
        assertEquals(com.eli.testai.domain.model.CaliberPreset.CAL_308_WIN, state.calibration.caliber)
        assertEquals(com.eli.testai.domain.model.TurretIncrement.MOA_QUARTER, state.calibration.turretIncrement)
        assertEquals(0.0f, state.calibration.riserHeightInches, 0.01f)
    }

    @Test
    fun `RotateTargetImage rotates P1, P2, aimPoint and impacts clockwise with canvas dimensions`() {
        val p1 = Offset(100f, 200f)
        val p2 = Offset(300f, 200f)
        val aim = Offset(200f, 400f)
        val impact = Offset(220f, 420f)

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(impact))

        // Rotate 90° CW on 1000x800 canvas (W=1000, H=800 -> new x' = 800 - y, new y' = x)
        viewModel.onAction(TargetAnalysisUiAction.RotateTargetImage(canvasWidth = 1000f, canvasHeight = 800f))

        val state = getSuccessState()
        assertEquals(90f, state.imageRotationDegrees, 0.01f)
        assertEquals(Offset(600f, 100f), state.calibration.referenceP1)
        assertEquals(Offset(600f, 300f), state.calibration.referenceP2)
        assertEquals(Offset(400f, 200f), state.activeGroup?.aimPoint)
        assertEquals(Offset(380f, 220f), state.impacts[0].offset)
    }

    @Test
    fun `Single shot impact calculates zeroing clicks and shotCount 1`() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f) // 100 px = 1 inch
        val aim = Offset(150f, 150f)
        val impact = Offset(175f, 150f) // 25 px right = 0.25 inch right

        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(impact))

        val state = getSuccessState()
        assertNotNull(state.result)
        assertEquals(1, state.result?.shotCount)
        assertEquals(0.0f, state.result?.extremeSpreadInches ?: 0f, 0.01f)
        // 0.25 in right at 100 yards (~0.238 MOA) with 1/4 MOA turret = 1 click
        assertEquals(1, state.result?.windageClicks)
    }

    @Test
    fun `ClearTargetImage resets calibration, aim points, impacts, grid, and mode`() {
        val p1 = Offset(100f, 100f)
        val p2 = Offset(200f, 100f)
        val aim = Offset(150f, 150f)
        val impact = Offset(175f, 150f)

        viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///test.jpg"))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
        viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
        viewModel.onAction(TargetAnalysisUiAction.SetAimPoint(aim))
        viewModel.onAction(TargetAnalysisUiAction.AddImpact(impact))

        viewModel.onAction(TargetAnalysisUiAction.ClearTargetImage)

        val state = getSuccessState()
        assertNull(state.targetImageUri)
        assertNull(state.calibration.referenceP1)
        assertNull(state.calibration.referenceP2)
        assertNull(state.activeGroup?.aimPoint)
        assertTrue(state.impacts.isEmpty())
        assertFalse(state.showTargetGrid)
        assertEquals(AnalysisMode.CALIBRATE_SCALE, state.mode)
    }

    @Test
    fun `StartPerspectiveEdit enables perspective mode and sets initial quad`() {
        val testUri = "file:///test.jpg"
        viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri(testUri))
        viewModel.onAction(TargetAnalysisUiAction.StartPerspectiveEdit(1000f, 1000f, 1000, 1000))

        val state = getSuccessState()
        assertTrue(state.isPerspectiveMode)
        assertNotNull(state.perspectiveQuad)
        assertEquals(Offset(100f, 100f), state.perspectiveQuad?.topLeft)
        assertEquals(Offset(900f, 100f), state.perspectiveQuad?.topRight)
        assertEquals(Offset(900f, 900f), state.perspectiveQuad?.bottomRight)
        assertEquals(Offset(100f, 900f), state.perspectiveQuad?.bottomLeft)
        assertTrue(state.isQuadValid)
    }

    @Test
    fun `UpdatePerspectiveCorner updates corner coordinates`() {
        viewModel.onAction(TargetAnalysisUiAction.StartPerspectiveEdit(1000f, 1000f, 1000, 1000))
        val newTL = Offset(150f, 150f)
        viewModel.onAction(TargetAnalysisUiAction.UpdatePerspectiveCorner(0, newTL))

        val state = getSuccessState()
        assertEquals(newTL, state.perspectiveQuad?.topLeft)
        assertTrue(state.isQuadValid)
    }

    @Test
    fun `DiscardPerspective exits perspective mode cleanly`() {
        viewModel.onAction(TargetAnalysisUiAction.StartPerspectiveEdit(1000f, 1000f, 1000, 1000))
        viewModel.onAction(TargetAnalysisUiAction.DiscardPerspective)

        val state = getSuccessState()
        assertFalse(state.isPerspectiveMode)
        assertNull(state.perspectiveQuad)
    }

    @Test
    fun `SetMode during perspective edit auto-discards perspective state`() {
        viewModel.onAction(TargetAnalysisUiAction.StartPerspectiveEdit(1000f, 1000f, 1000, 1000))
        assertTrue(getSuccessState().isPerspectiveMode)

        viewModel.onAction(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS))
        val state = getSuccessState()
        assertFalse(state.isPerspectiveMode)
        assertNull(state.perspectiveQuad)
        assertEquals(AnalysisMode.MARK_IMPACTS, state.mode)
    }
}

