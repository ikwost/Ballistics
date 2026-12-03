package com.eli.ballisticspec.ui.sniper

import android.view.View
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import com.eli.ballisticspec.feature.sniper.ui.components.EngagementRangeCard
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h900dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperMillingDisplayTest {
    @get:Rule val rule = createComposeRule()
    private val actions = mutableListOf<SniperUiAction>()
    private fun card(meters: Float, yards: Int, expected: String, metric: Boolean = true) {
        rule.setContent { EngagementRangeCard(meters, 0, yards, if(metric) "m" else "yd", metric, {}, {}, {}) }
        rule.onNodeWithText(expected).assertExists()
    }
    private fun hud(
        meters: Float,
        expectedPrimary: String,
        expectedUnit: String,
        expectedSecondary: String,
        metric: Boolean = true
    ) {
        val state = SniperUiState(isMetric = metric)
        rule.setContent { SniperHudScreen(state.copy(targetInput = state.targetInput.copy(distanceMeters = meters)), actions::add, {}) }
        rule.onNodeWithText(expectedPrimary, useUnmergedTree = true).assertExists()
        rule.onNodeWithText(" $expectedUnit", useUnmergedTree = true).assertExists()
        rule.onNodeWithText(expectedSecondary, useUnmergedTree = true).assertExists()
        if (!meters.isFinite() || meters >= 2e9f) {
            rule.onAllNodesWithText("0", useUnmergedTree = true).assertCountEquals(0)
        }
        assertTrue(actions.isEmpty())
    }
    @Test fun cardOrdinaryMetersRetainTruncation() = card(500.75f, 548, "500 m (548 yd)")
    @Test fun cardOrdinaryImperialRetainsSuppliedYards() = card(500.75f, 548, "548 yd (500 m)", false)
    @Test fun cardZeroRetainsExistingCanonicalStateFormatting() = card(0f, 0, "0 m (0 yd)")
    @Test fun cardNegativeFiniteRetainsExistingCanonicalStateFormatting() = card(-12.75f, -14, "-12 m (-14 yd)")
    @Test fun cardNanUsesUnavailableHeader() = card(Float.NaN, 0, "— m (— yd)")
    @Test fun cardPositiveInfinityUsesUnavailableHeader() = card(Float.POSITIVE_INFINITY, 0, "— m (— yd)")
    @Test fun cardNegativeInfinityUsesUnavailableHeader() = card(Float.NEGATIVE_INFINITY, 0, "— m (— yd)")
    @Test fun cardAboveIntDoesNotShowSaturatedOrSentinelIntegers() = card(3e9f, 0, "3.000e+09 m (3.281e+09 yd)")
    @Test fun cardIntSafeMetersWithUnsafeYardsDoesNotShowTransitZero() = card(2e9f, 0, "2000000000 m (2.187e+09 yd)")
    @Test fun cardBelowIntDoesNotShowSaturatedOrSentinelIntegers() = card(-3e9f, 0, "-3.000e+09 m (-3.281e+09 yd)")
    @Test fun cardYardFloatOverflowStillDisplaysFinitePromotedValue() = card(3.2e38f, 0, "3.200e+38 m (3.500e+38 yd)")
    @Test fun hudPortraitNanDoesNotCrashOrFabricateRange() = hud(Float.NaN, "—", "m", "— yd")
    @Test fun hudPortraitInfinityDoesNotFabricateRange() = hud(Float.POSITIVE_INFINITY, "—", "m", "— yd")
    @Test fun hudPortraitLargeDoesNotShowTransitSentinel() = hud(3e9f, "3.000e+09", "m", "3.281e+09 yd")
    @Test fun hudIntSafeMetersWithUnsafeYardsDoesNotShowTransitZero() = hud(2e9f, "2000000000", "m", "2.187e+09 yd")
    @Test @Config(sdk = [34], qualifiers = "w900dp-h600dp")
    fun hudLandscapeLargeDoesNotShowTransitSentinel() = hud(3e9f, "3.000e+09", "m", "3.281e+09 yd")
    @Test @Config(sdk = [34], qualifiers = "w900dp-h600dp")
    fun hudLandscapeNanDoesNotCrashOrFabricateRange() = hud(Float.NaN, "—", "m", "— yd")
    @Test fun hudOrdinaryYardsRetainsExistingConverter() = hud(500.75f, "548", "yd", "501 m", false)
    @Test fun hudMillingAppliesCanonicalMetersAndDismissAction() {
        rule.mainClock.autoAdvance = false
        var hostView: View? = null
        rule.setContent {
            val view = LocalView.current
            SideEffect { hostView = view }
            SniperHudScreen(SniperUiState(showMillingDialog = true, isMetric = true), actions::add, {})
        }
        rule.pumpDialogFrames(hostView)
        rule.onNode(hasScrollToIndexAction() and hasAnyAncestor(isDialog())).performScrollToIndex(6)
        rule.pumpDialogFrames(hostView)
        rule.onNodeWithText("Custom").performScrollTo().performClick()
        rule.pumpDialogFrames(hostView)
        rule.onNode(hasSetTextAction()).setDialogText(rule, "50", hostView)
        rule.onNode(SemanticsMatcher("milling slider") {
            it.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)?.range?.start == .2f
        }).performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        rule.pumpDialogFrames(hostView)
        rule.onNodeWithText("Engage Range").performClick()
        rule.pumpDialogFrames(hostView)
        assertEquals(listOf(SniperUiAction.UpdateDistance(500f), SniperUiAction.SetMillingDialogVisible(false)), actions)
    }
    @Test fun cardDirectInputCallbacksRetainBothHeaderAndIcon() {
        var opens = 0
        rule.setContent { EngagementRangeCard(500f, 500, 547, "m", true, {}, {}, { opens++ }) }
        rule.onNodeWithText("500 m (547 yd)").performClick()
        rule.onNodeWithContentDescription("Direct Keypad Input").performClick(); rule.waitForIdle()
        assertEquals(2, opens)
    }
    @Test fun invalidSliderPresentationRetainsCanonicalStateAndRecoversWithoutEmission() {
        val canonical = mutableStateOf(Float.NaN)
        val emitted = mutableListOf<Float>()
        rule.setContent { EngagementRangeCard(canonical.value, 0, 547, "m", true, { emitted.add(it) }, {}, {}) }
        rule.onNodeWithText("— m (— yd)").assertExists()
        rule.runOnIdle { assertTrue(canonical.value.isNaN()); assertTrue(emitted.isEmpty()) }
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).assert(
            SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo,
                androidx.compose.ui.semantics.ProgressBarRangeInfo(25f, 25f..2000f)))
        rule.runOnIdle { canonical.value = 500f }
        rule.onNodeWithText("500 m (547 yd)").assertExists()
        rule.runOnIdle { assertEquals(500f.toRawBits(), canonical.value.toRawBits()); assertTrue(emitted.isEmpty()) }
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).performSemanticsAction(SemanticsActions.SetProgress) { it(650f) }
        rule.runOnIdle { assertEquals(listOf(650f), emitted); assertEquals(500f.toRawBits(), canonical.value.toRawBits()) }
    }
    @Test fun hudExistingPresetPublishesFiveHundredEightMetersAndDismisses() {
        rule.setContent { SniperHudScreen(SniperUiState(showMillingDialog = true, isMetric = true), actions::add, {}) }
        rule.onNodeWithText("508m (556 yd)").assertExists()
        rule.onNodeWithText("Engage Range").assertIsDisplayed().performClick(); rule.waitForIdle()
        assertEquals(listOf(SniperUiAction.UpdateDistance(508f), SniperUiAction.SetMillingDialogVisible(false)), actions)
    }
}
