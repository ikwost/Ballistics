package com.eli.testai.domain.usecase

import com.eli.testai.core.model.MeasurementUnitSystem
import com.eli.testai.core.model.UnitPreferences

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
