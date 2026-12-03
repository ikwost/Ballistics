package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UnitPreferences
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.UnitSynchronizationError
import kotlinx.coroutines.CancellationException
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import dev.zacsweers.metro.Inject

/**
 * Resets all user settings to factory defaults and synchronizes default unit preferences
 * across UserSettingsRepository, ActiveSessionRepository, and TargetRepository.
 */
@Inject
class ResetUserSettingsUseCase(
    private val repository: UserSettingsRepository,
    private val updateUnitPreferences: UpdateUnitPreferencesUseCase
) {
    suspend operator fun invoke(): Result<Unit, UnitSynchronizationError> {
        try {
            repository.resetToDefaults()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return Result.Error(UnitSynchronizationError.SETTINGS_WRITE_FAILED)
        }
        return updateUnitPreferences { UnitPreferences.IMPERIAL }
    }
}
