package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.TurretIncrement
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to update the target scope turret click increment independently across
 * active calibration, active shooting profile, and persisted user settings.
 */
@Inject
class ChangeTargetTurretIncrementUseCase(
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(increment: TurretIncrement) =
        updateUnitPreferences { it.copy(turretIncrement = increment) }
}
