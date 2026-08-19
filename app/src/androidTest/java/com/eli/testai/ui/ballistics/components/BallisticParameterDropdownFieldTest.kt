package com.eli.testai.ui.ballistics.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BallisticParameterDropdownFieldTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun parameterDropdownField_displaysLabelAndValue() {
        composeTestRule.setContent {
            BallisticParameterDropdownField(
                label = "Test Label",
                valueText = "Test Value",
                options = listOf("Option 1", "Option 2"),
                optionLabel = { it },
                onOptionSelected = {}
            )
        }

        composeTestRule.onNodeWithText("Test Label").assertIsDisplayed()
        composeTestRule.onNodeWithText("Test Value").assertIsDisplayed()
    }

    @Test
    fun parameterDropdownField_clicksOpenBottomSheet() {
        var clicked = false
        composeTestRule.setContent {
            BallisticParameterDropdownField(
                label = "Test Label",
                valueText = "Test Value",
                options = listOf("Option 1", "Option 2"),
                optionLabel = { it },
                onOptionSelected = { clicked = true },
                selectedItem = "Option 1"
            )
        }

        // The Box covering the text field is clickable
        composeTestRule.onNodeWithText("Test Value").performClick()
        
        // Assert bottom sheet opens by checking for the options
        composeTestRule.onAllNodesWithText("Option 2").onFirst().assertIsDisplayed()
        
        // Select an option
        composeTestRule.onAllNodesWithText("Option 2").onFirst().performClick()
        assertTrue(clicked)
    }
}



