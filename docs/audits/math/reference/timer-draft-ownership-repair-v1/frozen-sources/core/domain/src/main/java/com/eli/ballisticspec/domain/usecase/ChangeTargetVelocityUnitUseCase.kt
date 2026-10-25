package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.VelocityUnit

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
