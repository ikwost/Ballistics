package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.feature.sniper.ui.components.MultiTargetRangeCardView
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Characterizes direct public props, independently of already guarded VM ingress. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperRangeCardInclinePresentationTest {
    @get:Rule val rule = createComposeRule()

    private fun showIncline(angle: Float, expectedBadge: String?) {
        rule.mainClock.autoAdvance = false
        var density = Float.NaN
        rule.setContent {
            val scale = LocalDensity.current.density
            SideEffect { density = scale }
            MaterialTheme {
                MultiTargetRangeCardView(
                    targets = listOf(RangeCardTarget("incline-card", "Incline fixture", 400f, lookAngleDegrees = angle)),
                    activeTargetId = null,
                    isMetric = true,
                    onSelectTarget = {},
                    onDeleteTarget = {},
                    onAddTarget = { _, _, _ -> }
                )
            }
        }
        rule.mainClock.advanceTimeByFrame()
        val root = rule.onRoot().fetchSemanticsNode().boundsInRoot
        println("INCLINE_PRESENTATION_LAYOUT angle=$angle root=$root density=$density")
        assertTrue(density.isFinite() && density > 0f)
        assertTrue(root.width.isFinite() && root.height.isFinite() && root.width > 0f && root.height > 0f)
        assertEquals("measured configured 400dp width", 400f, root.width / density, 1f)
        rule.onNodeWithText("Incline fixture", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("400m", useUnmergedTree = true).assertIsDisplayed()

        val badges = rule.onAllNodes(hasText("\u00B0", substring = true), useUnmergedTree = true)
        if (expectedBadge == null) {
            badges.assertCountEquals(0)
        } else {
            badges.assertCountEquals(1)
            val badge = rule.onNodeWithText(expectedBadge, useUnmergedTree = true).assertIsDisplayed()
            val bounds = badge.fetchSemanticsNode().boundsInRoot
            println("INCLINE_PRESENTATION_BADGE text=$expectedBadge bounds=$bounds")
            assertTrue(bounds.left.isFinite() && bounds.top.isFinite() && bounds.right.isFinite() && bounds.bottom.isFinite())
            assertTrue(bounds.width > 0f && bounds.height > 0f)
        }
    }

    @Test fun nanDirectPropDisplaysZeroDegreeBadge() = showIncline(Float.NaN, "(0\u00B0)")
    @Test fun positiveInfinityDirectPropDisplaysIntMaxDegreeBadge() = showIncline(Float.POSITIVE_INFINITY, "(2147483647\u00B0)")
    @Test fun negativeInfinityDirectPropDisplaysIntMinDegreeBadge() = showIncline(Float.NEGATIVE_INFINITY, "(-2147483648\u00B0)")
    @Test fun finiteZeroDirectPropHasNoInclineBadge() = showIncline(0f, null)
    @Test fun positiveFractionDirectPropTruncatesTowardZero() = showIncline(12.75f, "(12\u00B0)")
    @Test fun negativeFractionDirectPropTruncatesTowardZero() = showIncline(-12.75f, "(-12\u00B0)")
}
