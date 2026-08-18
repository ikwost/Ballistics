package com.eli.testai.ui.target.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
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
}
