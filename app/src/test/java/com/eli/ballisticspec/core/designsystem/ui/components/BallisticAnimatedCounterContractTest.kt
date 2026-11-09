package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * C03 Contract Test: Verifies BallisticAnimatedCounter provides one intended complete value
 * in merged semantics (TalkBack accessibility), avoids outgoing-digit duplicates during updates,
 * preserves sign/decimal/unit, and retains unmerged child nodes for character inspection (W20).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h1000dp-mdpi")
class BallisticAnimatedCounterContractTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun counterExposesOneIntendedCompleteValueInMergedSemantics() {
        val value = "7.9999"
        rule.setContent {
            MaterialTheme {
                BallisticAnimatedCounter(value = value)
            }
        }

        rule.onNodeWithText(value).assertIsDisplayed()
        rule.onNodeWithContentDescription(value).assertIsDisplayed()
        rule.onAllNodesWithText(value).assertCountEquals(1)
    }

    @Test
    fun valueUpdateEmitsNewCompleteValueWithoutOutgoingDigitDuplicateInMergedSemantics() {
        val counterValue = mutableStateOf("7.9999")
        rule.setContent {
            MaterialTheme {
                BallisticAnimatedCounter(value = counterValue.value)
            }
        }

        rule.onNodeWithText("7.9999").assertIsDisplayed()

        // Update value to 8.0000
        rule.runOnIdle { counterValue.value = "8.0000" }
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()

        rule.onNodeWithText("8.0000").assertIsDisplayed()
        rule.onAllNodesWithText("8.0000").assertCountEquals(1)
        rule.onAllNodesWithText("7.9999").assertCountEquals(0)
    }

    @Test
    fun signDecimalAndUnitArePreservedInFullValueSemantics() {
        val formattedMetric = "+8.0000 m/s"
        rule.setContent {
            MaterialTheme {
                BallisticAnimatedCounter(value = formattedMetric)
            }
        }

        rule.onNodeWithText(formattedMetric).assertIsDisplayed()
        rule.onNodeWithContentDescription(formattedMetric).assertIsDisplayed()
    }

    @Test
    fun unmergedTreeRetainsIndividualCharacterNodesForW20() {
        val value = "123"
        rule.setContent {
            MaterialTheme {
                BallisticAnimatedCounter(value = value)
            }
        }

        // In merged tree, the full value is present
        rule.onNodeWithText("123").assertExists()

        // In unmerged tree, individual digit characters still exist
        rule.onNodeWithText("1", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("2", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("3", useUnmergedTree = true).assertExists()
    }
}
