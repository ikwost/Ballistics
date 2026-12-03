package com.eli.ballisticspec.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TargetMetadata
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import kotlinx.collections.immutable.persistentListOf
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
            BallisticSpecTheme {
                ModeInstructionBanner(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    calibration = uncalibratedState,
                    activeGroup = null,
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Tap 2 points on reference line to set target scale").assertIsDisplayed()
    }

    @Test
    fun banner_calibrated_displays_Calibrated_and_Continue_button() {
        val calibratedState = uncalibratedState.copy(
            referenceP1 = PointF(10f, 10f),
            referenceP2 = PointF(100f, 10f)
        )
        var actionEmitted: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            BallisticSpecTheme {
                ModeInstructionBanner(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    calibration = calibratedState,
                    activeGroup = null,
                    onAction = { actionEmitted = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Scale Set: 1.0 in").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next: Aim Point").performClick()

        assertEquals(TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT), actionEmitted)
    }

    @Test
    fun banner_aim_point_set_displays_AimPointSet_and_Continue_button() {
        val groupWithAim = ShotGroup(
            id = "g1",
            name = "A",
            colorHex = 0xFF000000,
            aimPoint = PointF(100f, 100f),
            impacts = persistentListOf()
        )
        var actionEmitted: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            BallisticSpecTheme {
                ModeInstructionBanner(
                    mode = AnalysisMode.SET_AIM_POINT,
                    calibration = uncalibratedState,
                    activeGroup = groupWithAim,
                    onAction = { actionEmitted = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Aim Point (POA) Fixed").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next: Mark Shots").performClick()

        assertEquals(TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS), actionEmitted)
    }
}





