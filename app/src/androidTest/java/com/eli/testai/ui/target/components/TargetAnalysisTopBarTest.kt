package com.eli.testai.core.designsystem.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.designsystem.ui.target.TargetAnalysisUiAction
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
                    onAction = {}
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
                    onAction = {}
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

    @Test
    fun topBar_overflowMenu_showsOptions_and_invokes_onSaveSession() {
        var saveInvoked = false
        composeTestRule.setContent {
            TestAiTheme {
                TargetAnalysisTopBar(
                    targetImageUri = "file:///test.jpg",
                    showTargetGrid = false,
                    showGroupRow = false,
                    onTakeCameraPhoto = {},
                    onPickGalleryPhoto = {},
                    onLaunchMlKitScanner = {},
                    onAction = {},
                    onSaveSession = { saveInvoked = true }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("More Options").performClick()
        composeTestRule.onNodeWithText("Save Target Session").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Target Session").performClick()

        assertTrue(saveInvoked)
    }
}

