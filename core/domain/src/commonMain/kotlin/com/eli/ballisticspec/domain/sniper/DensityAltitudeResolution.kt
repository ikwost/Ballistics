package com.eli.ballisticspec.domain.sniper

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.domain.util.DensityAltitudePressureResolution
import com.eli.ballisticspec.domain.util.DensityAltitudeRejection
import com.eli.ballisticspec.domain.util.DensityAltitudeResolver

/**
 * Outcome of inverting the moist-air atmosphere model from a target density altitude,
 * temperature, and relative humidity.
 */
sealed interface DensityAltitudeResolution {
    data class Success(val atmosphere: AtmosphericConditions) : DensityAltitudeResolution
    data class Rejected(val reason: DensityAltitudeRejection) : DensityAltitudeResolution

    companion object {
        fun resolve(
            daMeters: Float,
            temperatureCelsius: Float,
            relativeHumidityPercent: Float
        ): DensityAltitudeResolution =
            resolveDensityAltitude(daMeters, temperatureCelsius, relativeHumidityPercent)
    }
}

/** Inverts the existing moist-air model within its represented Float endpoint domain. */
fun resolveDensityAltitude(
    da: Float,
    temperature: Float,
    humidity: Float
): DensityAltitudeResolution = when (val resolved = DensityAltitudeResolver.resolvePressure(da, temperature, humidity)) {
    is DensityAltitudePressureResolution.Success -> DensityAltitudeResolution.Success(
        AtmosphericConditions(
            stationPressureHpa = resolved.atmosphere.stationPressureHpa,
            temperatureCelsius = resolved.atmosphere.temperatureCelsius,
            relativeHumidityPercent = resolved.atmosphere.relativeHumidityPercent,
            densityAltitudeMeters = resolved.atmosphere.densityAltitudeMeters,
            speedOfSoundMps = resolved.atmosphere.speedOfSoundMps
        )
    )
    is DensityAltitudePressureResolution.Rejected -> DensityAltitudeResolution.Rejected(resolved.reason)
}
