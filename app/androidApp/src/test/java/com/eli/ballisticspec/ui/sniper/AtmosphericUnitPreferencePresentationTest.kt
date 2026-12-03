package com.eli.ballisticspec.ui.sniper

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.AtmosphericSensorSheet
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AtmosphericUnitPreferencePresentationTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var priorLocale: Locale
    @Before fun german() { priorLocale = Locale.getDefault(); Locale.setDefault(Locale.GERMANY) }
    @After fun restore() { Locale.setDefault(priorLocale) }

    @Test fun selectedReadoutsReplaceLiveWhileSlidersAndCallbacksStayCanonical() {
        val temperature = mutableStateOf(TemperatureUnit.FAHRENHEIT)
        val pressure = mutableStateOf(PressureUnit.INCHES_OF_MERCURY)
        val altitude = mutableStateOf(AltitudeUnit.FEET)
        val pressureEvents = mutableListOf<Float>()
        val temperatureEvents = mutableListOf<Float>()
        val atmosphere = AtmosphericConditions(temperatureCelsius = 20f, stationPressureHpa = 1013.25f,
            densityAltitudeMeters = 1000f)
        rule.setContent { MaterialTheme {
            AtmosphericSensorSheet(atmosphere, SniperTargetInput(), true, false, false, null,
                {}, {}, {}, pressureEvents::add, temperatureEvents::add, {}, {}, {},
                temperatureUnit = temperature.value, pressureUnit = pressure.value, altitudeUnit = altitude.value)
        } }
        val pressures = mapOf(PressureUnit.INCHES_OF_MERCURY to "29.92 inHg",
            PressureUnit.HECTOPASCALS to "1013.25 hPa", PressureUnit.MILLIMETERS_OF_MERCURY to "760.00 mmHg",
            PressureUnit.POUNDS_PER_SQUARE_INCH to "14.70 psi")
        for (t in TemperatureUnit.entries) for (p in PressureUnit.entries) for (a in AltitudeUnit.entries) {
            rule.runOnIdle { temperature.value = t; pressure.value = p; altitude.value = a }
            rule.onNodeWithText(pressures.getValue(p)).assertExists()
            rule.onNodeWithText(if (t == TemperatureUnit.CELSIUS) "20°C" else "68°F").assertExists()
            rule.onNodeWithText("Density Altitude (DA): ${if (a == AltitudeUnit.METERS) "1000 m" else "3281 ft"}").assertExists()
            val sliders = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            sliders[0].performSemanticsAction(SemanticsActions.SetProgress) { it(900f) }
            sliders[1].performSemanticsAction(SemanticsActions.SetProgress) { it(25f) }
            rule.runOnIdle {
                assertEquals(900f, pressureEvents.last(), 0f)
                assertEquals(25f, temperatureEvents.last(), 0f)
                val nodes = sliders.fetchSemanticsNodes()
                assertEquals(600f..1100f, nodes[0].config[SemanticsProperties.ProgressBarRangeInfo].range)
                assertEquals(-20f..50f, nodes[1].config[SemanticsProperties.ProgressBarRangeInfo].range)
            }
        }
        rule.runOnIdle { assertEquals(16, pressureEvents.size); assertEquals(16, temperatureEvents.size) }
    }
}