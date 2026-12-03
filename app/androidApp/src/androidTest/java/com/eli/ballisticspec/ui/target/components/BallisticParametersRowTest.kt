package com.eli.ballisticspec.ui.target.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TargetMetadata
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BallisticParametersRowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val defaultCalibration = TargetCalibration(
        referenceP1 = null,
        referenceP2 = null,
        referenceLength = 1.0f,
        unit = MeasurementUnit.INCHES,
        distanceValue = 100.0f,
        zeroDistanceValue = 100.0f,
        caliber = CaliberPreset.CAL_223_REM,
        gunType = GunTypePreset.AR15,
        turretIncrement = TurretIncrement.MOA_QUARTER,
        metadata = TargetMetadata()
    )

    @Test
    fun ballisticParametersRow_calibrate_mode_renders_gunType_unit_and_scale() {
        var actionReceived: TargetAnalysisUiAction? = null
        composeTestRule.setContent {
            BallisticSpecTheme {
                BallisticParametersRow(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    calibration = defaultCalibration,
                    onAction = { actionReceived = it }
                )
            }
        }

        composeTestRule.onNodeWithText("AR-15 / M4 / M16").assertExists()
        composeTestRule.onNodeWithText("in").assertExists()
        composeTestRule.onNodeWithText("Reference: ").assertExists()

        composeTestRule.onNodeWithText("in").performClick()
        assertEquals(TargetAnalysisUiAction.SelectUnit(MeasurementUnit.CENTIMETERS), actionReceived)
    }

    @Test
    fun ballisticParametersRow_markImpacts_mode_renders_riser_caliber_and_turret() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                BallisticParametersRow(
                    mode = AnalysisMode.MARK_IMPACTS,
                    calibration = defaultCalibration,
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Riser: ").assertExists()
        composeTestRule.onNodeWithText(".223 Rem / 5.56mm").assertExists()
        composeTestRule.onNodeWithText("1/4 MOA").assertExists()
    }

    @Test
    fun ballisticParametersRow_setAimPoint_mode_renders_distanceUnits_and_target_zero_distances() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                BallisticParametersRow(
                    mode = AnalysisMode.SET_AIM_POINT,
                    calibration = defaultCalibration,
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("yd").assertExists()
        composeTestRule.onNodeWithText("Target: ").assertExists()
        composeTestRule.onNodeWithText("Zero: ").assertExists()
    }
}







