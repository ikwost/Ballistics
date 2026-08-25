package com.eli.testai.domain.usecase

import com.eli.testai.core.model.TurretIncrement

/**
 * Domain Use Case to update the target scope turret click increment independently across
 * active calibration, active shooting profile, and persisted user settings.
 */
class ChangeTargetTurretIncrementUseCase(
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(increment: TurretIncrement) {
        updateUnitPreferences { it.copy(turretIncrement = increment) }
    }
}
