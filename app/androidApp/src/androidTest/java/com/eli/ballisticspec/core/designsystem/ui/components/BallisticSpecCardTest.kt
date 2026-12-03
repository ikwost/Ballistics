package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BallisticSpecCardTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun card_displaysContent_and_handlesClick() {
        var clicked = false
        composeTestRule.setContent {
            BallisticSpecCard(onClick = { clicked = true }) {
                Text("Card Content")
            }
        }

        composeTestRule.onNodeWithText("Card Content").assertIsDisplayed()
        composeTestRule.onNodeWithText("Card Content").performClick()
        assertTrue(clicked)
    }
    
    @Test
    fun statCard_displaysLabelAndValue() {
        composeTestRule.setContent {
            BallisticSpecStatCard(
                label = "Muzzle Velocity",
                value = "850.0",
                unit = "m/s"
            )
        }
        
        composeTestRule.onNodeWithText("Muzzle Velocity").assertIsDisplayed()
        composeTestRule.onNodeWithText("850.0").assertIsDisplayed()
        composeTestRule.onNodeWithText("m/s").assertIsDisplayed()
    }
}


