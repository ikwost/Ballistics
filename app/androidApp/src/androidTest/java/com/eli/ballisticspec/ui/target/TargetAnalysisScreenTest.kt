package com.eli.ballisticspec.ui.target

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetAnalysisScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun modeSegmentedButtons_displayAllThreeModes() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState.Success(),
                    onAction = {}, onOpenDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithText("1. Calibrate").assertIsDisplayed()
        composeTestRule.onNodeWithText("2. Aim Point").assertIsDisplayed()
        composeTestRule.onNodeWithText("3. Mark Shots").assertIsDisplayed()
    }

    @Test
    fun modeSegmentedButton_clickTriggersSetModeAction() {
        var dispatchedAction: TargetAnalysisUiAction? = null

        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState.Success(
                        targetImageUri = "file:///test.jpg",
                        calibration = TargetCalibration(
                            referenceP1 = PointF(0f, 0f),
                            referenceP2 = PointF(100f, 0f),
                            aimPoint = PointF(50f, 50f)
                        )
                    ),
                    onAction = { action -> dispatchedAction = action }, onOpenDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithText("3. Mark Shots").performClick()

        assertEquals(
            TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS),
            dispatchedAction
        )
    }

    @Test
    fun modeInstructionBanner_displaysCalibrateHelpText() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState.Success(mode = AnalysisMode.CALIBRATE_SCALE),
                    onAction = {}, onOpenDrawer = {}
                )
            }
        }

        composeTestRule
            .onNodeWithText("Tap 2 points on reference line to set target scale")
            .assertIsDisplayed()
    }

    @Test
    fun calibrationBadge_displaysContinueButtonWhenP1AndP2Set() {
        var dispatchedAction: TargetAnalysisUiAction? = null
        val p1 = PointF(100f, 100f)
        val p2 = PointF(200f, 100f)

        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState.Success(
                        mode = AnalysisMode.CALIBRATE_SCALE,
                        calibration = TargetCalibration(referenceP1 = p1, referenceP2 = p2)
                    ),
                    onAction = { dispatchedAction = it }, onOpenDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Scale Set: 1.0 in").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next: Aim Point").performClick()

        assertEquals(
            TargetAnalysisUiAction.SetMode(AnalysisMode.SET_AIM_POINT),
            dispatchedAction
        )
    }

    @Test
    fun aimPointBadge_displaysContinueButtonWhenAimPointSet() {
        var dispatchedAction: TargetAnalysisUiAction? = null
        val aim = PointF(150f, 150f)

        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState.Success(
                        mode = AnalysisMode.SET_AIM_POINT,
                        groups = persistentListOf(ShotGroup(id = "1", name = "A", colorHex = 0xFFFF0000L, aimPoint = aim, impacts = persistentListOf()))
                    ),
                    onAction = { dispatchedAction = it }, onOpenDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Aim Point (POA) Fixed").assertIsDisplayed()
        composeTestRule.onNodeWithText("Next: Mark Shots").performClick()

        assertEquals(
            TargetAnalysisUiAction.SetMode(AnalysisMode.MARK_IMPACTS),
            dispatchedAction
        )
    }

    @Test
    fun calibrateParametersRow_displaysGunTypeAndUnitControls() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetAnalysisScreen(
                    uiState = TargetAnalysisUiState.Success(
                        mode = AnalysisMode.CALIBRATE_SCALE,
                        calibration = TargetCalibration(referenceP1 = null, referenceP2 = null, gunType = GunTypePreset.AR15, unit = MeasurementUnit.INCHES)

                    ),
                    onAction = {}, onOpenDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithText("AR-15 / M4 / M16").assertIsDisplayed()
        composeTestRule.onNodeWithText("in").assertIsDisplayed()
            }
}








