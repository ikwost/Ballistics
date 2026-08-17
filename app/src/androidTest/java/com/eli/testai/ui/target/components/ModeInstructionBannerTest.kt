package com.eli.testai.core.designsystem.ui.target.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.designsystem.ui.target.AnalysisMode
import com.eli.testai.core.designsystem.ui.target.TargetAnalysisUiAction
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModeInstructionBannerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val uncalibratedState = TargetCalibration(
        referenceP1 = null,
        referenceP2 = null,
        referenceLength = 1.0f,
        unit = MeasurementUnit.INCHES,
        distanceValue = 100.0f,
        caliber = CaliberPreset.CAL_223_REM,
        turretIncrement = TurretIncrement.MOA_QUARTER,
        metadata = TargetMetadata()
    )

    @Test
    fun banner_uncalibrated_displays_instruction_calibrate() {
        composeTestRule.setContent {
            TestAiTheme {
                ModeInstructionBanner(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    calibration = uncalibratedState,
                    activeGroup = null,
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Step 1: Tap 2 points on grid/ruler to calibrate scale").assertIsDisplayed()
    }

    @Test
    fun banner_calibrated_displays_Calibrated_and_Continue_button() {
        val calibratedState = uncalibratedState.copy(
            referenceP1 = Offset(10f, 10f),
            referenceP2 = Offset(100f, 10f)
        )
        var actionEmitted: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            TestAiTheme {
                ModeInstructionBanner(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    calibration = calibratedState,
                    activeGroup = null,
                    onAction = { actionEmitted = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Calibrated (1.0 in)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue").performClick()

        assertEquals(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT), actionEmitted)
    }

    @Test
    fun banner_aim_point_set_displays_AimPointSet_and_Continue_button() {
        val groupWithAim = ShotGroup(
            id = "g1",
            name = "A",
            colorHex = 0xFF000000,
            aimPoint = Offset(100f, 100f),
            impacts = emptyList()
        )
        var actionEmitted: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            TestAiTheme {
                ModeInstructionBanner(
                    mode = AnalysisMode.SET_AIM_POINT,
                    calibration = uncalibratedState,
                    activeGroup = groupWithAim,
                    onAction = { actionEmitted = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Aim Point Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Continue").performClick()

        assertEquals(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS), actionEmitted)
    }
}

