package com.eli.ballisticspec.ui.sniper

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.feature.sniper.ui.components.*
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
class ReticleStageOverlayWithdrawalTest {
    @get:Rule val rule = createComposeRule()
    private fun nominal() = SniperBallisticsSolver.solve(DragModel.G1, .5f, 168f, 800f, 0f, 1.5f,
        ZeroConditions(100f), AtmosphericConditions.standardSeaLevel(), SniperTargetInput(500f), WindBracket())
    private fun compare(unit: AngularCorrectionUnit, active: Boolean, hasSolution: Boolean = true) {
        rule.mainClock.autoAdvance = false
        val stages = mutableStateOf(emptyList<StageTarget>())
        val reticle = ReticleDefinition("r", "r", ReticleType.MIL_DOT, unit = unit,
            elements = listOf(ReticleElement.Line(-2f, 0f, 2f, 0f)))
        val solution = if (hasSolution) nominal() else null
        rule.setContent { MaterialTheme {
            ReticleCanvasView(reticle, solution, Modifier.size(300.dp), targetDistanceMeters = 500f,
                stageTargets = stages.value, activeStageTargetId = if (active) "s" else null)
        } }
        rule.mainClock.advanceTimeByFrame()
        val before = rule.onRoot().captureToImage().toPixelMap()
        rule.runOnIdle { stages.value = listOf(StageTarget("s", "UNSUPPORTED_STAGE_NAME", 300f)) }
        rule.mainClock.advanceTimeByFrame()
        val after = rule.onRoot().captureToImage().toPixelMap()
        assertEquals(before.width, after.width); assertEquals(before.height, after.height)
        var nonuniform = false
        for (y in 0 until before.height) for (x in 0 until before.width) {
            nonuniform = nonuniform || before[x,y] != before[0,0]
            assertEquals("stage pixel ($x,$y) $unit active=$active solution=$hasSolution", before[x,y], after[x,y])
        }
        assertTrue("Capture must contain actual reticle content", nonuniform)
    }
    @Test fun milActiveDoesNotPaintSurrogateRingOrName() = compare(AngularCorrectionUnit.MIL, true)
    @Test fun moaActiveDoesNotPaintSurrogateRingOrName() = compare(AngularCorrectionUnit.MOA, true)
    @Test fun milInactiveDoesNotPaintSurrogateName() = compare(AngularCorrectionUnit.MIL, false)
    @Test fun moaInactiveDoesNotPaintSurrogateName() = compare(AngularCorrectionUnit.MOA, false)
    @Test fun nullSolutionStageBoundary() = compare(AngularCorrectionUnit.MIL, true, false)
    @Test fun stageSwitchAndIndependentRangeCardCallbacksRemain() {
        var stage = ""
        var card = ""
        var deleted = ""
        rule.setContent { MaterialTheme { Column {
            StickyTacticalHudHeader(listOf(StageTarget("s", "Stage alpha", 300f)), null, 90, false,
                { stage = it }, {}, {})
            MultiTargetRangeCardView(listOf(RangeCardTarget("c", "Card beta", 700f, solution = nominal())),
                null, true, { card = it }, { deleted = it }, { _,_,_ -> })
        } } }
        rule.onNodeWithText("Stage alpha").performClick()
        rule.onNodeWithText("Card beta").performClick()
        assertEquals("s", stage); assertEquals("c", card)
        rule.onNodeWithContentDescription("Delete target").performClick()
        assertEquals("c", deleted)
    }
}
