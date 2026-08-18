package com.eli.testai.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.ui.target.TargetAnalysisUiAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetAnalysisTopBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun topBar_displays_app_title() {
        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisTopBar(
                    targetImageUri = null,
                    showTargetGrid = false,
                    showGroupRow = false,
                    onTakeCameraPhoto = {},
                    onPickGalleryPhoto = {},
                    onLaunchMlKitScanner = {},
                    onAction = {}, onOpenDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithText("TestAI - Shot Group Analyzer").assertIsDisplayed()
    }

    @Test
    fun topBar_photoIconClick_opensDropdownWithPhotoOptions() {
        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisTopBar(
                    targetImageUri = null,
                    showTargetGrid = false,
                    showGroupRow = false,
                    onTakeCameraPhoto = {},
                    onPickGalleryPhoto = {},
                    onLaunchMlKitScanner = {},
                    onAction = {}, onOpenDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Target Photo").performClick()

        composeTestRule.onNodeWithText("Scan Target (Google ML Kit)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Take Photo (Camera)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pick Photo (Gallery)").assertIsDisplayed()
    }

    @Test
    fun topBar_toggleGroupRow_emits_ToggleGroupRow_action() {
        var actionReceived: TargetAnalysisUiAction? = null
        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisTopBar(
                    targetImageUri = null,
                    showTargetGrid = false,
                    showGroupRow = false,
                    onOpenDrawer = {},
                    onTakeCameraPhoto = {},
                    onPickGalleryPhoto = {},
                    onLaunchMlKitScanner = {},
                    onAction = { actionReceived = it }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Toggle Group Selection Bar").performClick()
        assertEquals(TargetAnalysisUiAction.ToggleGroupRow, actionReceived)
    }

    @Test
    fun topBar_toggleGrid_emits_ToggleTargetGrid_action() {
        var actionReceived: TargetAnalysisUiAction? = null
        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisTopBar(
                    targetImageUri = null,
                    showTargetGrid = false,
                    showGroupRow = false,
                    onOpenDrawer = {},
                    onTakeCameraPhoto = {},
                    onPickGalleryPhoto = {},
                    onLaunchMlKitScanner = {},
                    onAction = { actionReceived = it }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Toggle Grid").performClick()
        assertEquals(TargetAnalysisUiAction.ToggleTargetGrid, actionReceived)
    }

    
}






