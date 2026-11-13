package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.WindBracket
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.feature.sniper.ui.*
import com.eli.ballisticspec.feature.sniper.ui.components.WindRoseDial
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w400dp-h1400dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WindSpeedPreferencePresentationTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var priorLocale: Locale
    private val wind = WindBracket(speedAverageMps = 4.5f, speedGustMps = 6.3f)
    private val values = mapOf(
        WindSpeedUnit.MILES_PER_HOUR to ("10.1" to "14.1"),
        WindSpeedUnit.METERS_PER_SECOND to ("4.5" to "6.3"),
        WindSpeedUnit.KNOTS to ("8.7" to "12.2"),
        WindSpeedUnit.KILOMETERS_PER_HOUR to ("16.2" to "22.7")
    )
    @Before fun germanDefault() { priorLocale = Locale.getDefault(); Locale.setDefault(Locale.GERMANY) }
    @After fun restoreLocale() { Locale.setDefault(priorLocale) }

    private fun assertReadouts(unit: WindSpeedUnit) {
        val (average, gust) = values.getValue(unit)
        rule.onNodeWithText("$average / $gust ${unit.symbol}").assertExists()
        rule.onAllNodesWithText("$average ${unit.symbol} (Gust: $gust)").assertCountEquals(2)
    }

    private fun hud(metric: Boolean, portrait: Boolean = true) {
        val state = mutableStateOf(SniperUiState(isMetric = metric, windBracket = wind))
        var density = Float.NaN
        rule.setContent {
            val currentDensity = LocalDensity.current.density
            SideEffect { density = currentDensity }
            MaterialTheme { SniperHudScreen(state.value, {}, {}) }
        }
        val bounds = rule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue(density.isFinite() && density > 0f)
        assertEquals("actual HUD branch", portrait, bounds.width / density <= 600f)
        rule.onAllNodesWithText("10.1 mph (Gust: 14.1)")[0].performClick()
        for (unit in WindSpeedUnit.entries) {
            rule.runOnIdle { state.value = state.value.copy(windSpeedUnit = unit) }
            assertReadouts(unit)
            rule.runOnIdle {
                assertEquals(wind, state.value.windBracket)
                assertEquals(metric, state.value.isMetric)
            }
        }
    }

    @Test fun portraitMetersWithEveryIndependentWindUnitAndLiveReplacement() = hud(true)
    @Test fun portraitYardsWithEveryIndependentWindUnitAndLiveReplacement() = hud(false)
    @Test @Config(sdk = [34], qualifiers = "w1400dp-h900dp")
    fun landscapeMetersWithEveryIndependentWindUnitAndLiveReplacement() = hud(true, false)
    @Test @Config(sdk = [34], qualifiers = "w1400dp-h900dp")
    fun landscapeYardsWithEveryIndependentWindUnitAndLiveReplacement() = hud(false, false)

    @Test fun sliderProgressRemainsCanonicalInEveryUnit() {
        val unit = mutableStateOf(WindSpeedUnit.MILES_PER_HOUR)
        val emitted = mutableListOf<Pair<Float, Float>>()
        rule.setContent { MaterialTheme {
            WindRoseDial(wind, unit.value, {}, onWindSpeedChanged = { average, gust -> emitted.add(average to gust) })
        } }
        for (selected in WindSpeedUnit.entries) {
            rule.runOnIdle { unit.value = selected }
            rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
                .performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
            rule.runOnIdle { assertEquals(4f to 5.6f, emitted.last()) }
        }
        rule.runOnIdle { assertEquals(4, emitted.size) }
    }

    @Test fun lowerStoredGustIsConvertedWithoutRewritingAndNullCallbackHidesOnlyFooter() {
        val unit = mutableStateOf(WindSpeedUnit.MILES_PER_HOUR)
        val editable = mutableStateOf(true)
        rule.setContent { MaterialTheme {
            WindRoseDial(wind.copy(speedGustMps = .7f), unit.value, {},
                onWindSpeedChanged = if (editable.value) ({ _, _ -> }) else null)
        } }
        val gusts = mapOf(WindSpeedUnit.MILES_PER_HOUR to "1.6", WindSpeedUnit.METERS_PER_SECOND to "0.7",
            WindSpeedUnit.KNOTS to "1.4", WindSpeedUnit.KILOMETERS_PER_HOUR to "2.5")
        for (selected in WindSpeedUnit.entries) {
            rule.runOnIdle { unit.value = selected; editable.value = true }
            val average = values.getValue(selected).first
            val gust = gusts.getValue(selected)
            rule.onNodeWithText("$average / $gust ${selected.symbol}").assertExists()
            rule.onNodeWithText("$average ${selected.symbol} (Gust: $gust)").assertExists()
            rule.runOnIdle { editable.value = false }
            rule.onNodeWithText("$average / $gust ${selected.symbol}").assertExists()
            rule.onNodeWithText("$average ${selected.symbol} (Gust: $gust)").assertDoesNotExist()
            rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).assertDoesNotExist()
        }
    }
}
