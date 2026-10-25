package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor
import com.eli.ballisticspec.ui.favorites.util.ProfileEnvironmentUnitEditor.Field.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileEnvironmentUnitEditorTest {
    private class Fixture(scope: TestScope) {
        val source = MutableStateFlow(AddEditProfileUiState())
        val settings = MutableStateFlow(UserSettings())
        val commits = mutableListOf<Pair<ProfileEnvironmentUnitEditor.Field, String>>()
        var reentrant: (() -> Unit)? = null
        val editor = ProfileEnvironmentUnitEditor(source, settings, scope.backgroundScope) { field, text ->
            commits += field to text
            source.value = when (field) {
                TEMPERATURE -> source.value.copy(zeroTemperatureCelsius = text)
                POWDER_TEMPERATURE -> source.value.copy(zeroPowderTempCelsius = text)
                PRESSURE -> source.value.copy(zeroPressureHpa = text)
                CROSSWIND -> source.value.copy(zeroCrosswindMps = text)
            }
            reentrant?.invoke()
        }
        fun value(field: ProfileEnvironmentUnitEditor.Field) = editor.state.value.getValue(field)
        fun edit(field: ProfileEnvironmentUnitEditor.Field, raw: String) = value(field).let { editor.edit(field, raw, it.unit, it.generation) }
        fun canonical(field: ProfileEnvironmentUnitEditor.Field) = ProfileEnvironmentUnitEditor.canonical(source.value, field)
    }
    @Test fun settingsFormatWithoutCanonicalWrites() = runTest {
        val f = Fixture(this); runCurrent()
        assertEquals("59", f.value(TEMPERATURE).text)
        assertEquals("59", f.value(POWDER_TEMPERATURE).text)
        assertEquals(29.92126, f.value(PRESSURE).text.toDouble(), .0001)
        assertEquals("15.0", f.canonical(TEMPERATURE)); assertTrue(f.commits.isEmpty())
    }
    @Test fun everyUnitConvertsSignedValuesIndependently() = runTest {
        val f = Fixture(this); runCurrent()
        f.edit(TEMPERATURE, "68"); f.edit(POWDER_TEMPERATURE, "86")
        assertEquals(20.0, f.canonical(TEMPERATURE).toDouble(), .00001)
        assertEquals(30.0, f.canonical(POWDER_TEMPERATURE).toDouble(), .00001)
        val pressure = listOf(PressureUnit.HECTOPASCALS to "1000", PressureUnit.INCHES_OF_MERCURY to "29.529983", PressureUnit.MILLIMETERS_OF_MERCURY to "750.0617", PressureUnit.POUNDS_PER_SQUARE_INCH to "14.50377")
        for ((unit, raw) in pressure) {
            f.settings.value = f.settings.value.copy(pressureUnit = unit); runCurrent(); f.edit(PRESSURE, raw)
            assertEquals(1000.0, f.canonical(PRESSURE).toDouble(), .01)
        }
        val winds = listOf(WindSpeedUnit.METERS_PER_SECOND to "-10", WindSpeedUnit.MILES_PER_HOUR to "-22.369363", WindSpeedUnit.KNOTS to "-19.438445", WindSpeedUnit.KILOMETERS_PER_HOUR to "-36")
        for ((unit, raw) in winds) {
            f.settings.value = f.settings.value.copy(windSpeedUnit = unit); runCurrent(); f.edit(CROSSWIND, raw)
            assertEquals(-10.0, f.canonical(CROSSWIND).toDouble(), .0001)
        }
    }
    @Test fun rapidEditsAndDisplayEchoPreserveCanonicalAndRaw() = runTest {
        val f = Fixture(this); runCurrent()
        val initial = f.source.value
        for (field in ProfileEnvironmentUnitEditor.Field.entries) f.edit(field, f.value(field).text)
        assertEquals(initial, f.source.value); assertTrue(f.commits.isEmpty())
        f.edit(TEMPERATURE, "6"); f.edit(TEMPERATURE, "68."); runCurrent()
        assertEquals("68.", f.value(TEMPERATURE).text); assertEquals(20.0, f.canonical(TEMPERATURE).toDouble(), .00001)
    }
    @Test fun staleUnitsAndSameValueResetCallbacksAreRejected() = runTest {
        val f = Fixture(this); runCurrent(); val old = f.value(TEMPERATURE)
        f.settings.value = f.settings.value.copy(temperatureUnit = TemperatureUnit.CELSIUS); runCurrent()
        f.editor.edit(TEMPERATURE, "50", old.unit, old.generation); assertTrue(f.commits.isEmpty())
        val before = f.value(TEMPERATURE); f.editor.reset()
        f.editor.edit(TEMPERATURE, "50", before.unit, before.generation); assertTrue(f.commits.isEmpty())
    }
    @Test fun invalidAndOutOfRangeInputCannotRetainOrAcquireValidCanonical() = runTest {
        val f = Fixture(this); runCurrent()
        for (field in ProfileEnvironmentUnitEditor.Field.entries) {
            for (raw in listOf("", "-", ".", "NaN", "Infinity", "1e9999", "999999", "-999999")) {
                f.edit(field, raw)
                assertEquals(raw, f.value(field).text)
                val canonical = f.canonical(field).toDoubleOrNull()
                assertTrue("$field / $raw", canonical == null || !canonical.isFinite() || when (field) {
                    TEMPERATURE -> canonical !in -50.0..60.0
                    POWDER_TEMPERATURE -> canonical !in -50.0..70.0
                    PRESSURE -> canonical !in 300.0..1100.0
                    CROSSWIND -> canonical !in -45.0..45.0
                })
            }
        }
    }
    @Test fun invalidCanonicalCommitsBeforeRawPublication() = runTest {
        val f = Fixture(this); runCurrent(); var observed: String? = null
        val observer = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            f.editor.state.collect { if (it.getValue(PRESSURE).text == ".") observed = f.canonical(PRESSURE) }
        }
        f.edit(PRESSURE, "."); assertEquals(".", observed); observer.cancel()
    }
    @Test fun reentrantResetOwnsItsGenerationAndFormattedText() = runTest {
        val f = Fixture(this); runCurrent(); val before = f.value(TEMPERATURE)
        f.reentrant = { f.editor.reset() }; f.edit(TEMPERATURE, "68."); runCurrent()
        assertEquals("68", f.value(TEMPERATURE).text); assertNotEquals(before.generation, f.value(TEMPERATURE).generation)
    }
}
