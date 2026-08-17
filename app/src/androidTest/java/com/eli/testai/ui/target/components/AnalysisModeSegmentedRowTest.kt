package com.eli.testai.core.designsystem.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.designsystem.ui.target.AnalysisMode
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AnalysisModeSegmentedRowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun analysisModeSegmentedRow_displays_all_three_modes() {
        composeTestRule.setContent {
            TestAiTheme {
                AnalysisModeSegmentedRow(
                    currentMode = AnalysisMode.CALIBRATE_SCALE,
                    onModeSelected = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Calibrate").assertIsDisplayed()
        composeTestRule.onNodeWithText("Aim Point").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mark Shots").assertIsDisplayed()
    }

    @Test
    fun analysisModeSegmentedRow_clicking_mode_triggers_onModeSelected() {
        var selectedMode: AnalysisMode? = null
        composeTestRule.setContent {
            TestAiTheme {
                AnalysisModeSegmentedRow(
                    currentMode = AnalysisMode.CALIBRATE_SCALE,
                    onModeSelected = { selectedMode = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Mark Shots").performClick()
        assertEquals(AnalysisMode.MARK_IMPACTS, selectedMode)

        composeTestRule.onNodeWithText("Aim Point").performClick()
        assertEquals(AnalysisMode.SET_AIM_POINT, selectedMode)
    }
}

