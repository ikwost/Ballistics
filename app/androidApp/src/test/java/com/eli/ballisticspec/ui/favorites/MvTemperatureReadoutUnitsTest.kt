package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.components.BallisticAmmunitionBallisticsSection
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MvTemperatureReadoutUnitsTest {
    @get:Rule val rule = createComposeRule()
    private var temperature by mutableStateOf(TemperatureUnit.FAHRENHEIT)
    private var metric by mutableStateOf(true)
    private var nodes by mutableStateOf(listOf(MvTempNode(15f, 2800f), MvTempNode(25f, 2700f)))
    private val original = nodes.toList()
    private val added = mutableListOf<MvTempNode>()
    private val removed = mutableListOf<Int>()
    private val changes = mutableListOf<String>()
    private fun show() {
        rule.setContent { MaterialTheme {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                BallisticAmmunitionBallisticsSection(null, {}, "168", {}, ".5", {}, "800", { changes += it }, metric,
                    isMvTempTableEnabled = true, mvTempTable = nodes, temperatureUnit = temperature,
                    onAddMvTempNode = { added += it }, onRemoveMvTempNode = { removed += it })
            }
        } }
    }
    private fun row(value: String) = rule.onNodeWithText(value).performScrollTo().assertExists()
    @Test fun fahrenheitAndMetricReadoutUsesRequestedUnits() {
        show(); row("Temp: 59.0°F | Velocity: 853 m/s"); row("Temp: 77.0°F | Velocity: 823 m/s")
    }
    @Test fun reactiveUnitsKeepCanonicalNodesAndEmitNoCallbacks() {
        show(); row("Temp: 59.0°F | Velocity: 853 m/s")
        rule.runOnIdle { temperature = TemperatureUnit.CELSIUS }
        row("Temp: 15.0°C | Velocity: 853 m/s")
        rule.runOnIdle { metric = false }
        row("Temp: 15.0°C | Velocity: 2800 fps")
        rule.runOnIdle { temperature = TemperatureUnit.FAHRENHEIT }
        row("Temp: 59.0°F | Velocity: 2800 fps")
        rule.runOnIdle {
            assertEquals(original, nodes); assertTrue(added.isEmpty()); assertTrue(removed.isEmpty()); assertTrue(changes.isEmpty())
            nodes = listOf(MvTempNode(-10f, 3000f))
        }
        row("Temp: 14.0°F | Velocity: 3000 fps")
    }
    @Test fun removalIndexOrderAndMetricAddStayCanonicalAndManualVelocityEditable() {
        show()
        rule.onAllNodesWithContentDescription("Remove Node")[1].performScrollTo().performClick()
        rule.onNodeWithText("+ Add Temperature Node").performScrollTo().performClick()
        rule.onNode(hasSetTextAction() and hasText("800")).performScrollTo().assertIsEnabled().performTextReplacement("850")
        rule.runOnIdle {
            assertEquals(listOf(1), removed); assertEquals(35f, added.single().temperatureCelsius, 0f)
            assertEquals(2624.6719f, added.single().velocityFps, .001f)
            assertEquals(listOf("850"), changes); assertEquals(original, nodes)
        }
    }
    @Test fun germanLocaleKeepsDecimalPointReadout() {
        val old = Locale.getDefault()
        try { Locale.setDefault(Locale.GERMANY); show(); row("Temp: 59.0°F | Velocity: 853 m/s") }
        finally { Locale.setDefault(old) }
    }
}
