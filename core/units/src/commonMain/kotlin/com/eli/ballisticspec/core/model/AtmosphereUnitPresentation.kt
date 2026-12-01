package com.eli.ballisticspec.core.model

import kotlin.math.roundToInt

// Presentation formatting helpers: sliders and domain inputs keep their canonical units.
fun atmospherePressureLabel(hpa: Float, unit: PressureUnit): String {
    val inHg = PhysicalUnitConversions.hpaToInHg(hpa)
    val value = when (unit) {
        PressureUnit.HECTOPASCALS -> hpa
        PressureUnit.INCHES_OF_MERCURY -> inHg
        PressureUnit.MILLIMETERS_OF_MERCURY -> PhysicalUnitConversions.inHgToMmHg(inHg)
        PressureUnit.POUNDS_PER_SQUARE_INCH -> PhysicalUnitConversions.inHgToPsi(inHg)
    }
    return "${PortableDecimalFormatter.formatFixedUs(value.toDouble(), 2)} ${unit.symbol}"
}

fun atmosphereTemperatureLabel(celsius: Float, unit: TemperatureUnit): String {
    val value = if (unit == TemperatureUnit.CELSIUS) {
        celsius
    } else {
        PhysicalUnitConversions.celsiusToFahrenheit(celsius)
    }
    return "${value.roundToInt()}${unit.symbol}"
}

fun atmosphereAltitudeLabel(meters: Float, unit: AltitudeUnit): String {
    val value = if (unit == AltitudeUnit.METERS) {
        meters
    } else {
        PhysicalUnitConversions.metersToFeet(meters)
    }
    return "${value.roundToInt()} ${unit.symbol}"
}
