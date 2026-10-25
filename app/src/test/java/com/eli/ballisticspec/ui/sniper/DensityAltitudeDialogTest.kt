package com.eli.ballisticspec.ui.sniper

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import com.eli.ballisticspec.feature.sniper.ui.components.DensityAltitudeDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DensityAltitudeDialogTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun dialogDoesNotClaimHumidityIndependentComputedStationPressure() {
        composeRule.setContent {
            DensityAltitudeDialog(
                initialDaFeet = 0f,
                initialTempCelsius = 30f,
                temperatureUnit = com.eli.ballisticspec.core.model.TemperatureUnit.FAHRENHEIT,
                altitudeUnit = com.eli.ballisticspec.core.model.AltitudeUnit.FEET,
                onDismiss = {},
                onApply = { _, _ -> }
            )
        }
        composeRule.onNodeWithText("COMPUTED STATION PRESSURE").assertDoesNotExist()
        composeRule.onNodeWithText(
            "Inverts the barometric formula to compute true station pressure from desired Density Altitude and ambient temperature."
        ).assertDoesNotExist()
    }

    @Test fun legacyInitialDraftsRemainSelectableWithinVisibleSliderBounds() {
        composeRule.setContent {
            DensityAltitudeDialog(
                initialDaFeet = 20_000f,
                initialTempCelsius = 60f,
                temperatureUnit = com.eli.ballisticspec.core.model.TemperatureUnit.FAHRENHEIT,
                altitudeUnit = com.eli.ballisticspec.core.model.AltitudeUnit.FEET,
                onDismiss = {},
                onApply = { _, _ -> }
            )
        }
        composeRule.onNodeWithText("20000 ft").assertExists()
        composeRule.onNodeWithText("140°F").assertExists()
        val sliders = composeRule.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)
        ).fetchSemanticsNodes()
        org.junit.Assert.assertEquals(2, sliders.size)
        org.junit.Assert.assertEquals(20_000f, sliders[0].config[SemanticsProperties.ProgressBarRangeInfo].range.endInclusive, 0.001f)
        org.junit.Assert.assertEquals(60f, sliders[1].config[SemanticsProperties.ProgressBarRangeInfo].range.endInclusive, 0.001f)
    }

    @Test fun nonfiniteInitialDraftsDoNotEnableApplyWithoutUserEdits() {
        composeRule.setContent {
            DensityAltitudeDialog(
                initialDaFeet = Float.NaN,
                initialTempCelsius = Float.POSITIVE_INFINITY,
                temperatureUnit = com.eli.ballisticspec.core.model.TemperatureUnit.FAHRENHEIT,
                altitudeUnit = com.eli.ballisticspec.core.model.AltitudeUnit.FEET,
                onDismiss = {},
                onApply = { _, _ -> }
            )
        }
        composeRule.onNodeWithText("0 ft").assertExists()
        composeRule.onNodeWithText("59°F").assertExists()
        composeRule.onNodeWithText("Apply to Environment").assertIsNotEnabled()
    }
}
