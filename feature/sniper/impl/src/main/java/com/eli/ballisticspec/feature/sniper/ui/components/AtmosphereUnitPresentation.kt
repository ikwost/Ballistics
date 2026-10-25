package com.eli.ballisticspec.feature.sniper.ui.components

import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.UnitConverterUtil
import java.util.Locale
import kotlin.math.roundToInt

// Presentation only: sliders and domain inputs keep their canonical units.
internal fun atmospherePressureLabel(hpa: Float, unit: PressureUnit): String {
    val inHg = UnitConverterUtil.hpaToInHg(hpa)
    val value = when (unit) {
        PressureUnit.HECTOPASCALS -> hpa
        PressureUnit.INCHES_OF_MERCURY -> inHg
        PressureUnit.MILLIMETERS_OF_MERCURY -> UnitConverterUtil.inHgToMmHg(inHg)
        PressureUnit.POUNDS_PER_SQUARE_INCH -> UnitConverterUtil.inHgToPsi(inHg)
    }
    return String.format(Locale.US, "%.2f %s", value, unit.symbol)
}

internal fun atmosphereTemperatureLabel(celsius: Float, unit: TemperatureUnit): String {
    val value = if (unit == TemperatureUnit.CELSIUS) celsius else UnitConverterUtil.celsiusToFahrenheit(celsius)
    return "${value.roundToInt()}${unit.symbol}"
}

internal fun atmosphereAltitudeLabel(meters: Float, unit: AltitudeUnit): String {
    val value = if (unit == AltitudeUnit.METERS) meters else UnitConverterUtil.metersToFeet(meters)
    return "${value.roundToInt()} ${unit.symbol}"
}