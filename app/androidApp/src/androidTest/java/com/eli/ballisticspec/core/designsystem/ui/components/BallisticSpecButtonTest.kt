package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BallisticSpecButtonTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun button_displaysText_and_handlesClick() {
        var clicked = false
        composeTestRule.setContent {
            BallisticSpecButton(
                text = "Test Button",
                onClick = { clicked = true }
            )
        }

        composeTestRule.onNodeWithText("Test Button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Test Button").performClick()
        assertTrue(clicked)
    }
}


