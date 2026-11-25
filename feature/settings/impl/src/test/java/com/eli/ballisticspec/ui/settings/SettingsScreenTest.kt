package com.eli.ballisticspec.ui.settings

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun `night vision mode exposes color selector only when selected and hides for other modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var settingsState by mutableStateOf(UserSettings(themeMode = ThemeMode.DARK))
        val dispatched = mutableListOf<SettingsUiAction>()

        composeTestRule.setContent {
            SettingsStateContent(
                uiState = SettingsUiState.Success(userSettings = settingsState),
                onAction = { action ->
                    dispatched.add(action)
                    when (action) {
                        is SettingsUiAction.SelectThemeMode -> {
                            settingsState = settingsState.copy(themeMode = action.themeMode)
                        }
                        is SettingsUiAction.SelectNightVisionColor -> {
                            settingsState = settingsState.copy(nightVisionColor = action.color)
                        }
                        else -> Unit
                    }
                },
                onNavigateBack = {}
            )
        }

        val nvLabel = context.getString(R.string.theme_night_vision)
        val nvColorTitle = context.getString(R.string.night_vision_color_title)

        composeTestRule.onNodeWithText(context.getString(R.string.theme_system)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.theme_light)).assertIsDisplayed()
        composeTestRule.onNodeWithText(context.getString(R.string.theme_dark)).assertIsDisplayed()
        composeTestRule.onNodeWithText(nvLabel).assertIsDisplayed()

        // Hidden while DARK is selected
        composeTestRule.onNodeWithText(nvColorTitle).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(nvColorTitle).assertDoesNotExist()
        val radioCountBeforeNightVision = composeTestRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        ).fetchSemanticsNodes().size

        // Select NIGHT_VISION -> gradient color slider appears without adding any button/chip options
        composeTestRule.onNodeWithText(nvLabel).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(nvColorTitle).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(nvColorTitle).assertIsDisplayed()
        composeTestRule.onAllNodes(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)
        ).assertCountEquals(radioCountBeforeNightVision)
        assertEquals(ThemeMode.NIGHT_VISION, settingsState.themeMode)

        val sliderSweep = listOf(
            NightVisionColor.ORANGE,
            NightVisionColor.GREEN,
            NightVisionColor.CYAN,
            NightVisionColor.VIOLET,
            NightVisionColor.WHITE_PHOSPHOR
        )
        for (color in sliderSweep) {
            val targetIndex = NightVisionColor.entries.indexOf(color).toFloat()
            composeTestRule.onNodeWithContentDescription(nvColorTitle)
                .performSemanticsAction(SemanticsActions.SetProgress) { it(targetIndex) }
            composeTestRule.waitForIdle()
            assertEquals(color, settingsState.nightVisionColor)
        }

        // Switching to LIGHT or SYSTEM hides the Night Vision color slider
        composeTestRule.onNodeWithText(context.getString(R.string.theme_light)).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(nvColorTitle).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(nvColorTitle).assertDoesNotExist()

        composeTestRule.onNodeWithText(context.getString(R.string.theme_system)).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(nvColorTitle).assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription(nvColorTitle).assertDoesNotExist()

        assertTrue(dispatched.contains(SettingsUiAction.SelectThemeMode(ThemeMode.NIGHT_VISION)))
        assertTrue(dispatched.contains(SettingsUiAction.SelectNightVisionColor(NightVisionColor.WHITE_PHOSPHOR)))
    }

    @Test
    fun `compact 320dp and 2x fontScale renders Night Vision selector and color picker without clipping`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                Box(modifier = Modifier.width(320.dp)) {
                    SettingsStateContent(
                        uiState = SettingsUiState.Success(
                            userSettings = UserSettings(
                                themeMode = ThemeMode.NIGHT_VISION,
                                nightVisionColor = NightVisionColor.GREEN
                            )
                        ),
                        onAction = {},
                        onNavigateBack = {}
                    )
                }
            }
        }

        listOf(
            context.getString(R.string.theme_system),
            context.getString(R.string.theme_light),
            context.getString(R.string.theme_dark),
            context.getString(R.string.theme_night_vision),
            context.getString(R.string.night_vision_color_title)
        ).forEach { label ->
            assertTextHasNoVisualOverflow(label)
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.night_vision_color_title))
            .assertIsDisplayed()
        listOf("Red", "Amber", "Green", "Cyan").forEach { oldChipLabel ->
            composeTestRule.onNodeWithText(oldChipLabel).assertDoesNotExist()
        }
    }

    @Test
    @Config(qualifiers = "uk")
    fun `compact 320dp and 2x fontScale renders verbose Ukrainian Night Vision selector without visual overflow`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeTestRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) {
                Box(modifier = Modifier.width(320.dp)) {
                    SettingsStateContent(
                        uiState = SettingsUiState.Success(
                            userSettings = UserSettings(
                                themeMode = ThemeMode.NIGHT_VISION,
                                nightVisionColor = NightVisionColor.AMBER
                            )
                        ),
                        onAction = {},
                        onNavigateBack = {}
                    )
                }
            }
        }

        listOf(
            context.getString(R.string.theme_night_vision),
            context.getString(R.string.night_vision_color_title)
        ).forEach { label ->
            assertTextHasNoVisualOverflow(label)
        }
        composeTestRule.onNodeWithContentDescription(context.getString(R.string.night_vision_color_title))
            .assertIsDisplayed()
    }

    private fun assertTextHasNoVisualOverflow(label: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        composeTestRule.onNodeWithText(label, useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertTrue("Expected TextLayoutResult for '$label'", layouts.isNotEmpty())
        layouts.forEach { layout ->
            assertFalse(
                "Text '$label' overflowed visually (didOverflowWidth=${layout.didOverflowWidth}, didOverflowHeight=${layout.didOverflowHeight})",
                layout.hasVisualOverflow
            )
        }
    }
}



