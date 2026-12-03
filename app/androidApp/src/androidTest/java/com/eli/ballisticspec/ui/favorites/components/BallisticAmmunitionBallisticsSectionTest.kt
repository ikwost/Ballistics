package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class BallisticAmmunitionBallisticsSectionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun ammunitionBallisticsSection_displaysFieldsAndHandlesInput() {
        var bulletGrain = "62"
        var ballisticCoefficient = "0.304"
        var velocityValue = "930"
        
        var bulletGrainChanged = false

        composeTestRule.setContent {
            BallisticAmmunitionBallisticsSection(
                selectedAmmoPreset = null,
                onAmmoPresetSelected = {},
                bulletGrain = bulletGrain,
                onBulletGrainChange = { bulletGrainChanged = true },
                ballisticCoefficient = ballisticCoefficient,
                onBallisticCoefficientChange = {},
                velocityValue = velocityValue,
                onVelocityValueChange = {},
                isVelocityMps = true
            )
        }

        // Check if the values are displayed in the text fields
        composeTestRule.onNodeWithText("62").assertIsDisplayed()
        composeTestRule.onNodeWithText("0.304").assertIsDisplayed()
        composeTestRule.onNodeWithText("930").assertIsDisplayed()

        // Perform text input on the bullet grain field
        composeTestRule.onNodeWithText("62").performTextInput("5")
        
        assertTrue(bulletGrainChanged)
    }
}
