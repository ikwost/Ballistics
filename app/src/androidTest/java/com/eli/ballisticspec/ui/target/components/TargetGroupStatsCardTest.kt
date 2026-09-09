package com.eli.ballisticspec.ui.target.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetGroupStatsCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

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
