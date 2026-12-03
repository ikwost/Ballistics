package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.ui.mapper.toDesignSystemPalette
import com.eli.ballisticspec.ui.target.components.BallisticArcBanner
import com.eli.ballisticspec.ui.target.components.DigitalCoachBanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BallisticNightVisionThemeTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun eachNightVisionColorChangesActiveColorSchemeGradientAndBackground() {
        var isNightVision by mutableStateOf(true)
        var selectedColor by mutableStateOf(NightVisionColor.RED)
        var observedScheme: ColorScheme? = null
        var observedGradient: GradientColors? = null
        var observedBackground: BackgroundTheme? = null
        var observedNvActive = false

        composeRule.setContent {
            BallisticSpecTheme(
                darkTheme = true,
                nightVision = isNightVision,
                nightVisionPalette = selectedColor.toDesignSystemPalette()
            ) {
                observedScheme = MaterialTheme.colorScheme
                observedGradient = LocalGradientColors.current
                observedBackground = LocalBackgroundTheme.current
                observedNvActive = LocalNightVisionActive.current
            }
        }

        val m3DarkDefaults = darkColorScheme()
        val capturedByColor = mutableMapOf<NightVisionColor, ColorScheme>()
        val capturedGradients = mutableMapOf<NightVisionColor, GradientColors>()

        assertEquals(22, NightVisionColor.entries.size)
        assertEquals(NightVisionColor.entries.size, BallisticNightVisionPalette.entries.size)

        for (color in NightVisionColor.entries) {
            composeRule.runOnIdle {
                isNightVision = true
                selectedColor = color
            }
            composeRule.waitForIdle()

            val scheme = requireNotNull(observedScheme)
            val gradient = requireNotNull(observedGradient)
            val background = requireNotNull(observedBackground)

            assertTrue("LocalNightVisionActive should be true for $color", observedNvActive)
            assertEquals(Color.Black, scheme.background)
            assertEquals(Color.Black, scheme.surfaceContainerLowest)
            assertEquals(Color(color.hex), scheme.primary)
            assertEquals(scheme.surface, background.color)
            assertEquals(Color.Black, gradient.top)
            assertNotEquals(Color.Unspecified, scheme.errorContainer)
            assertNotEquals(Color.Unspecified, scheme.onErrorContainer)

            // Every M3 slot must be explicitly overridden away from M3 purple/light-cream dark defaults
            assertNotEquals(m3DarkDefaults.inverseSurface, scheme.inverseSurface)
            assertNotEquals(m3DarkDefaults.inverseOnSurface, scheme.inverseOnSurface)
            assertNotEquals(m3DarkDefaults.inversePrimary, scheme.inversePrimary)
            assertNotEquals(m3DarkDefaults.surfaceBright, scheme.surfaceBright)
            assertNotEquals(m3DarkDefaults.surfaceDim, scheme.surfaceDim)
            assertEquals(scheme.primary, scheme.surfaceTint)
            assertEquals(Color.Black, scheme.scrim)

            // Verify WCAG >= 4.5:1 contrast across core, container, surface, and inverse slots
            assertTrue(
                "onPrimary/primary contrast < 4.5:1 for $color",
                contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5f
            )
            assertTrue(
                "onSecondary/secondary contrast < 4.5:1 for $color",
                contrastRatio(scheme.onSecondary, scheme.secondary) >= 4.5f
            )
            assertTrue(
                "onPrimaryContainer/primaryContainer contrast < 4.5:1 for $color",
                contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f
            )
            assertTrue(
                "onPrimaryContainer/secondaryContainer contrast < 4.5:1 for $color",
                contrastRatio(scheme.onPrimaryContainer, scheme.secondaryContainer) >= 4.5f
            )
            assertTrue(
                "onSurface/surface contrast < 4.5:1 for $color",
                contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f
            )
            assertTrue(
                "onSurfaceVariant/surfaceVariant contrast < 4.5:1 for $color",
                contrastRatio(scheme.onSurfaceVariant, scheme.surfaceVariant) >= 4.5f
            )
            assertTrue(
                "inverseOnSurface/inverseSurface contrast < 4.5:1 for $color",
                contrastRatio(scheme.inverseOnSurface, scheme.inverseSurface) >= 4.5f
            )
            assertTrue(
                "inversePrimary/inverseSurface contrast < 4.5:1 for $color",
                contrastRatio(scheme.inversePrimary, scheme.inverseSurface) >= 4.5f
            )
            assertTrue(
                "onSurface/surfaceBright contrast < 4.5:1 for $color",
                contrastRatio(scheme.onSurface, scheme.surfaceBright) >= 4.5f
            )
            assertTrue(
                "onSurface/surfaceDim contrast < 4.5:1 for $color",
                contrastRatio(scheme.onSurface, scheme.surfaceDim) >= 4.5f
            )

            capturedByColor[color] = scheme
            capturedGradients[color] = gradient
        }

        // Every offered Night Vision color produces a distinct primary, surface, onSurface, inverse, and gradient
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.primary }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.surface }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.onSurface }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.primaryContainer }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.inverseSurface }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.inverseOnSurface }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.inversePrimary }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.surfaceBright }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedByColor.values.map { it.surfaceDim }.toSet().size)
        assertEquals(NightVisionColor.entries.size, capturedGradients.values.map { it.container }.toSet().size)

        // Switching Night Vision off restores standard DarkColorScheme and LocalNightVisionActive = false
        composeRule.runOnIdle { isNightVision = false }
        composeRule.waitForIdle()

        assertFalse(observedNvActive)
        assertEquals(NeonGreen, observedScheme?.primary)
        assertEquals(SurfaceDark, observedScheme?.background)
    }

    @Test
    fun secondaryTargetBannersAndBadgesComposeCleanlyUnderAllNightVisionPalettes() {
        var palette by mutableStateOf(BallisticNightVisionPalette.RED)
        composeRule.setContent {
            BallisticSpecTheme(
                darkTheme = true,
                nightVision = true,
                nightVisionPalette = palette
            ) {
                BallisticArcBanner(
                    distanceValue = 200f,
                    zeroDistanceValue = 50f,
                    distanceUnit = DistanceUnit.YARDS,
                    expectedTrajectoryOffsetInches = 1.8f,
                    measurementUnit = MeasurementUnit.INCHES
                )
                DigitalCoachBanner(
                    horizontalSpreadInches = 0.4f,
                    verticalSpreadInches = 1.4f,
                    unit = MeasurementUnit.INCHES,
                    shotCount = 5
                )
            }
        }

        for (p in BallisticNightVisionPalette.entries) {
            composeRule.runOnIdle { palette = p }
            composeRule.waitForIdle()
        }
    }

    private fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = foreground.luminance()
        val l2 = background.luminance()
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
