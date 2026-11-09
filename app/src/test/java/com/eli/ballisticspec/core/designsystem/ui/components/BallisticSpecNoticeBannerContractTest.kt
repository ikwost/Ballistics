package com.eli.ballisticspec.core.designsystem.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h1600dp-mdpi")
class BallisticSpecNoticeBannerContractTest {
    @get:Rule val rule = createComposeRule()

    @Test fun legacyAndNewCallFormsCompileAndNestedActionsStayIndependent() {
        var outer = 0
        var inner = 0
        val appearance = BallisticSpecNoticeBannerAppearance(Color.White, Color.Black, Color.Red, Color.Blue, Color.Green)
        rule.setContent {
            MaterialTheme {
                Column {
                    BallisticSpecNoticeBanner("Positional", Modifier, "Details", BallisticIcons.CheckCircle,
                        BallisticSpecNoticeBannerVariant.WARNING, null, null, null, null)
                    BallisticSpecNoticeBanner(title = "Named", variant = BallisticSpecNoticeBannerVariant.ERROR)
                    BallisticSpecNoticeBanner("Legacy trailing") { outer++ }
                    BallisticSpecNoticeBanner("Explicit", appearance, modifier = Modifier.testTag("outer"),
                        buttonText = "Inner", onButtonClick = { inner++ }) { outer++ }
                }
            }
        }
        rule.onNodeWithText("Inner").performClick()
        rule.runOnIdle { assertEquals(1, inner); assertEquals(0, outer) }
        rule.onNodeWithTag("outer").performTouchInput { click() }
        rule.runOnIdle { assertEquals(1, inner); assertEquals(1, outer) }
        rule.onNodeWithText("Legacy trailing").performClick()
        rule.runOnIdle { assertEquals(2, outer) }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun customColorsBorderShapeIconBackgroundAndTextRolesAreIndependent() {
        val container = Color(0xFF202020)
        val border = Color.Red
        val icon = Color.Green
        val title = Color.Blue
        val subtitle = Color.Yellow
        val iconBackground = Color.Magenta
        rule.setContent {
            MaterialTheme {
                BallisticSpecNoticeBanner(
                    title = "Title", subtitle = "Subtitle", modifier = Modifier.width(320.dp).testTag("banner"),
                    appearance = BallisticSpecNoticeBannerAppearance(container, border, icon, title, subtitle,
                        iconContainerColor = iconBackground, shape = RectangleShape, borderWidth = 4.dp)
                )
            }
        }
        rule.mainClock.advanceTimeBy(1500)
        val pixels = rule.onNodeWithTag("banner").captureToImage().toPixelMap()
        assertEquals(border, pixels[1, 1])
        assertEquals(container, pixels[pixels.width - 8, 8])
        for (expected in listOf(icon, title, subtitle, iconBackground)) {
            assertTrue("Missing independently assigned color $expected", (0 until pixels.width).any { x ->
                (0 until pixels.height).any { y ->
                    val c = pixels[x, y]
                    kotlin.math.abs(c.red - expected.red) < 0.12f &&
                        kotlin.math.abs(c.green - expected.green) < 0.12f &&
                        kotlin.math.abs(c.blue - expected.blue) < 0.12f
                }
            })
        }
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun legacyVariantsKeepTheirContainerColors() {
        val current = mutableStateOf(BallisticSpecNoticeBannerVariant.PRIMARY)
        val scheme = lightColorScheme(primaryContainer = Color.Red, surfaceContainerHigh = Color.Green,
            tertiaryContainer = Color.Blue, errorContainer = Color.Yellow)
        rule.setContent {
            MaterialTheme(colorScheme = scheme) {
                BallisticSpecNoticeBanner("Legacy", modifier = Modifier.width(320.dp).testTag("banner"),
                    variant = current.value)
            }
        }
        for ((variant, expected) in listOf(
            BallisticSpecNoticeBannerVariant.PRIMARY to Color.Red,
            BallisticSpecNoticeBannerVariant.SURFACE to Color.Green,
            BallisticSpecNoticeBannerVariant.WARNING to Color.Blue,
            BallisticSpecNoticeBannerVariant.ERROR to Color.Yellow
        )) {
            rule.runOnIdle { current.value = variant }
            val pixels = rule.onNodeWithTag("banner").captureToImage().toPixelMap()
            assertEquals("Container for $variant", expected, pixels[pixels.width - 16, pixels.height / 2])
        }
    }
}
