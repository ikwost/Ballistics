package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class BallisticSpecSliderTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun slider_displaysLabelAndValue() {
        composeTestRule.setContent {
            BallisticSpecSlider(
                value = 50f,
                onValueChange = {},
                label = "Test Slider",
                unit = "m"
            )
        }

        composeTestRule.onNodeWithText("Test Slider").assertIsDisplayed()
        composeTestRule.onNodeWithText("50.0").assertIsDisplayed()
        composeTestRule.onNodeWithText(" m").assertIsDisplayed()
    }
}


