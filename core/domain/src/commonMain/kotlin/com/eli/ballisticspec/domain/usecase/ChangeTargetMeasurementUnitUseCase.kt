package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.MeasurementUnit
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to update the linear measurement scale unit independently across
 * active calibration, active profile, and user settings.
 */
@Inject
class ChangeTargetMeasurementUnitUseCase(
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(unit: MeasurementUnit) =
        updateUnitPreferences { it.copy(scaleUnit = unit) }
}
