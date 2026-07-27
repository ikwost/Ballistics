package com.eli.testai.ui.target

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.eli.testai.ui.theme.TestAiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TargetAnalysisScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun modeSegmentedButtons_displayAllThreeModes() {
        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState(),
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("1. Calibrate").assertIsDisplayed()
        composeTestRule.onNodeWithText("2. Mark Shots").assertIsDisplayed()
        composeTestRule.onNodeWithText("3. Aim Point").assertIsDisplayed()
    }

    @Test
    fun modeSegmentedButton_clickTriggersSetModeAction() {
        var dispatchedAction: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState(),
                    onAction = { action -> dispatchedAction = action }
                )
            }
        }

        composeTestRule.onNodeWithText("2. Mark Shots").performClick()

        assertEquals(
            TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS),
            dispatchedAction
        )
    }

    @Test
    fun modeInstructionBanner_displaysCalibrateHelpText() {
        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState(mode = AnalysisMode.CALIBRATE_SCALE),
                    onAction = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("Tap 2 points on target reference line to set scale")
            .assertIsDisplayed()
    }
}
