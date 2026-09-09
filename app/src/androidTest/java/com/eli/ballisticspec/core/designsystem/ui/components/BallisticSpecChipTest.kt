package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BallisticSpecChipTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun chip_displaysLabel_and_handlesClick() {
        var clicked = false
        composeTestRule.setContent {
            BallisticSpecChip(
                label = "Test Chip",
                onClick = { clicked = true }
            )
        }

        composeTestRule.onNodeWithText("Test Chip").assertIsDisplayed()
        composeTestRule.onNodeWithText("Test Chip").performClick()
        assertTrue(clicked)
    }
}


