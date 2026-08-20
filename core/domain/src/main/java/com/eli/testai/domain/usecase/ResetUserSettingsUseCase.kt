package com.eli.testai.domain.usecase

import com.eli.testai.domain.repository.UserSettingsRepository

/**
 * Resets all user settings to factory defaults.
 */
class ResetUserSettingsUseCase(
    private val repository: UserSettingsRepository
) {
    suspend operator fun invoke() {
        repository.resetToDefaults()
    }
}
