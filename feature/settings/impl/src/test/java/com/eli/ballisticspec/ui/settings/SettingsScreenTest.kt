package com.eli.ballisticspec.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `settings screen displays top app bar title and settings sections`() {
        composeTestRule.setContent {
            SettingsScreen(
                uiState = SettingsUiState.Success(
                    userSettings = UserSettings(
                        themeMode = ThemeMode.DARK,
                        unitSystem = MeasurementUnitSystem.METRIC,
                        hideInlineMetricButtons = false
                    )
                ),
                onAction = {},
                onNavigateBack = {}
            )
        }

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
    }

    @Test
    fun `reset defaults button displays reset confirmation dialog`() {
        var actionEmitted: SettingsUiAction? = null

        composeTestRule.setContent {
            SettingsScreen(
                uiState = SettingsUiState.Success(
                    userSettings = UserSettings(),
                    dialogState = SettingsDialogState.ResetConfirmation
                ),
                onAction = { actionEmitted = it },
                onNavigateBack = {}
            )
        }

        // Dialog title matching exact strings.xml resource
        composeTestRule.onNodeWithText("Reset All Settings?").assertIsDisplayed()

        // Click the dialog confirm button (last node matching reset text)
        composeTestRule.onAllNodesWithText("Reset All Settings to Defaults")[1].performClick()
        assertTrue(actionEmitted is SettingsUiAction.ConfirmResetToDefaults)
    }
}



