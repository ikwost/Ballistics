package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Literal presentation fixtures through actual Run; no simulated probability/variance claim. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WezVarianceSummaryPresentationTest {
    @get:Rule val rule = createComposeRule()
    @Test fun windTokenShowsLabel() = factor("wez_variance_wind", "Wind")
    @Test fun cantTokenShowsLabel() = factor("wez_variance_cant", "Cant")
    @Test fun precisionTokenShowsLabel() = factor("wez_variance_precision", "Rifle precision")
    @Test fun azimuthTokenShowsLabel() = factor("wez_variance_azimuth", "Azimuth")
    @Test fun rangeTokenShowsLabel() = factor("wez_variance_range", "Range")
    @Test fun muzzle_velocityTokenShowsLabel() = factor("wez_variance_muzzle_velocity", "Muzzle velocity")
    @Test fun dragTokenShowsLabel() = factor("wez_variance_drag", "Drag")
    @Test fun temperatureTokenShowsLabel() = factor("wez_variance_temperature", "Temperature")
    @Test fun pressureTokenShowsLabel() = factor("wez_variance_pressure", "Pressure")
    @Test fun inclinationTokenShowsLabel() = factor("wez_variance_inclination", "Inclination")
    @Test fun noneTokenShowsLabel() = factor("wez_variance_none", "None")
    @Test fun legacyWindShowsLabel() = factor("Wind Speed & Direction Estimation", "Wind")
    @Test fun legacyRangeShowsLabel() = factor("Target Distance Uncertainty", "Range")
    @Test fun legacyPrecisionShowsLabel() = factor("Rifle Mechanical Cone of Fire", "Rifle precision")
    @Test fun legacyVelocityShowsLabel() = factor("Muzzle Velocity Variation (ES/SD)", "Muzzle velocity")
    @Test fun unknownLegacyTextRemainsVisible() = runFixture("Legacy factor text") { visible("Legacy factor text") }
    @Test fun horizontalCaptionAndUnsampledAngleNote() = runFixture("wez_variance_wind", rtl = true) {
        rule.onNodeWithText("H-Pareto").performScrollTo().performClick()
        visible("Horizontal modeled variance")
        visible("Wind angle uncertainty is not sampled.")
    }
    @Test fun verticalCaptionAndMissingCantComponentNote() = runFixture("wez_variance_cant", rtl = true) {
        rule.onNodeWithText("V-Pareto").performScrollTo().performClick()
        visible("Shown vertical variance components")
        visible("Cant contributes to total vertical variance but has no displayed component. Shown components may total less than 100 percent.")
    }
    @Test fun fixedClickBiasExclusionNote() = runFixture("wez_variance_none", rtl = true) {
        visible("Fixed click bias is excluded from variance.")
    }
    private fun factor(input: String, expected: String) = runFixture(input) {
        visible(expected)
        visible("Largest modeled variance source")
        rule.onNodeWithText(input).assertDoesNotExist()
    }
    private fun visible(text: String) { rule.onNodeWithText(text).performScrollTo().assertIsDisplayed() }
    private fun runFixture(factor: String, rtl: Boolean = false, assertion: () -> Unit) {
        val prior = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            val state = mutableStateOf<WezSimulationResult?>(null)
            var requests = 0
            rule.setContent {
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    MaterialTheme {
                        WezSimulationSheet(state.value, { _, _ ->
                            requests++
                            state.value = WezSimulationResult(hitsCount=0,hitProbabilityPercent=0f,
                                dangerSpaceMeters=0f,primaryMissFactor=factor,elevationSpreadCm=0f,windageSpreadCm=0f,
                                horizontalPareto=HorizontalParetoBreakdown(windSpeedPercent=100f),
                                verticalPareto=VerticalParetoBreakdown(muzzleVelocityPercent=50f))
                        }, {})
                    }
                }
            }
            rule.onNodeWithText("Hit Probability:", substring=true).assertDoesNotExist()
            rule.onNodeWithText("Run 1,000-Shot Monte Carlo WEZ").performScrollTo().performClick()
            rule.waitForIdle()
            assertEquals(1, requests)
            assertion()
        } finally { Locale.setDefault(prior) }
    }
}
