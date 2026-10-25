package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.pow

internal sealed interface DensityAltitudeResolution {
    data class Success(val atmosphere: AtmosphericConditions) : DensityAltitudeResolution
    data class Rejected(val reason: DensityAltitudeRejection) : DensityAltitudeResolution
}

/** Inverts the existing moist-air model within its represented Float endpoint domain. */
internal fun resolveDensityAltitude(
    da: Float,
    temperature: Float,
    humidity: Float
): DensityAltitudeResolution {
    if (!da.isFinite() || da >= 44_330f ||
        !temperature.isFinite() || temperature !in -50f..60f
    ) return DensityAltitudeResolution.Rejected(DensityAltitudeRejection.InvalidInput)
    if (!humidity.isFinite() || humidity !in 0f..100f) {
        return DensityAltitudeResolution.Rejected(DensityAltitudeRejection.InvalidHumidity)
    }
    // The forward model stores DA as Float. Its endpoint DA values define
    // the representable pressure interval for the current T/RH snapshot.
    val daAtLowPressure = SniperBallisticsSolver.computeAtmosphere(
        300f, temperature, humidity
    ).densityAltitudeMeters
    val daAtHighPressure = SniperBallisticsSolver.computeAtmosphere(
        1200f, temperature, humidity
    ).densityAltitudeMeters
    if (da !in daAtHighPressure..daAtLowPressure) {
        return DensityAltitudeResolution.Rejected(DensityAltitudeRejection.UnsupportedCombination)
    }
    // Inverse of VectorBallisticsEngine.computeMoistAtmosphere's density,
    // vapor-pressure and density-altitude equations, before its pressure clamp.
    val kelvin = temperature.toDouble() + 273.15
    val relativeDensity = (1.0 - da.toDouble() / 44_330.0).pow(1.0 / 0.234969)
    val desiredDensity = 1.225 * relativeDensity
    val vaporHpa = humidity.toDouble() / 100.0 * 6.1078 *
        10.0.pow(7.5 * temperature.toDouble() / (temperature.toDouble() + 237.3))
    val pressureHpa = desiredDensity * 287.058 * kelvin / 100.0 +
        vaporHpa * (1.0 - 287.058 / 461.495)
    // Float DA and the forward Float equation can put an exact endpoint
    // a fraction of a hPa outside the Double inverse; no wider range is accepted.
    if (!pressureHpa.isFinite() || pressureHpa !in 299.999..1200.001) {
        return DensityAltitudeResolution.Rejected(DensityAltitudeRejection.UnsupportedCombination)
    }
    return DensityAltitudeResolution.Success(SniperBallisticsSolver.computeAtmosphere(
        stationPressureHpa = pressureHpa.coerceIn(300.0, 1200.0).toFloat(),
        temperatureCelsius = temperature,
        relativeHumidityPercent = humidity
    ))
}

/** Resolves and commits against the same snapshot, retrying either outcome on contention. */
internal class DensityAltitudeCoordinator(
    private val state: MutableStateFlow<SniperUiState>,
    private val resolve: (Float, Float, Float) -> DensityAltitudeResolution = ::resolveDensityAltitude
) {
    fun apply(daMeters: Float, temperatureCelsius: Float): Boolean {
        while (true) {
            val current = state.value
            val result = resolve(daMeters, temperatureCelsius, current.atmosphere.relativeHumidityPercent)
            val next = when (result) {
                is DensityAltitudeResolution.Success -> current.copy(
                    atmosphere = result.atmosphere,
                    pressureProvenance = DataProvenance.CALCULATED_TOOL,
                    temperatureProvenance = DataProvenance.CALCULATED_TOOL,
                    densityAltitudeRejection = null,
                    showDensityAltitudeDialog = false
                )
                is DensityAltitudeResolution.Rejected -> current.copy(densityAltitudeRejection = result.reason)
            }
            if (state.compareAndSet(current, next)) return result is DensityAltitudeResolution.Success
        }
    }
}
