package com.eli.ballisticspec.ui.target.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasActionSidebar
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetCanvasActionSidebarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val dummyBitmap = ImageBitmap(1, 1)

    @Test
    fun calibrateMode_displaysZoomRotateCropButtons() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasActionSidebar(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    targetBitmap = dummyBitmap,
                    zoomScale = 1.0f,
                    panOffset = Offset.Zero,
                    onZoomIn = {},
                    onZoomOut = {},
                    onRotatePhoto = {},
                    onStartScannerEdit = {},
                    onResetZoom = {},
                    onBack = {},
                    onToggleStatsCard = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Zoom In").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Zoom Out").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Rotate Photo 90°").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Manual Crop & Perspective").assertIsDisplayed()
    }

    @Test
    fun clickZoomIn_triggersOnZoomIn() {
        var zoomInTriggered = false
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasActionSidebar(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    targetBitmap = dummyBitmap,
                    zoomScale = 1.0f,
                    panOffset = Offset.Zero,
                    onZoomIn = { zoomInTriggered = true },
                    onZoomOut = {},
                    onRotatePhoto = {},
                    onStartScannerEdit = {},
                    onResetZoom = {},
                    onBack = {},
                    onToggleStatsCard = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Zoom In").performClick()
        assertTrue(zoomInTriggered)
    }

    @Test
    fun clickRotate_triggersOnRotatePhoto() {
        var rotateTriggered = false
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasActionSidebar(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    targetBitmap = dummyBitmap,
                    zoomScale = 1.0f,
                    panOffset = Offset.Zero,
                    onZoomIn = {},
                    onZoomOut = {},
                    onRotatePhoto = { rotateTriggered = true },
                    onStartScannerEdit = {},
                    onResetZoom = {},
                    onBack = {},
                    onToggleStatsCard = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Rotate Photo 90°").performClick()
        assertTrue(rotateTriggered)
    }

    @Test
    fun whenZoomedIn_displaysResetZoomButton() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasActionSidebar(
                    mode = AnalysisMode.CALIBRATE_SCALE,
                    targetBitmap = dummyBitmap,
                    zoomScale = 2.0f,
                    panOffset = Offset.Zero,
                    onZoomIn = {},
                    onZoomOut = {},
                    onRotatePhoto = {},
                    onStartScannerEdit = {},
                    onResetZoom = {},
                    onBack = {},
                    onToggleStatsCard = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Reset Zoom").assertIsDisplayed()
    }

    @Test
    fun setAimPointMode_displaysUndoButton() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasActionSidebar(
                    mode = AnalysisMode.SET_AIM_POINT,
                    targetBitmap = dummyBitmap,
                    zoomScale = 1.0f,
                    panOffset = Offset.Zero,
                    onZoomIn = {},
                    onZoomOut = {},
                    onRotatePhoto = {},
                    onStartScannerEdit = {},
                    onResetZoom = {},
                    onBack = {},
                    onToggleStatsCard = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Undo / Back").assertIsDisplayed()
    }

    @Test
    fun markImpactsMode_displaysUndoAndAnalyticsButtons() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasActionSidebar(
                    mode = AnalysisMode.MARK_IMPACTS,
                    targetBitmap = dummyBitmap,
                    zoomScale = 1.0f,
                    panOffset = Offset.Zero,
                    onZoomIn = {},
                    onZoomOut = {},
                    onRotatePhoto = {},
                    onStartScannerEdit = {},
                    onResetZoom = {},
                    onBack = {},
                    onToggleStatsCard = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Undo / Back").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Toggle Bottom Info View").assertIsDisplayed()
    }
}





