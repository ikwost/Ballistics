package com.eli.testai.core.designsystem.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.testai.core.designsystem.ui.target.dialogs.MetadataEditDialog
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.domain.model.TargetMetadata
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MetadataEditDialogTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun metadataEditDialog_displays_title_inputs_and_buttons() {
        val initialMeta = TargetMetadata(
            rifleName = "Remington 700",
            bulletGrain = "168",
            velocityFps = "2700",
            weatherNotes = "Mild wind"
        )

        composeTestRule.setContent {
            TestAiTheme {
                MetadataEditDialog(
                    initialMetadata = initialMeta,
                    onSave = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Target & Rifle Notes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Remington 700").assertIsDisplayed()
        composeTestRule.onNodeWithText("168").assertIsDisplayed()
        composeTestRule.onNodeWithText("2700").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mild wind").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save Notes").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun metadataEditDialog_click_cancel_triggers_onDismiss() {
        var dismissed = false

        composeTestRule.setContent {
            TestAiTheme {
                MetadataEditDialog(
                    initialMetadata = TargetMetadata(),
                    onSave = {},
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun metadataEditDialog_click_save_triggers_onSave_with_updated_values() {
        var savedMeta: TargetMetadata? = null

        composeTestRule.setContent {
            TestAiTheme {
                MetadataEditDialog(
                    initialMetadata = TargetMetadata(),
                    onSave = { savedMeta = it },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Rifle Name / Model").performTextInput("Custom Rifle")
        composeTestRule.onNodeWithText("Save Notes").performClick()

        assertEquals("Custom Rifle", savedMeta?.rifleName)
    }
}

