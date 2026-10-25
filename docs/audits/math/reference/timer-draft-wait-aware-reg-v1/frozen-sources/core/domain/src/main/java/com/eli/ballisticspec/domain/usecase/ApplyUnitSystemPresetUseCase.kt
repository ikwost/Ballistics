package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.UnitPreferences

/**
 * Domain Use Case to batch-apply a full Measurement Unit System preset (Imperial or Metric)
 * across all unit dimensions.
 */
class ApplyUnitSystemPresetUseCase(
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(preset: MeasurementUnitSystem) {
        updateUnitPreferences {
            if (preset == MeasurementUnitSystem.METRIC) {
                UnitPreferences.METRIC
            } else {
                UnitPreferences.IMPERIAL
            }
        }
    }
}
