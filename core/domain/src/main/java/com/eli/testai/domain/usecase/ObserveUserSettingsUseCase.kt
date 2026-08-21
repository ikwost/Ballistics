package com.eli.testai.domain.usecase

import com.eli.testai.core.model.UserSettings
import com.eli.testai.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.Flow

/**
 * Observes user settings as a reactive Flow.
 */
class ObserveUserSettingsUseCase(
    private val repository: UserSettingsRepository
) {
    operator fun invoke(): Flow<UserSettings> = repository.userSettings
}
