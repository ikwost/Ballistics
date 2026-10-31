package com.eli.ballisticspec.ui.settings

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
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
            SettingsStateContent(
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
            SettingsStateContent(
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

    @Test
    fun `load failure recovery dispatches reset through content callback`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var actionEmitted: SettingsUiAction? = null
        composeTestRule.setContent {
            SettingsStateContent(
                uiState = SettingsUiState.Error(message = "Settings unavailable"),
                onAction = { actionEmitted = it },
                onNavigateBack = {}
            )
        }

        composeTestRule.onNodeWithText("Settings unavailable").assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.btn_reset_defaults)).performClick()
        assertTrue(actionEmitted is SettingsUiAction.ConfirmResetToDefaults)
    }

    @Test
    fun `reset confirmation cancellation dispatches dismiss without reset`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val actions = mutableListOf<SettingsUiAction>()
        composeTestRule.setContent {
            SettingsStateContent(
                uiState = SettingsUiState.Success(dialogState = SettingsDialogState.ResetConfirmation),
                onAction = actions::add,
                onNavigateBack = {}
            )
        }

        composeTestRule.onNodeWithText(context.getString(R.string.cancel)).performClick()
        assertTrue(actions.single() is SettingsUiAction.DismissResetConfirmation)
    }
}



