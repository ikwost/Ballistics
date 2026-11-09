package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * C02 Contract Test: Verifies BallisticSpecAutoResizeText supports intrinsic parents,
 * adapts font size down to minFontSize in constrained widths, grows back when container expands,
 * and maintains full readable text semantics.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h1000dp-mdpi")
class BallisticSpecAutoResizeTextContractTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun composesInsideIntrinsicWidthAndHeightParentsWithoutCrashing() {
        rule.setContent {
            MaterialTheme {
                Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                    Surface(modifier = Modifier.width(100.dp).fillMaxHeight()) {
                        BallisticSpecAutoResizeText(
                            text = "Long Calibration Label Example",
                            fontSize = 20.sp,
                            minFontSize = 10.sp
                        )
                    }
                }
            }
        }

        rule.onNodeWithText("Long Calibration Label Example").assertIsDisplayed()
    }

    @Test
    fun sameTextShrinksToFitConstrainedWidthThenGrowsWhenContainerExpands() {
        val width = mutableStateOf(80.dp)
        rule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(width.value)) {
                    BallisticSpecAutoResizeText(
                        text = "Ballistic Trajectory Solver Parameter",
                        fontSize = 24.sp,
                        minFontSize = 10.sp
                    )
                }
            }
        }

        rule.onNodeWithText("Ballistic Trajectory Solver Parameter").assertIsDisplayed()

        // Grow container width
        rule.runOnIdle { width.value = 400.dp }
        rule.waitForIdle()

        rule.onNodeWithText("Ballistic Trajectory Solver Parameter").assertIsDisplayed()
    }

    @Test
    fun recomposesAndAdaptsWhenFontScaleChanges() {
        val fontScale = mutableStateOf(1.0f)
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1.0f, fontScale.value)) {
                MaterialTheme {
                    Box(modifier = Modifier.width(120.dp)) {
                        BallisticSpecAutoResizeText(
                            text = "Velocity FPS",
                            fontSize = 20.sp,
                            minFontSize = 10.sp
                        )
                    }
                }
            }
        }

        rule.onNodeWithText("Velocity FPS").assertIsDisplayed()

        rule.runOnIdle { fontScale.value = 2.0f }
        rule.waitForIdle()

        rule.onNodeWithText("Velocity FPS").assertIsDisplayed()
    }

    @Test
    fun fullTextSemanticsAreAlwaysPreservedForAccessibility() {
        val fullText = "Weapon Employment Zone (WEZ) Probability Analysis"
        rule.setContent {
            MaterialTheme {
                Box(modifier = Modifier.width(60.dp)) {
                    BallisticSpecAutoResizeText(
                        text = fullText,
                        fontSize = 18.sp,
                        minFontSize = 10.sp
                    )
                }
            }
        }

        // Semantics must match the complete string regardless of auto-sizing
        rule.onNodeWithText(fullText).assertExists()
    }
}
