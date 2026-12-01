package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.Flow

/**
 * Observes user settings as a reactive Flow.
 */
class ObserveUserSettingsUseCase(
    private val repository: UserSettingsRepository
) {
    operator fun invoke(): Flow<UserSettings> = repository.userSettings
}
