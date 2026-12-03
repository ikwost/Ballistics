package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.domain.sniper.DensityAltitudeResolution
import kotlinx.coroutines.flow.MutableStateFlow

/** Inverts the existing moist-air model within its represented Float endpoint domain. */
internal fun resolveDensityAltitude(
    da: Float,
    temperature: Float,
    humidity: Float
): DensityAltitudeResolution =
    com.eli.ballisticspec.domain.sniper.resolveDensityAltitude(da, temperature, humidity)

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
