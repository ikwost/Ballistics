package com.eli.ballisticspec.ui.sniper

import android.view.View
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import com.eli.ballisticspec.feature.sniper.ui.components.TargetMillingDialog
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w800dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetMillingBoundaryTest {
    @get:Rule val rule = createComposeRule()
    private val applied = mutableListOf<Float>()
    private var dismissed = 0
    private var hostView: View? = null

    private fun start(metric: Boolean = true) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val view = LocalView.current
            SideEffect { hostView = view }
            TargetMillingDialog(onDismissRequest = { dismissed++ }, onApplyRange = { applied.add(it) }, isMetricPreferred = metric,
                modifier = Modifier.height(720.dp).testTag("w11-fixed-dialog"))
        }
        rule.pumpDialogFrames(hostView)
    }
    private fun edit(height: String, angle: Float = 1f, moa: Boolean = false) {
        rule.onNodeWithTag("w11-fixed-dialog").assertHeightIsEqualTo(720.dp)
        rule.onNode(hasScrollToIndexAction() and hasAnyAncestor(isDialog())).performScrollToIndex(6)
        rule.pumpDialogFrames(hostView)
        rule.onNodeWithText("Custom").performScrollTo().performClick()
        rule.pumpDialogFrames(hostView)
        rule.onNode(hasSetTextAction()).setDialogText(rule, height, hostView)
        if (moa) {
            rule.onNodeWithText("MOA").performScrollTo().performClick()
            rule.pumpDialogFrames(hostView)
        }
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(angle) }
        rule.pumpDialogFrames(hostView)
    }
    private fun confirm() { rule.onNodeWithText("Engage Range").assertIsDisplayed().performClick(); rule.pumpDialogFrames(hostView) }
    private fun rejects(height: String) {
        start(); edit(height)
        rule.onNodeWithText("—m (— yd)").assertExists()
        confirm(); assertTrue(applied.isEmpty()); assertEquals(1, dismissed)
    }
    @Test fun malformedCustomHeightDoesNotFabricateDefaultRange() = rejects("bad")
    @Test fun blankCustomHeightDoesNotFabricateDefaultRange() = rejects("")
    @Test fun nanCustomHeightDoesNotCrashOrEmit() = rejects("NaN")
    @Test fun positiveInfinityDoesNotEmit() = rejects("Infinity")
    @Test fun negativeInfinityDoesNotEmit() = rejects("-Infinity")
    @Test fun zeroHeightIsUnavailable() = rejects("0")
    @Test fun negativeHeightIsUnavailable() = rejects("-50")
    @Test fun finalFloatOverflowIsUnavailable() = rejects("1e100")
    @Test fun finalFloatZeroUnderflowIsUnavailable() = rejects("1e-100")
    @Test fun milReferenceUsesCanonicalMeters() {
        start(); edit("50"); rule.onNodeWithText("500m (547 yd)").assertExists(); confirm()
        assertEquals(500f, applied.single(), .001f); assertEquals(1, dismissed)
    }
    @Test fun moaReferenceRetainsDeclaredRoundedConstant() {
        start(); edit("50", moa = true); rule.onNodeWithText("1719m (1880 yd)").assertExists(); confirm()
        assertEquals(1718.875f, applied.single(), .001f); assertEquals(1, dismissed)
    }
    @Test fun actualSliderQuantizesMoaInsteadOfClaimingAnalyticAngle() {
        start(); edit("50", angle = 3.43775f, moa = true)
        rule.onNodeWithText("3.40 MOA").assertExists(); confirm()
        assertEquals(505.55147f, applied.single(), .001f)
    }
    @Test fun imperialReadoutRetainsDialogYardFactor() {
        start(metric = false); edit("50"); rule.onNodeWithText("547 yd (500 m)").assertExists(); confirm()
        assertEquals(500f, applied.single(), .001f)
    }
    @Test fun validMetersAboveIntRangeAreNotCapped() {
        start(); edit("3e8"); rule.onNodeWithText("3.000e+09m (3.281e+09 yd)").assertExists(); confirm()
        assertEquals(3e9f, applied.single(), 3e3f); assertEquals(1, dismissed)
    }
    @Test fun doubleIntermediateAllowsFiniteFinalFloat() {
        start(); edit("3e37", angle = 10f)
        rule.onNodeWithText("3.000e+37m (3.281e+37 yd)").assertExists(); confirm()
        assertEquals(3e37f, applied.single(), 3e31f); assertEquals(1, dismissed)
    }
    @Test fun overflowingFloatNumeratorStillAppliesRepresentableFinalMeters() {
        start(); edit("3e38", angle = 10f); confirm()
        assertEquals(3e38f, applied.single(), 3e32f); assertEquals(1, dismissed)
    }
    @Test fun invalidDraftRecoversWithoutReopening() {
        start(); edit("bad"); rule.onNodeWithText("—m (— yd)").assertExists()
        rule.onNode(hasSetTextAction()).setDialogText(rule, "50", hostView)
        rule.onNodeWithText("500m (547 yd)").assertExists(); confirm()
        assertEquals(500f, applied.single(), .001f); assertEquals(1, dismissed)
    }
    @Test fun exactlyTenMetersDismissesWithoutApplying() {
        start(); edit("1"); rule.onNodeWithText("10m (11 yd)").assertExists(); confirm()
        assertTrue(applied.isEmpty()); assertEquals(1, dismissed)
    }
    @Test fun greaterThanTenMetersAppliesAndDismisses() {
        start(); edit("1.1"); confirm(); assertEquals(11f, applied.single(), .001f); assertEquals(1, dismissed)
    }
    @Test fun defaultPresetAndAngleRemainCompatible() {
        start(); rule.onNodeWithText("508m (556 yd)").assertExists(); confirm()
        assertEquals(508f, applied.single(), .001f); assertEquals(1, dismissed)
    }
    @Test fun cancelDismissesWithoutApplying() {
        start(); rule.onNodeWithText("Cancel").performClick(); rule.pumpDialogFrames(hostView)
        assertTrue(applied.isEmpty()); assertEquals(1, dismissed)
    }
}
