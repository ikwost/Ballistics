package com.eli.ballisticspec.domain.util

import kotlin.math.pow
import kotlin.math.sqrt

enum class DensityAltitudeRejection {
    InvalidInput,
    InvalidHumidity,
    UnsupportedCombination
}

data class MoistAtmosphereValues(
    val stationPressureHpa: Float,
    val temperatureCelsius: Float,
    val relativeHumidityPercent: Float,
    val densityAltitudeMeters: Float,
    val speedOfSoundMps: Float
)

sealed interface DensityAltitudePressureResolution {
    data class Success(val atmosphere: MoistAtmosphereValues) : DensityAltitudePressureResolution
    data class Rejected(val reason: DensityAltitudeRejection) : DensityAltitudePressureResolution
}

object DensityAltitudeResolver {
    private const val AIR_DENSITY_STANDARD = 1.225f

    /**
     * Computes a simplified ideal-mixture moist atmosphere from bounded inputs.
     * Incorporates saturation vapor pressure, vapor/dry partial pressures,
     * moist air density, humid speed of sound, and density altitude.
     */
    fun computeMoistAtmosphereValues(
        pressureHpa: Float,
        tempCelsius: Float,
        relativeHumidityPercent: Float
    ): MoistAtmosphereValues {
        val p = pressureHpa.coerceIn(300f, 1200f)
        val tC = tempCelsius.coerceIn(-50f, 60f)
        val rh = relativeHumidityPercent.coerceIn(0f, 100f)
        val tK = tC + 273.15f

        val pSat = 6.1078f * 10f.pow((7.5f * tC) / (tC + 237.3f))
        val pVapor = (rh / 100f) * pSat
        val pDry = p - pVapor

        val rho = (pDry * 100f) / (287.058f * tK) + (pVapor * 100f) / (461.495f * tK)
        val vs = 20.047f * sqrt(tK) * sqrt(1f + 0.3192f * (pVapor / p))
        val da = 44330.0f * (1.0f - (rho / AIR_DENSITY_STANDARD).pow(0.234969f))

        return MoistAtmosphereValues(
            stationPressureHpa = p,
            temperatureCelsius = tC,
            relativeHumidityPercent = rh,
            densityAltitudeMeters = da,
            speedOfSoundMps = vs
        )
    }

    /** Inverts the moist-air model within its represented Float endpoint domain. */
    fun resolvePressure(
        da: Float,
        temperature: Float,
        humidity: Float
    ): DensityAltitudePressureResolution {
        if (!da.isFinite() || da >= 44_330f ||
            !temperature.isFinite() || temperature !in -50f..60f
        ) {
            return DensityAltitudePressureResolution.Rejected(DensityAltitudeRejection.InvalidInput)
        }
        if (!humidity.isFinite() || humidity !in 0f..100f) {
            return DensityAltitudePressureResolution.Rejected(DensityAltitudeRejection.InvalidHumidity)
        }
        val daAtLowPressure = computeMoistAtmosphereValues(300f, temperature, humidity).densityAltitudeMeters
        val daAtHighPressure = computeMoistAtmosphereValues(1200f, temperature, humidity).densityAltitudeMeters
        if (da !in daAtHighPressure..daAtLowPressure) {
            return DensityAltitudePressureResolution.Rejected(DensityAltitudeRejection.UnsupportedCombination)
        }
        val kelvin = temperature.toDouble() + 273.15
        val relativeDensity = (1.0 - da.toDouble() / 44_330.0).pow(1.0 / 0.234969)
        val desiredDensity = 1.225 * relativeDensity
        val vaporHpa = humidity.toDouble() / 100.0 * 6.1078 *
            10.0.pow(7.5 * temperature.toDouble() / (temperature.toDouble() + 237.3))
        val pressureHpa = desiredDensity * 287.058 * kelvin / 100.0 +
            vaporHpa * (1.0 - 287.058 / 461.495)
        if (!pressureHpa.isFinite() || pressureHpa !in 299.999..1200.001) {
            return DensityAltitudePressureResolution.Rejected(DensityAltitudeRejection.UnsupportedCombination)
        }
        return DensityAltitudePressureResolution.Success(
            computeMoistAtmosphereValues(
                pressureHpa = pressureHpa.coerceIn(300.0, 1200.0).toFloat(),
                tempCelsius = temperature,
                relativeHumidityPercent = humidity
            )
        )
    }
}
