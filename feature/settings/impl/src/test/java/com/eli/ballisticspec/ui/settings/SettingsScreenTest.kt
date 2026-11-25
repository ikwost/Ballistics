package com.eli.ballisticspec.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.ui.mapper.titleRes
import org.junit.Assert.assertEquals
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
    fun `settings screen displays top app bar title and all five reorganized sections`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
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

        composeTestRule.onNodeWithText(context.getString(R.string.settings_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_category_appearance))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_category_navigation))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_category_units))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_category_canvas))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_category_system))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.settings_reset_desc))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `keep screen on switch defaults off and toggles on and off`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val actions = mutableListOf<SettingsUiAction>()
        val keepScreenOnLabel = context.getString(R.string.keep_screen_on_label)
        val keepScreenOn = mutableStateOf(false)

        composeTestRule.setContent {
            SettingsStateContent(
                uiState = SettingsUiState.Success(
                    userSettings = UserSettings(keepScreenOn = keepScreenOn.value)
                ),
                onAction = { action ->
                    actions.add(action)
                    if (action is SettingsUiAction.ToggleKeepScreenOn) {
                        keepScreenOn.value = action.enabled
                    }
                },
                onNavigateBack = {}
            )
        }

        composeTestRule.onNodeWithText(keepScreenOnLabel)
            .performScrollTo()
            .assertIsOff()
            .performClick()

        assertEquals(listOf(SettingsUiAction.ToggleKeepScreenOn(true)), actions)

        actions.clear()
        composeTestRule.onNodeWithText(keepScreenOnLabel)
            .performScrollTo()
            .assertIsOn()
            .performClick()

        assertEquals(listOf(SettingsUiAction.ToggleKeepScreenOn(false)), actions)
    }

    @Test
    fun `main launch screen row opens picker and lists all seven features`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val actions = mutableListOf<SettingsUiAction>()
        val dialogState = mutableStateOf<SettingsDialogState>(SettingsDialogState.None)

        composeTestRule.setContent {
            SettingsStateContent(
                uiState = SettingsUiState.Success(
                    userSettings = UserSettings(startScreen = AppStartScreen.TARGET_ANALYSIS),
                    dialogState = dialogState.value
                ),
                onAction = { action ->
                    actions.add(action)
                    if (action == SettingsUiAction.ShowStartScreenPicker) {
                        dialogState.value = SettingsDialogState.StartScreenPicker
                    }
                },
                onNavigateBack = {}
            )
        }

        composeTestRule.onNodeWithText(context.getString(R.string.start_screen_label))
            .performScrollTo()
            .performClick()

        assertEquals(listOf(SettingsUiAction.ShowStartScreenPicker), actions)

        actions.clear()
        composeTestRule.onNodeWithText(context.getString(R.string.start_screen_picker_subtitle))
            .assertIsDisplayed()

        val pickerList = composeTestRule.onNode(hasScrollToIndexAction())
        AppStartScreen.entries.forEachIndexed { index, screen ->
            val label = context.getString(screen.titleRes)
            pickerList.performScrollToIndex(index)
            val matching = composeTestRule.onAllNodesWithText(label)
            val lastIdx = matching.fetchSemanticsNodes().lastIndex
            matching[lastIdx]
                .assertIsDisplayed()
                .performClick()
        }

        val selected = actions.filterIsInstance<SettingsUiAction.SelectStartScreen>().map { it.startScreen }
        assertEquals(AppStartScreen.entries, selected)
    }

    @Test
    fun `expandable units and canvas subgroups reveal hidden controls on click`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            SettingsStateContent(
                uiState = SettingsUiState.Success(userSettings = UserSettings()),
                onAction = {},
                onNavigateBack = {}
            )
        }

        composeTestRule.onNodeWithText(context.getString(R.string.settings_units_advanced_label))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.unit_bullet_weight))
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule.onNodeWithText(context.getString(R.string.settings_canvas_markers_label))
            .performScrollTo()
            .performClick()
        composeTestRule.onNodeWithText(context.getString(R.string.calibration_dot_style_title))
            .performScrollTo()
            .assertIsDisplayed()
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

        composeTestRule.onNodeWithText("Reset All Settings?").assertIsDisplayed()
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
