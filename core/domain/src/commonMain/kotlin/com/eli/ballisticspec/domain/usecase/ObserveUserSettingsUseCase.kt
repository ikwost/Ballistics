package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.Flow
import dev.zacsweers.metro.Inject

/**
 * Observes user settings as a reactive Flow.
 */
@Inject
class ObserveUserSettingsUseCase(
    private val repository: UserSettingsRepository
) {
    operator fun invoke(): Flow<UserSettings> = repository.userSettings
}
