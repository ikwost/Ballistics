package com.eli.testai.domain.usecase

import com.eli.testai.core.model.VelocityUnit

/**
 * Domain Use Case to update the velocity/speed unit independently across the app.
 */
class ChangeTargetVelocityUnitUseCase(
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(velocityUnit: VelocityUnit) {
        updateUnitPreferences { it.copy(velocityUnit = velocityUnit) }
    }
}
