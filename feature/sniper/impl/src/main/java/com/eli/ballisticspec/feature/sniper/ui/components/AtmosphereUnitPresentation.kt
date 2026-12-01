package com.eli.ballisticspec.feature.sniper.ui.components

import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.atmosphereAltitudeLabel as sharedAtmosphereAltitudeLabel
import com.eli.ballisticspec.core.model.atmospherePressureLabel as sharedAtmospherePressureLabel
import com.eli.ballisticspec.core.model.atmosphereTemperatureLabel as sharedAtmosphereTemperatureLabel

// Presentation only: sliders and domain inputs keep their canonical units.
internal fun atmospherePressureLabel(hpa: Float, unit: PressureUnit): String =
    sharedAtmospherePressureLabel(hpa, unit)

internal fun atmosphereTemperatureLabel(celsius: Float, unit: TemperatureUnit): String =
    sharedAtmosphereTemperatureLabel(celsius, unit)

internal fun atmosphereAltitudeLabel(meters: Float, unit: AltitudeUnit): String =
    sharedAtmosphereAltitudeLabel(meters, unit)