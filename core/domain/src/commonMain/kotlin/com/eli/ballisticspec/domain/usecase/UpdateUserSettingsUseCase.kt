package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import dev.zacsweers.metro.Inject

/**
 * Updates user settings with a transformation function.
 */
@Inject
class UpdateUserSettingsUseCase(
    private val repository: UserSettingsRepository
) {
    suspend operator fun invoke(transform: (UserSettings) -> UserSettings) {
        repository.updateSettings(transform)
    }
}
