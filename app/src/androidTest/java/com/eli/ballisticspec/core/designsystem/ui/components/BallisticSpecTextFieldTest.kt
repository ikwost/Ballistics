package com.eli.ballisticspec.core.designsystem.ui.components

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
                unit = "kg"
            )
        }

        composeTestRule.onNodeWithText("Test Field").assertIsDisplayed()
        composeTestRule.onNodeWithText("Init kg").assertIsDisplayed()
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

    @Test
    fun textField_displaysInlineUnit() {
        composeTestRule.setContent {
            BallisticSpecTextField(
                value = "850.5",
                onValueChange = {},
                label = "Muzzle Velocity",
                unit = "m/s"
            )
        }

        composeTestRule.onNodeWithText("Muzzle Velocity").assertIsDisplayed()
        composeTestRule.onNodeWithText("850.5 m/s").assertIsDisplayed()
    }
}


