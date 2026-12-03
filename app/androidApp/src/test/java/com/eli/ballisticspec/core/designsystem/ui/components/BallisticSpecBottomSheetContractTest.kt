package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * C01 Contract Test: Verifies BallisticSpecBottomSheet maintains non-scrolling container,
 * supports caller Lazy and scrollable bodies without nested scroll crashes, propagates dismissal,
 * and accepts customizable window insets without double-inset crash.
 */
@OptIn(ExperimentalMaterial3Api::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h1000dp-mdpi")
class BallisticSpecBottomSheetContractTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun lazyBodyInsideSheetComposesBoundedAndCanScrollToLastItem() {
        val visible = mutableStateOf(true)
        rule.setContent {
            MaterialTheme {
                if (visible.value) {
                    BallisticSpecBottomSheet(
                        onDismissRequest = { visible.value = false },
                        title = "Lazy Sheet"
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                        ) {
                            items(40) { index ->
                                Text(text = "Item $index", modifier = Modifier.padding(8.dp))
                            }
                        }
                    }
                }
            }
        }

        rule.onNodeWithText("Item 0").assertIsDisplayed()
        rule.onNode(hasScrollToIndexAction()).performScrollToIndex(39)
        rule.onNodeWithText("Item 39").assertIsDisplayed()
    }

    @Test
    fun callerScrollBodyComposesBoundedAndLastActionReachable() {
        var actionClicked = false
        rule.setContent {
            MaterialTheme {
                BallisticSpecBottomSheet(
                    onDismissRequest = {},
                    title = "Scrollable Sheet"
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        repeat(20) {
                            Text("Section $it", modifier = Modifier.padding(8.dp))
                        }
                        BallisticSpecButton(
                            onClick = { actionClicked = true },
                            text = "Save Action"
                        )
                    }
                }
            }
        }

        rule.onNodeWithText("Save Action").performScrollTo().performClick()
        rule.runOnIdle { assertTrue(actionClicked) }
    }

    @Test
    fun dismissCallbackFiresOnCloseIconClick() {
        var dismissed = false
        rule.setContent {
            MaterialTheme {
                BallisticSpecBottomSheet(
                    onDismissRequest = { dismissed = true },
                    title = "Dismissible Sheet"
                ) {
                    Text("Body content")
                }
            }
        }

        rule.onNodeWithContentDescription("Close sheet").performClick()
        rule.runOnIdle { assertTrue(dismissed) }
    }

    @Test
    fun explicitImeAndWindowInsetsApplyWithoutDoubleInsetOrCrash() {
        rule.setContent {
            MaterialTheme {
                BallisticSpecBottomSheet(
                    onDismissRequest = {},
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = "Zero Inset Sheet"
                ) {
                    Text("Zero insets body")
                }
            }
        }

        rule.onNodeWithText("Zero insets body").assertIsDisplayed()
    }

    @Test
    fun sheetContentInlineRendersWithDragHandleAndTrailingAction() {
        var trailingClicked = false
        rule.setContent {
            MaterialTheme {
                BallisticSpecBottomSheetContent(
                    title = "Inline Content Sheet",
                    showDragHandle = true,
                    trailingAction = {
                        BallisticSpecButton(
                            onClick = { trailingClicked = true },
                            text = "Trailing"
                        )
                    }
                ) {
                    Text("Inline body")
                }
            }
        }

        rule.onNodeWithText("Inline Content Sheet").assertIsDisplayed()
        rule.onNodeWithText("Trailing").performClick()
        rule.runOnIdle { assertTrue(trailingClicked) }
    }
}
