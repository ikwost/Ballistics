package com.eli.testai.domain.usecase

import com.eli.testai.core.model.UnitPreferences
import com.eli.testai.domain.repository.UserSettingsRepository

/**
 * Resets all user settings to factory defaults and synchronizes default unit preferences
 * across UserSettingsRepository, ActiveSessionRepository, and TargetRepository.
 */
class ResetUserSettingsUseCase(
    private val repository: UserSettingsRepository,
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke() {
        repository.resetToDefaults()
        updateUnitPreferences { UnitPreferences.IMPERIAL }
    }
}
