package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Observes user settings as a reactive StateFlow.
 */
class ObserveUserSettingsUseCase(
    private val repository: UserSettingsRepository
) {
    operator fun invoke(): StateFlow<UserSettings> = repository.userSettings
}
