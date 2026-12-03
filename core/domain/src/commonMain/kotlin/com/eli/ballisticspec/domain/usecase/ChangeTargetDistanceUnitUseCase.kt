package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DistanceUnit
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to update the target distance unit independently across
 * active calibration, active profile, and user settings.
 */
@Inject
class ChangeTargetDistanceUnitUseCase(
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(distanceUnit: DistanceUnit) =
        updateUnitPreferences { it.copy(distanceUnit = distanceUnit) }
}
