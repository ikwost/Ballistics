package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BallisticSpecDialogTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dialog_displaysTitleAndMessage_and_handlesActions() {
        var confirmed = false
        var dismissed = false
        composeTestRule.setContent {
            BallisticSpecDialog(
                title = "Test Dialog",
                message = "Test Message",
                confirmText = "Confirm",
                dismissText = "Dismiss",
                onConfirm = { confirmed = true },
                onDismiss = { dismissed = true },
                onDismissRequest = {}
            )
        }

        composeTestRule.onNodeWithText("Test Dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Test Message").assertIsDisplayed()
        
        composeTestRule.onNodeWithText("Confirm").performClick()
        assertTrue(confirmed)
        
        composeTestRule.onNodeWithText("Dismiss").performClick()
        assertTrue(dismissed)
    }
}


