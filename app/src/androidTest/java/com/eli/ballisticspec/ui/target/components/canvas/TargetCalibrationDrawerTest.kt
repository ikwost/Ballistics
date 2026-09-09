package com.eli.ballisticspec.ui.target.components.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TargetCalibration
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetCalibrationDrawerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun calibrationOverlay_rendersAcrossVariousZoomScalesWithoutCrash() {
        val dummyBitmap = ImageBitmap(500, 500)
        val calibration = TargetCalibration(
            referenceP1 = PointF(0.25f, 0.5f),
            referenceP2 = PointF(0.75f, 0.5f),
            unit = MeasurementUnit.INCHES,
            referenceLength = 1.0f
        )

        val zoomScales = listOf(1.0f, 1.5f, 2.5f, 5.0f)

        for (zoom in zoomScales) {
            composeTestRule.setContent {
                val textMeasurer = rememberTextMeasurer()
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCalibrationOverlay(
                        mode = AnalysisMode.CALIBRATE_SCALE,
                        targetBitmap = dummyBitmap,
                        calibration = calibration,
                        calibrationAccentColor = Color.Cyan,
                        textMeasurer = textMeasurer,
                        dot1Label = "Dot 1",
                        dot2Label = "Dot 2",
                        calibrationDotStyle = CalibrationDotStyle.PRECISION_RETICULE,
                        showImpactNumbers = true,
                        isDragging = false,
                        zoomScale = zoom
                    )
                }
            }
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun calibrationOverlay_rendersWhenDraggingWithoutCrash() {
        val dummyBitmap = ImageBitmap(500, 500)
        val calibration = TargetCalibration(
            referenceP1 = PointF(0.25f, 0.5f),
            referenceP2 = PointF(0.75f, 0.5f),
            unit = MeasurementUnit.INCHES,
            referenceLength = 1.0f
        )

        composeTestRule.setContent {
            val textMeasurer = rememberTextMeasurer()
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCalibrationOverlay(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    targetBitmap = dummyBitmap,
                    calibration = calibration,
                    calibrationAccentColor = Color.Cyan,
                    textMeasurer = textMeasurer,
                    dot1Label = "Dot 1",
                    dot2Label = "Dot 2",
                    calibrationDotStyle = CalibrationDotStyle.PRECISION_RETICULE,
                    showImpactNumbers = true,
                    isDragging = true,
                    zoomScale = 3.0f
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun calibrationOverlay_rendersAllDotStylesUnderZoom() {
        val dummyBitmap = ImageBitmap(500, 500)
        val calibration = TargetCalibration(
            referenceP1 = PointF(0.3f, 0.3f),
            referenceP2 = PointF(0.7f, 0.7f),
            unit = MeasurementUnit.CENTIMETERS,
            referenceLength = 2.54f
        )

        for (style in CalibrationDotStyle.entries) {
            composeTestRule.setContent {
                val textMeasurer = rememberTextMeasurer()
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCalibrationOverlay(
                        mode = AnalysisMode.CALIBRATE_SCALE,
                        targetBitmap = dummyBitmap,
                        calibration = calibration,
                        calibrationAccentColor = Color.Yellow,
                        textMeasurer = textMeasurer,
                        dot1Label = "Dot 1",
                        dot2Label = "Dot 2",
                        calibrationDotStyle = style,
                        showImpactNumbers = true,
                        isDragging = false,
                        zoomScale = 3.0f
                    )
                }
            }
            composeTestRule.waitForIdle()
        }
    }
}
