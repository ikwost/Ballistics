package com.eli.testai.domain.usecase

import com.eli.testai.core.model.MeasurementUnit

/**
 * Domain Use Case to update the linear measurement scale unit independently across
 * active calibration, active profile, and user settings.
 */
class ChangeTargetMeasurementUnitUseCase(
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(unit: MeasurementUnit) {
        updateUnitPreferences { it.copy(scaleUnit = unit) }
    }
}
