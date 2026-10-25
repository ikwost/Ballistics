package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.DensityAltitudeDialog
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DensityAltitudeUnitPreferenceTest {
    @get:Rule val rule = createComposeRule()

    @Test fun mixedUnitsAndLiveReplacementPreserveEditedCanonicalDraftAndApply() {
        val temperature = mutableStateOf(TemperatureUnit.FAHRENHEIT)
        val altitude = mutableStateOf(AltitudeUnit.METERS)
        val applied = mutableListOf<Pair<Float, Float>>()
        rule.setContent { MaterialTheme {
            DensityAltitudeDialog(0f, 20f, onDismiss = {}, onApply = { da, temp -> applied.add(da to temp) },
                temperatureUnit = temperature.value, altitudeUnit = altitude.value)
        } }
        rule.onNodeWithText("0 m").assertExists()
        rule.onNodeWithText("68°F").assertExists()
        val sliders = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        sliders[0].performSemanticsAction(SemanticsActions.SetProgress) { it(10000f) }
        sliders[1].performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        rule.onNodeWithText("3048 m").assertExists()
        rule.onNodeWithText("86°F").assertExists()
        rule.runOnIdle { temperature.value = TemperatureUnit.CELSIUS; altitude.value = AltitudeUnit.FEET }
        rule.onNodeWithText("10000 ft").assertExists()
        rule.onNodeWithText("30°C").assertExists()
        val nodes = sliders.fetchSemanticsNodes()
        assertEquals(-2000f..20000f, nodes[0].config[SemanticsProperties.ProgressBarRangeInfo].range)
        assertEquals(-40f..60f, nodes[1].config[SemanticsProperties.ProgressBarRangeInfo].range)
        assertEquals(10000f, nodes[0].config[SemanticsProperties.ProgressBarRangeInfo].current, 0f)
        assertEquals(30f, nodes[1].config[SemanticsProperties.ProgressBarRangeInfo].current, 0f)
        rule.runOnIdle { assertTrue(applied.isEmpty()) }
        rule.onNodeWithText("Apply to Environment").performClick()
        rule.runOnIdle { assertEquals(listOf(3048f to 30f), applied) }
    }

    @Test fun invalidInitialInputsStayInertUntilEachSliderEditedAcrossPreferenceReplacement() {
        val temperature = mutableStateOf(TemperatureUnit.FAHRENHEIT)
        val altitude = mutableStateOf(AltitudeUnit.METERS)
        val applied = mutableListOf<Pair<Float, Float>>()
        rule.setContent { MaterialTheme {
            DensityAltitudeDialog(Float.NaN, Float.POSITIVE_INFINITY, onDismiss = {},
                onApply = { da, temp -> applied.add(da to temp) },
                temperatureUnit = temperature.value, altitudeUnit = altitude.value)
        } }
        rule.onNodeWithText("Apply to Environment").assertIsNotEnabled()
        val sliders = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
        sliders[1].performSemanticsAction(SemanticsActions.SetProgress) { it(20f) }
        rule.runOnIdle { temperature.value = TemperatureUnit.CELSIUS; altitude.value = AltitudeUnit.FEET }
        rule.onNodeWithText("20°C").assertExists()
        rule.onNodeWithText("Apply to Environment").assertIsNotEnabled()
        sliders[0].performSemanticsAction(SemanticsActions.SetProgress) { it(1000f) }
        rule.onNodeWithText("Apply to Environment").performClick()
        rule.runOnIdle { assertEquals(listOf(304.80002f to 20f), applied) }
    }
}