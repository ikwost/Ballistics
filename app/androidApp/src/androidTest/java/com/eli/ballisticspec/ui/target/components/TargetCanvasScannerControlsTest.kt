package com.eli.ballisticspec.ui.target.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasScannerControls
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TargetCanvasScannerControlsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scannerControls_displaysDiscardAndApproveButtons() {
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasScannerControls(
                    isScannerProcessing = false,
                    isQuadValid = true,
                    onDiscardScanner = {},
                    onApproveScanner = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Discard Scan").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Approve Scan & Crop").assertIsDisplayed()
    }

    @Test
    fun scannerControls_clickDiscard_triggersOnDiscardScanner() {
        var discardTriggered = false
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasScannerControls(
                    isScannerProcessing = false,
                    isQuadValid = true,
                    onDiscardScanner = { discardTriggered = true },
                    onApproveScanner = {}
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Discard Scan").performClick()
        assertTrue(discardTriggered)
    }

    @Test
    fun scannerControls_clickApprove_triggersOnApproveScanner() {
        var approveTriggered = false
        composeTestRule.setContent {
            BallisticSpecTheme {
                TargetCanvasScannerControls(
                    isScannerProcessing = false,
                    isQuadValid = true,
                    onDiscardScanner = {},
                    onApproveScanner = { approveTriggered = true }
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Approve Scan & Crop").performClick()
        assertTrue(approveTriggered)
    }
}