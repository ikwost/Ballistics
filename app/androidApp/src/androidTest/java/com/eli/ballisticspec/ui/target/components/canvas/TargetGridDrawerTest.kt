package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.TargetCalibration
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetGridDrawerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun targetGridDrawer_rendersWithoutCrashing() {
        val dummyBitmap = ImageBitmap(100, 100)
        
        val calibration = TargetCalibration(
            referenceP1 = com.eli.ballisticspec.core.model.PointF(0.2f, 0.2f),
            referenceP2 = com.eli.ballisticspec.core.model.PointF(0.8f, 0.8f),
            distanceValue = 100.0f,
            distanceUnit = DistanceUnit.YARDS,
            unit = MeasurementUnit.INCHES,
            referenceLength = 1.0f
        )

        composeTestRule.setContent {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawPhysicalTargetGrid(
                    targetBitmap = dummyBitmap,
                    calibration = calibration,
                    showTargetGrid = true,
                    gridTertiaryColor = Color.Blue
                )
            }
        }

        // Wait for idle to verify no crash occurs during layout/draw phase
        composeTestRule.waitForIdle()
    }
}


