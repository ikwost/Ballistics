package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.UserSettingsRepository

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
