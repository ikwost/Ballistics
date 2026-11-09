package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h1600dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BallisticSpecMetricBadgeTest {
    @get:Rule val rule = createComposeRule()

    @Test fun signedDecimalUnitAndStatusHaveOneDisplayOnlyReadingOrder() {
        rule.setContent {
            MaterialTheme {
                BallisticSpecMetricBadge(text = "-7.9999", unit = "MIL", status = "Ready",
                    modifier = Modifier.testTag("metric"))
            }
        }
        val config = rule.onNodeWithTag("metric").fetchSemanticsNode().config
        assertEquals(listOf("-7.9999", "MIL", "Ready"), config[SemanticsProperties.Text].map { it.text })
        assertFalse(SemanticsProperties.Role in config)
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun callerFormattingIsNeverParsedOrNormalizedAndAbsentPartsStayAbsent() {
        rule.setContent {
            MaterialTheme {
                BallisticSpecMetricBadge(text = "+0007,9000", unit = "", status = null,
                    modifier = Modifier.testTag("metric"))
            }
        }
        assertEquals(listOf("+0007,9000"), rule.onNodeWithTag("metric")
            .fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text })
        rule.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test fun suppliedValueRendererKeepsOneValueAndIndependentUnitColor() {
        val valueColor = androidx.compose.ui.graphics.Color.Blue
        val unitColor = androidx.compose.ui.graphics.Color.Red
        rule.setContent {
            MaterialTheme {
                BallisticSpecMetricBadge(
                    text = "Unused fallback", unit = "MOA", color = valueColor,
                    unitColor = unitColor, modifier = Modifier.testTag("metric"),
                    valueContent = { style, color ->
                        androidx.compose.material3.Text("-7.9999", style = style, color = color)
                    }
                )
            }
        }
        assertEquals(listOf("-7.9999", "MOA"), rule.onNodeWithTag("metric")
            .fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text })
        listOf("-7.9999" to valueColor, "MOA" to unitColor).forEach { (text, expectedColor) ->
            val layouts = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(text, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(expectedColor, layouts.single().layoutInput.style.color)
        }
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun compactLongLocalizedLabelsWrapWithoutOverflowAtTwoTimesFonts() {
        val fontScale = mutableStateOf(1f)
        val labels = listOf("-7.9999", "milliradians of angular correction",
            "Bereit zur manuellen Einstellung der Korrektur")
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale.value)) {
                MaterialTheme {
                    Box(Modifier.width(320.dp)) {
                        BallisticSpecMetricBadge(text = labels[0], unit = labels[1], status = labels[2],
                            modifier = Modifier.testTag("metric"))
                    }
                }
            }
        }
        val ordinaryHeight = rule.onNodeWithTag("metric").fetchSemanticsNode().boundsInRoot.height
        rule.runOnIdle { fontScale.value = 2f }
        val bounds = rule.onNodeWithTag("metric").fetchSemanticsNode().boundsInRoot
        assertTrue(bounds.width <= 320f)
        assertTrue(bounds.height > ordinaryHeight)
        labels.forEach { label ->
            val results = mutableListOf<TextLayoutResult>()
            rule.onNodeWithText(label, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            assertEquals(1, results.size)
            val layout = results.single()
            println("METRIC_LAYOUT label=$label bounds=$bounds size=${layout.size} " +
                "constraints=${layout.layoutInput.constraints} lines=${layout.lineCount} " +
                "overflowWidth=${layout.didOverflowWidth} overflowHeight=${layout.didOverflowHeight} " +
                "paragraphWidth=${layout.multiParagraph.width} paragraphHeight=${layout.multiParagraph.height} " +
                "fontSize=${layout.layoutInput.style.fontSize} lineHeight=${layout.layoutInput.style.lineHeight} " +
                "fontScale=${layout.layoutInput.density.fontScale}")
            // Semantics may reconstruct the paragraph with wider constraints than its measured size.
            assertTrue("Empty geometry for $label", layout.size.width > 0 && layout.size.height > 0 && layout.lineCount > 0)
            assertTrue("Invalid paragraph height for $label", layout.multiParagraph.height.isFinite() &&
                layout.multiParagraph.height > 0f && layout.multiParagraph.height <= layout.size.height)
            assertFalse("Exceeded max lines for $label", layout.multiParagraph.didExceedMaxLines)
            for (line in 0 until layout.lineCount) {
                val left = layout.getLineLeft(line)
                val right = layout.getLineRight(line)
                assertTrue("Invalid line geometry for $label line $line", left.isFinite() && right.isFinite() && right > left)
                assertTrue("Line too wide for $label line $line", right - left <= layout.size.width)
                assertFalse("Ellipsized $label line $line", layout.isLineEllipsized(line))
            }
            assertEquals("Incomplete text for $label", label.length, layout.getLineEnd(layout.lineCount - 1))
            val textBounds = rule.onNodeWithText(label, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(textBounds.left >= bounds.left && textBounds.right <= bounds.right)
            assertTrue(textBounds.top >= bounds.top && textBounds.bottom <= bounds.bottom)
        }
    }
}
