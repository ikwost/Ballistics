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
class BallisticSpecNavigationRowTest {
    @get:Rule val rule = createComposeRule()

    @Test fun oneActionOwnerDispatchesPointerAndSemanticActivationOnceEach() {
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) {
                    BallisticSpecNavigationRow(title = "Appearance", value = "System", enabled = true,
                        onClick = { clicks++ }, modifier = Modifier.testTag("row"))
                }
            }
        }
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
        rule.onNodeWithTag("row").performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, clicks) }
        rule.onNodeWithTag("row").performClick()
        rule.runOnIdle { assertEquals(2, clicks) }
        assertTrue(rule.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot.height >= 56f)
    }

    @Test fun disabledRowNeverDispatchesPointerOrSemanticAction() {
        var clicks = 0
        rule.setContent {
            MaterialTheme {
                BallisticSpecNavigationRow(title = "Appearance", enabled = false,
                    onClick = { clicks++ }, modifier = Modifier.testTag("row"))
            }
        }
        rule.onNodeWithTag("row").assertIsNotEnabled().performTouchInput { click() }
        rule.onNodeWithTag("row").performClick()
        rule.runOnIdle { assertEquals(0, clicks) }
    }

    @Test fun compactLongTextAndTrailingValueGrowAtTwoTimesFontsWithoutClipping() {
        val fontScale = mutableStateOf(1f)
        val title = "Benutzerdefinierte Darstellung der Bedienoberfläche"
        val supporting = "Einstellungen für große und kleine Anzeigeflächen"
        val value = "Systemeinstellung übernehmen"
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale.value)) {
                MaterialTheme {
                    Box(Modifier.width(320.dp)) {
                        BallisticSpecNavigationRow(title = title, supportingText = supporting,
                            value = value, enabled = true, onClick = {}, modifier = Modifier.testTag("row"))
                    }
                }
            }
        }
        val initialHeight = rule.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot.height
        rule.runOnIdle { fontScale.value = 2f }
        val bounds = rule.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        assertEquals(320f, bounds.width, 0f)
        assertTrue(bounds.height >= 56f && bounds.height > initialHeight)
        listOf(title, supporting, value).forEach { label ->
            val results = mutableListOf<TextLayoutResult>()
            val node = rule.onNodeWithText(label, useUnmergedTree = true)
            node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            assertEquals(1, results.size)
            assertFalse("Overflow for $label", results.single().hasVisualOverflow)
            val textBounds = node.fetchSemanticsNode().boundsInRoot
            assertTrue(textBounds.left >= bounds.left && textBounds.right <= bounds.right)
            assertTrue(textBounds.top >= bounds.top && textBounds.bottom <= bounds.bottom)
        }
        rule.onAllNodes(hasClickAction(), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test fun compactGermanLanguageAndValueStayReadableAndSeparateAtTwoTimesFonts() {
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                MaterialTheme {
                    Box(Modifier.width(320.dp)) {
                        BallisticSpecNavigationRow(
                            title = "Sprache", value = "English", enabled = true, onClick = {},
                            modifier = Modifier.testTag("row"),
                            leadingContent = { androidx.compose.material3.Icon(
                                com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons.Language,
                                contentDescription = null, modifier = Modifier.testTag("leading")) },
                            trailingContent = { androidx.compose.material3.Icon(
                                com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons.ArrowRight,
                                contentDescription = null, modifier = Modifier.testTag("trailing")) }
                        )
                    }
                }
            }
        }
        val row = rule.onNodeWithTag("row").fetchSemanticsNode().boundsInRoot
        val title = rule.onNodeWithText("Sprache", useUnmergedTree = true)
        val value = rule.onNodeWithText("English", useUnmergedTree = true)
        val results = mutableListOf<TextLayoutResult>()
        title.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        assertEquals(1, results.size)
        assertEquals("Short title must fit one line", 1, results.single().lineCount)
        assertFalse(results.single().isLineEllipsized(0))
        assertEquals("Sprache".length, results.single().getLineEnd(0))
        val titleBounds = title.fetchSemanticsNode().boundsInRoot
        val valueBounds = value.fetchSemanticsNode().boundsInRoot
        assertTrue(titleBounds.bottom <= valueBounds.top)
        listOf(titleBounds, valueBounds,
            rule.onNodeWithTag("leading", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot,
            rule.onNodeWithTag("trailing", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        ).forEach { b -> assertTrue(b.left >= row.left && b.right <= row.right && b.top >= row.top && b.bottom <= row.bottom) }
        val leading = rule.onNodeWithTag("leading", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val trailing = rule.onNodeWithTag("trailing", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assertTrue(leading.right <= titleBounds.left && leading.right <= valueBounds.left)
        assertTrue(trailing.left >= titleBounds.right && trailing.left >= valueBounds.right)
        val valueLayouts = mutableListOf<TextLayoutResult>()
        value.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(valueLayouts) }
        assertEquals(1, valueLayouts.size)
        val v = valueLayouts.single()
        assertFalse(v.isLineEllipsized(v.lineCount - 1))
        assertEquals("English".length, v.getLineEnd(v.lineCount - 1))
    }
}
