package com.eli.ballisticspec.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasEmptyState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetCanvasEmptyStateTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun emptyState_displaysTitleAndSubtitle() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasEmptyState(
                    onLaunchMlKitScanner = {},
                    onPickGalleryPhoto = {},
                    onTakeCameraPhoto = {}
                )
            }
        }

        composeTestRule.onNodeWithText("No Target Photo Selected").assertIsDisplayed()
        composeTestRule.onNodeWithText("Add a target photo to calibrate scale & measure shot groups:").assertIsDisplayed()
    }

    @Test
    fun emptyState_displaysAllThreeButtons() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasEmptyState(
                    onLaunchMlKitScanner = {},
                    onPickGalleryPhoto = {},
                    onTakeCameraPhoto = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Add Target Photo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gallery").assertIsDisplayed()
        composeTestRule.onNodeWithText("Camera").assertIsDisplayed()
    }

    @Test
    fun emptyState_clickAddTargetPhoto_triggersMlKitScanner() {
        var scannerLaunched = false
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasEmptyState(
                    onLaunchMlKitScanner = { scannerLaunched = true },
                    onPickGalleryPhoto = {},
                    onTakeCameraPhoto = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Add Target Photo").performClick()
        assertTrue(scannerLaunched)
    }

    @Test
    fun emptyState_clickGallery_triggersPickGalleryPhoto() {
        var galleryPicked = false
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasEmptyState(
                    onLaunchMlKitScanner = {},
                    onPickGalleryPhoto = { galleryPicked = true },
                    onTakeCameraPhoto = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Gallery").performClick()
        assertTrue(galleryPicked)
    }

    @Test
    fun emptyState_clickCamera_triggersTakeCameraPhoto() {
        var cameraTaken = false
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasEmptyState(
                    onLaunchMlKitScanner = {},
                    onPickGalleryPhoto = {},
                    onTakeCameraPhoto = { cameraTaken = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Camera").performClick()
        assertTrue(cameraTaken)
    }
}





