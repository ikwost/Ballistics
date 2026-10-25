package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.unitPreferences
import com.eli.ballisticspec.domain.mapper.applyToCalibration
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Domain Use Case to set a shooting profile as the active selection for target analysis sessions,
 * synchronizing its configuration to [TargetRepository], [ActiveSessionRepository], and [UserSettingsRepository].
 */
class SelectActiveProfileUseCase(
    private val repository: TargetRepository,
    private val userSettingsRepository: UserSettingsRepository,
    private val activeSessionRepository: ActiveSessionRepository
) {
    suspend operator fun invoke(profile: ShootingProfile?) = withContext(NonCancellable) {
        if (profile == null) {
            repository.setActiveShootingProfile(null)
            return@withContext
        }

        repository.saveShootingProfile(profile)
        repository.setActiveShootingProfile(profile)

        activeSessionRepository.updateCalibration { current ->
            profile.applyToCalibration(current)
        }

        val units = profile.unitPreferences
        userSettingsRepository.updateSettings { current ->
            current.copy(
                unitSystem = units.systemPreset,
                scaleUnit = units.scaleUnit,
                distanceUnit = units.distanceUnit,
                turretIncrement = units.turretIncrement,
                velocityUnit = units.velocityUnit
            )
        }
    }
}