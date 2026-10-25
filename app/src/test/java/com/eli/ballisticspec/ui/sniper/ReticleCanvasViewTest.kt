package com.eli.ballisticspec.ui.sniper

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import com.eli.ballisticspec.feature.sniper.ui.components.ReticleCanvasView
import com.eli.ballisticspec.feature.sniper.ui.components.ReticleScopeOrCardContent
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReticleCanvasViewTest {
    @get:Rule val rule = createComposeRule()
    private fun reticle(unit: AngularCorrectionUnit) = ReticleDefinition("test", "test", ReticleType.MIL_DOT,
        unit = unit, elements = listOf(ReticleElement.Line(-2f, 0f, 2f, 0f)))
    private fun solution() = SniperBallisticsSolver.solve(
        dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
        calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f, totalSightHeightInches = 1.5f,
        zeroConditions = ZeroConditions(100f), currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
        targetInput = SniperTargetInput(distanceMeters = 500f), windBracket = WindBracket())
    private fun flagDoesNotChangeActualCanvas(unit: AngularCorrectionUnit, withSolution: Boolean) {
        rule.mainClock.autoAdvance = false
        val flag = mutableStateOf(false)
        val nominal = if (withSolution) solution() else null
        rule.setContent { MaterialTheme {
            ReticleCanvasView(reticle(unit), nominal, modifier = Modifier.size(300.dp),
                isSubtensionRangeMode = flag.value)
        } }
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        val before = rule.onRoot().captureToImage().toPixelMap()
        rule.runOnIdle { flag.value = true }
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        val after = rule.onRoot().captureToImage().toPixelMap()
        assertEquals(before.width, after.width); assertEquals(before.height, after.height)
        var distinct = false
        for (y in 0 until before.height) for (x in 0 until before.width) {
            if (before[x, y] != before[0, 0]) distinct = true
            assertEquals("native canvas pixel ($x,$y), unit=$unit solution=$withSolution", before[x,y], after[x,y])
        }
        assertTrue("Native screenshot must contain rendered content", distinct)
    }
    @Test fun milNullSolutionFlagDoesNotDrawFabricatedRanges() = flagDoesNotChangeActualCanvas(AngularCorrectionUnit.MIL, false)
    @Test fun milSolutionFlagDoesNotDrawFabricatedRanges() = flagDoesNotChangeActualCanvas(AngularCorrectionUnit.MIL, true)
    @Test fun moaNullSolutionFlagDoesNotDrawFabricatedRanges() = flagDoesNotChangeActualCanvas(AngularCorrectionUnit.MOA, false)
    @Test fun moaSolutionFlagDoesNotDrawFabricatedRanges() = flagDoesNotChangeActualCanvas(AngularCorrectionUnit.MOA, true)
    @Test fun unsupportedSubtensionControlIsAbsent() {
        rule.setContent { MaterialTheme {
            ReticleScopeOrCardContent(SniperUiState(selectedReticle = reticle(AngularCorrectionUnit.MIL)),
                true, {}, {}, Modifier.size(400.dp))
        } }
        rule.onNodeWithText("Subtension").assertDoesNotExist()
    }
}
