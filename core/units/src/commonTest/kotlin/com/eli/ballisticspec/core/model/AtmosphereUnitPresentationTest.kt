package com.eli.ballisticspec.core.model

import kotlin.test.Test
import kotlin.test.assertEquals

class AtmosphereUnitPresentationTest {
    @Test
    fun formatsPressureLabelsAcrossAllUnits() {
        assertEquals("1013.25 hPa", atmospherePressureLabel(1013.25f, PressureUnit.HECTOPASCALS))
        assertEquals("29.92 inHg", atmospherePressureLabel(1013.25f, PressureUnit.INCHES_OF_MERCURY))
        assertEquals("760.00 mmHg", atmospherePressureLabel(1013.25f, PressureUnit.MILLIMETERS_OF_MERCURY))
        assertEquals("14.70 psi", atmospherePressureLabel(1013.25f, PressureUnit.POUNDS_PER_SQUARE_INCH))

        assertEquals("950.00 hPa", atmospherePressureLabel(950.0f, PressureUnit.HECTOPASCALS))
        assertEquals("28.05 inHg", atmospherePressureLabel(950.0f, PressureUnit.INCHES_OF_MERCURY))
        assertEquals("712.56 mmHg", atmospherePressureLabel(950.0f, PressureUnit.MILLIMETERS_OF_MERCURY))
        assertEquals("13.78 psi", atmospherePressureLabel(950.0f, PressureUnit.POUNDS_PER_SQUARE_INCH))
    }

    @Test
    fun formatsTemperatureLabelsWithRoundedIntegers() {
        assertEquals("0\u00B0C", atmosphereTemperatureLabel(0f, TemperatureUnit.CELSIUS))
        assertEquals("32\u00B0F", atmosphereTemperatureLabel(0f, TemperatureUnit.FAHRENHEIT))
        assertEquals("15\u00B0C", atmosphereTemperatureLabel(15f, TemperatureUnit.CELSIUS))
        assertEquals("59\u00B0F", atmosphereTemperatureLabel(15f, TemperatureUnit.FAHRENHEIT))
        assertEquals("-10\u00B0C", atmosphereTemperatureLabel(-10f, TemperatureUnit.CELSIUS))
        assertEquals("14\u00B0F", atmosphereTemperatureLabel(-10f, TemperatureUnit.FAHRENHEIT))
        assertEquals("21\u00B0C", atmosphereTemperatureLabel(20.6f, TemperatureUnit.CELSIUS))
    }

    @Test
    fun formatsAltitudeLabelsAcrossMetersAndFeet() {
        assertEquals("0 m", atmosphereAltitudeLabel(0f, AltitudeUnit.METERS))
        assertEquals("0 ft", atmosphereAltitudeLabel(0f, AltitudeUnit.FEET))
        assertEquals("1000 m", atmosphereAltitudeLabel(1000f, AltitudeUnit.METERS))
        assertEquals("3281 ft", atmosphereAltitudeLabel(1000f, AltitudeUnit.FEET))
        assertEquals("-100 m", atmosphereAltitudeLabel(-100f, AltitudeUnit.METERS))
        assertEquals("-328 ft", atmosphereAltitudeLabel(-100f, AltitudeUnit.FEET))
    }
}
