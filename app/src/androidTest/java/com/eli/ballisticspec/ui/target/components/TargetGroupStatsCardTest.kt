package com.eli.ballisticspec.ui.target.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertTrue

@RunWith(AndroidJUnit4::class)
class TargetGroupStatsCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun metricElevationDiagnosticUsesElevationOffsetRatherThanGroupSpread() {
        val calibration = TargetCalibration(
            distanceValue = 100f,
            distanceUnit = DistanceUnit.METERS,
            unit = MeasurementUnit.CENTIMETERS,
            turretIncrement = TurretIncrement.MIL_TENTH
        )
        val result = ShotGroupResult(
            extremeSpreadInches = 0f,
            extremeSpreadMOA = 0f,
            extremeSpreadMIL = 0f,
            meanPointOfImpactXInches = 0f,
            meanPointOfImpactYInches = 3.9370079f,
            elevationOffsetMOA = 3.4377468f,
            windageOffsetMOA = 0f,
            elevationClicks = -10,
            windageClicks = 0,
            turretIncrement = TurretIncrement.MIL_TENTH,
            shotCount = 1,
            furthestShotIndexA = 0,
            furthestShotIndexB = 0
        )
        composeTestRule.setContent {
            TargetGroupStatsCard(calibration = calibration, activeGroup = null, result = result)
        }
        composeTestRule.onNodeWithContentDescription("View Details").performClick()
        composeTestRule.onNodeWithText("+1.00 MIL (10.00 cm)").performScrollTo().assertExists()
        composeTestRule.onNodeWithText("+0.00 MIL (10.00 cm)").assertDoesNotExist()
    }

    @Test
    fun compactIronPrescriptionShowsFrontSightClicksRatherThanScopeEquivalent() {
        val calibration = TargetCalibration(
            distanceValue = 100f,
            gunType = com.eli.ballisticspec.core.model.GunTypePreset.AR15,
            riserHeightInches = 0f,
            turretIncrement = TurretIncrement.MOA_HALF
        )
        val result = ShotGroupResult(
            extremeSpreadInches = 0f,
            extremeSpreadMOA = 0f,
            extremeSpreadMIL = 0f,
            meanPointOfImpactXInches = 0f,
            meanPointOfImpactYInches = 2.6179938f,
            elevationOffsetMOA = 2.5f,
            windageOffsetMOA = 0f,
            elevationClicks = -5,
            windageClicks = 0,
            frontSightElevationClicks = -2,
            turretIncrement = TurretIncrement.MOA_HALF,
            shotCount = 1,
            furthestShotIndexA = 0,
            furthestShotIndexB = 0
        )
        composeTestRule.setContent {
            TargetGroupStatsCard(calibration = calibration, activeGroup = null, result = result)
        }
        composeTestRule.onNodeWithText("2").assertExists()
        composeTestRule.onNodeWithText("5").assertDoesNotExist()
        composeTestRule.onNodeWithText("DOWN").assertExists()
    }

    @Test
    fun expandedIronPrescriptionAndSharedReportUseFrontSightClicks() {
        val calibration = TargetCalibration(
            distanceValue = 100f,
            gunType = com.eli.ballisticspec.core.model.GunTypePreset.AR15,
            riserHeightInches = 0f,
            turretIncrement = TurretIncrement.MOA_HALF
        )
        val result = ShotGroupResult(
            extremeSpreadInches = 0f,
            extremeSpreadMOA = 0f,
            extremeSpreadMIL = 0f,
            meanPointOfImpactXInches = 0f,
            meanPointOfImpactYInches = 2.6179938f,
            elevationOffsetMOA = 2.5f,
            windageOffsetMOA = 0f,
            elevationClicks = -5,
            windageClicks = 0,
            frontSightElevationClicks = -2,
            turretIncrement = TurretIncrement.MOA_HALF,
            shotCount = 1,
            furthestShotIndexA = 0,
            furthestShotIndexB = 0
        )
        composeTestRule.setContent {
            TargetGroupStatsCard(calibration = calibration, activeGroup = null, result = result)
        }
        composeTestRule.onNodeWithContentDescription("View Details").performClick()
        composeTestRule.onNodeWithText("2").assertExists()
        composeTestRule.onNodeWithText("Copy Adjustments").performScrollTo().performClick()

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val report = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
        assertTrue(report, report.contains("ELEVATION: 2 CLICKS DOWN"))
    }

    @Test
    fun targetGroupStatsCard_rendersWithValidData() {
        val calibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            distanceValue = 100.0f,
            distanceUnit = DistanceUnit.YARDS,
            unit = MeasurementUnit.INCHES
        )
        val activeGroup = ShotGroup(
            id = "1",
            name = "Group A",
            colorHex = 0xFFFF0000
        )
        val result = ShotGroupResult(
            extremeSpreadInches = 0.85f,
            extremeSpreadMOA = 0.81f,
            extremeSpreadMIL = 0.24f,
            meanPointOfImpactXInches = 0.1f,
            meanPointOfImpactYInches = 0.2f,
            elevationOffsetMOA = 0.5f,
            windageOffsetMOA = 0.25f,
            elevationClicks = 2,
            windageClicks = -1,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            shotCount = 5,
            furthestShotIndexA = 0,
            furthestShotIndexB = 1
        )

        composeTestRule.setContent {
            TargetGroupStatsCard(
                calibration = calibration,
                activeGroup = activeGroup,
                result = result
            )
        }

        // Verify it renders
        composeTestRule.waitForIdle()
    }

    @Test
    fun targetGroupStatsCard_rendersWithNullResult() {
        val calibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            distanceValue = 100.0f,
            distanceUnit = DistanceUnit.YARDS,
            unit = MeasurementUnit.INCHES
        )

        composeTestRule.setContent {
            TargetGroupStatsCard(
                calibration = calibration,
                activeGroup = null,
                result = null
            )
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun targetGroupStatsCard_rendersPerfectZeroBanner_whenClicksAreZero() {
        val calibration = TargetCalibration(
            distanceValue = 100.0f,
            distanceUnit = DistanceUnit.YARDS,
            unit = MeasurementUnit.INCHES
        )
        val activeGroup = ShotGroup(
            id = "1",
            name = "Group A",
            colorHex = 0xFFFF0000
        )
        val result = ShotGroupResult(
            extremeSpreadInches = 0.5f,
            extremeSpreadMOA = 0.48f,
            extremeSpreadMIL = 0.14f,
            meanPointOfImpactXInches = 0.0f,
            meanPointOfImpactYInches = 0.0f,
            elevationOffsetMOA = 0.0f,
            windageOffsetMOA = 0.0f,
            elevationClicks = 0,
            windageClicks = 0,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            shotCount = 5,
            furthestShotIndexA = 0,
            furthestShotIndexB = 1
        )

        composeTestRule.setContent {
            TargetGroupStatsCard(
                calibration = calibration,
                activeGroup = activeGroup,
                result = result
            )
        }

        composeTestRule.waitForIdle()
    }

    @Test
    fun targetGroupStatsCard_rendersWithArIronSights() {
        val calibration = TargetCalibration(
            distanceValue = 50.0f,
            distanceUnit = DistanceUnit.YARDS,
            unit = MeasurementUnit.INCHES,
            gunType = com.eli.ballisticspec.core.model.GunTypePreset.AR15,
            riserHeightInches = 0.0f
        )
        val activeGroup = ShotGroup(
            id = "1",
            name = "Group A",
            colorHex = 0xFF00FF00
        )
        val result = ShotGroupResult(
            extremeSpreadInches = 1.2f,
            extremeSpreadMOA = 2.29f,
            extremeSpreadMIL = 0.67f,
            meanPointOfImpactXInches = 0.5f,
            meanPointOfImpactYInches = -0.8f,
            elevationOffsetMOA = -1.5f,
            windageOffsetMOA = 0.95f,
            elevationClicks = -6,
            windageClicks = 4,
            frontSightElevationClicks = -1,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            shotCount = 5,
            furthestShotIndexA = 0,
            furthestShotIndexB = 1,
            expectedTrajectoryOffsetInches = -1.25f,
            meanRadiusInches = 0.42f,
            horizontalSpreadInches = 0.6f,
            verticalSpreadInches = 1.1f
        )

        composeTestRule.setContent {
            TargetGroupStatsCard(
                calibration = calibration,
                activeGroup = activeGroup,
                result = result
            )
        }

        composeTestRule.waitForIdle()
    }
}
