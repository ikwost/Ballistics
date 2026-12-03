package com.eli.ballisticspec.ui.favorites

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.components.BallisticSniperZeroSection
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor.Field.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "en")
class BallisticSniperZeroUnitFieldTest {
    @get:Rule val rule = createComposeRule()
    private val source = MutableStateFlow(AddEditProfileUiState())
    private val settings = MutableStateFlow(UserSettings())
    private val commits = mutableListOf<Pair<ProfileEnvironmentUnitEditor.Field, String>>()
    private fun content() {
        rule.setContent {
            val scope = rememberCoroutineScope()
            val editor = remember { ProfileEnvironmentUnitEditor(source, settings, scope) { field, text ->
                commits += field to text
                source.value = when (field) {
                    TEMPERATURE -> source.value.copy(zeroTemperatureCelsius = text)
                    POWDER_TEMPERATURE -> source.value.copy(zeroPowderTempCelsius = text)
                    PRESSURE -> source.value.copy(zeroPressureHpa = text)
                    CROSSWIND -> source.value.copy(zeroCrosswindMps = text)
                }
            } }
            val fields by editor.state.collectAsState()
            val form by source.collectAsState()
            val temperature = fields.getValue(TEMPERATURE)
            val powder = fields.getValue(POWDER_TEMPERATURE)
            val pressure = fields.getValue(PRESSURE)
            val crosswind = fields.getValue(CROSSWIND)
            MaterialTheme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    BallisticSniperZeroSection(
                        zeroTemperatureCelsius = temperature.text, temperatureUnit = temperature.symbol,
                        onZeroTemperatureChange = { editor.edit(TEMPERATURE,it,temperature.unit,temperature.generation) },
                        zeroPressureHpa = pressure.text, pressureUnit = pressure.symbol,
                        onZeroPressureChange = { editor.edit(PRESSURE,it,pressure.unit,pressure.generation) },
                        zeroPressureErrorMessage = if (form.zeroPressureHpa == ".") "Invalid pressure" else null,
                        zeroRelativeHumidityPercent = "50", onZeroRelativeHumidityChange = {},
                        zeroPowderTempCelsius = powder.text, powderTemperatureUnit = powder.symbol,
                        onZeroPowderTempChange = { editor.edit(POWDER_TEMPERATURE,it,powder.unit,powder.generation) },
                        zeroLookAngleDegrees = "0", onZeroLookAngleChange = {},
                        zeroAzimuthDegrees = "0", onZeroAzimuthChange = {},
                        zeroCrosswindMps = crosswind.text, crosswindUnit = crosswind.symbol,
                        onZeroCrosswindChange = { editor.edit(CROSSWIND,it,crosswind.unit,crosswind.generation) },
                        zeroOffsetElevationCm = "0", onZeroOffsetElevationChange = {},
                        zeroOffsetWindageCm = "0", onZeroOffsetWindageChange = {})
                }
            }
        }
        rule.waitForIdle()
    }
    private fun field(label: String) = rule.onNode(hasSetTextAction() and hasText(label))
    @Test fun suffixesAndValuesReactToIndependentPreferencesWithoutCommits() {
        content()
        field("Zero Temperature").assertTextContains("59°F")
        field("Zero Powder Temperature").assertTextContains("59°F")
        field("Zero Station Pressure").assertTextContains("inHg", substring = true)
        field("Zero Crosswind").assertTextContains("0 mph")
        rule.runOnIdle { settings.value = settings.value.copy(temperatureUnit = TemperatureUnit.CELSIUS,
            pressureUnit = PressureUnit.POUNDS_PER_SQUARE_INCH, windSpeedUnit = WindSpeedUnit.KNOTS) }
        field("Zero Temperature").assertTextContains("15.0°C")
        field("Zero Powder Temperature").assertTextContains("15.0°C")
        field("Zero Station Pressure").assertTextContains("psi", substring = true)
        field("Zero Crosswind").assertTextContains("0 kn")
        rule.runOnIdle { assertEquals("1013.25", source.value.zeroPressureHpa); assertTrue(commits.isEmpty()) }
    }
    @Test fun actualFieldsRetainTrailingDecimalsAndSignedConvertedEdits() {
        content(); field("Zero Temperature").performTextReplacement("68.")
        field("Zero Powder Temperature").performTextReplacement("86.")
        field("Zero Crosswind").performScrollTo().performTextReplacement("-10.")
        field("Zero Crosswind").assertTextContains("-10.")
        rule.runOnIdle {
            assertEquals(20.0, source.value.zeroTemperatureCelsius.toDouble(), .00001)
            assertEquals(30.0, source.value.zeroPowderTempCelsius.toDouble(), .00001)
            assertEquals(-4.4704, source.value.zeroCrosswindMps.toDouble(), .000001)
        }
    }
    @Test fun nonUsLocaleStillDisplaysParseableDecimalPointAndNormalizesCommaEdit() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY); content()
            field("Zero Station Pressure").performTextReplacement("29,53")
            field("Zero Station Pressure").assertTextContains("29.53")
            rule.runOnIdle { assertEquals(1000.0006, source.value.zeroPressureHpa.toDouble(), .002) }
        } finally { Locale.setDefault(previous) }
    }
    @Test fun incompletePressureRemainsVisibleAndInvalidCanonicalIsPublished() {
        content(); field("Zero Station Pressure").performTextReplacement(".")
        field("Zero Station Pressure").assertTextContains(".")
        rule.onNodeWithText("Invalid pressure", substring = true).assertExists()
        rule.runOnIdle { assertEquals(".", source.value.zeroPressureHpa) }
    }
}
