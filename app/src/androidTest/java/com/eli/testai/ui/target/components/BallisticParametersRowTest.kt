package com.eli.testai.core.designsystem.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.designsystem.ui.target.AnalysisMode
import com.eli.testai.core.designsystem.ui.target.TargetAnalysisUiAction
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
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
            TestAiTheme {
                BallisticParametersRow(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    calibration = defaultCalibration,
                    onAction = { actionReceived = it }
                )
            }
        }

        composeTestRule.onNodeWithText("AR-15 (5.56 / .223)").assertIsDisplayed()
        composeTestRule.onNodeWithText("IN").assertIsDisplayed()
        composeTestRule.onNodeWithText("Scale: 1.0 in").assertIsDisplayed()

        composeTestRule.onNodeWithText("IN").performClick()
        assertEquals(TargetAnalysisUiAction.SelectUnit(MeasurementUnit.CENTIMETERS), actionReceived)
    }

    @Test
    fun ballisticParametersRow_markImpacts_mode_renders_riser_caliber_and_turret() {
        composeTestRule.setContent {
            TestAiTheme {
                BallisticParametersRow(
                    mode = AnalysisMode.MARK_IMPACTS,
                    calibration = defaultCalibration,
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Riser: Absent").assertIsDisplayed()
        composeTestRule.onNodeWithText(".223 Rem / 5.56 NATO").assertIsDisplayed()
        composeTestRule.onNodeWithText("1/4 MOA").assertIsDisplayed()
    }

    @Test
    fun ballisticParametersRow_setAimPoint_mode_renders_distanceUnits_and_target_zero_distances() {
        composeTestRule.setContent {
            TestAiTheme {
                BallisticParametersRow(
                    mode = AnalysisMode.SET_AIM_POINT,
                    calibration = defaultCalibration,
                    onAction = {}
                )
            }
        }

        composeTestRule.onNodeWithText("YDS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Target: 100 YDS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Zero: 100 YDS").assertIsDisplayed()
    }
}

