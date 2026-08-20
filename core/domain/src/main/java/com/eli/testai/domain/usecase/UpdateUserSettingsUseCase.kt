package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.repository.UserSettingsRepository

/**
 * Updates user settings with a transformation function.
 */
class UpdateUserSettingsUseCase(
    private val repository: UserSettingsRepository
) {
    suspend operator fun invoke(transform: (UserSettings) -> UserSettings) {
        repository.updateSettings(transform)
    }
}
