package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.UnitSynchronizationError
import com.eli.ballisticspec.core.model.unitPreferences
import com.eli.ballisticspec.domain.mapper.applyToCalibration
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to set a shooting profile as the active selection for target analysis sessions,
 * synchronizing its configuration to [TargetRepository], [ActiveSessionRepository], and [UserSettingsRepository].
 */
@Inject
class SelectActiveProfileUseCase(
    private val repository: TargetRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val activeSessionRepository: ActiveSessionRepository
) {
    suspend operator fun invoke(profile: ShootingProfile?): Result<Unit, UnitSynchronizationError> = withContext(NonCancellable) {
        var failedBoundary = UnitSynchronizationError.PROFILE_WRITE_FAILED
        try {
            if (profile == null) {
                repository.setActiveShootingProfile(null)
                return@withContext Result.Success(Unit)
            }

            if (repository.saveShootingProfile(profile) is Result.Error) {
                return@withContext Result.Error(UnitSynchronizationError.PROFILE_WRITE_FAILED)
            }
            repository.setActiveShootingProfile(profile)

            failedBoundary = UnitSynchronizationError.CALIBRATION_UPDATE_FAILED
            activeSessionRepository.updateCalibration { current ->
                profile.applyToCalibration(current)
            }

            val units = profile.unitPreferences
            failedBoundary = UnitSynchronizationError.SETTINGS_WRITE_FAILED
            userSettingsRepository.updateSettings { current ->
                current.copy(
                    unitSystem = units.systemPreset,
                    scaleUnit = units.scaleUnit,
                    distanceUnit = units.distanceUnit,
                    turretIncrement = units.turretIncrement,
                    velocityUnit = units.velocityUnit
                )
            }
            Result.Success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.Error(failedBoundary)
        }
    }
}
