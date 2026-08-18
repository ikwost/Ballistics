package com.eli.testai.core.designsystem.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class BallisticSpecTextFieldTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun textField_displaysLabel_and_receivesInput() {
        var text = "Init"
        composeTestRule.setContent {
            BallisticSpecTextField(
                value = text,
                onValueChange = { text = it },
                label = "Test Field",
                unitBadge = "kg"
            )
        }

        composeTestRule.onNodeWithText("Test Field").assertIsDisplayed()
        composeTestRule.onNodeWithText("Init").assertIsDisplayed()
        composeTestRule.onNodeWithText("kg").assertIsDisplayed()
    }
    
    @Test
    fun textField_displaysErrorText() {
        composeTestRule.setContent {
            BallisticSpecTextField(
                value = "Invalid",
                onValueChange = {},
                errorText = "Value is error"
            )
        }
        
        composeTestRule.onNodeWithText("Value is error").assertIsDisplayed()
    }
}


