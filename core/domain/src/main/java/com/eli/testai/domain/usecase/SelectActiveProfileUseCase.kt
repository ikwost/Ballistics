package com.eli.testai.domain.usecase

import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.model.unitSystem
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.repository.UserSettingsRepository

/**
 * Domain Use Case to set a shooting profile as the active selection for target analysis sessions.
 */
class SelectActiveProfileUseCase (
    private val repository: TargetRepository,
    private val userSettingsRepository: UserSettingsRepository
) {
    suspend operator fun invoke(profile: ShootingProfile) {
        repository.saveShootingProfile(profile)
        repository.setActiveShootingProfile(profile)
        val unitSys = profile.unitSystem
        val scaleUnit = MeasurementUnit.fromValue(profile.unitSymbol)
        val distUnit = DistanceUnit.fromValue(profile.distanceUnitName)
        val turret = TurretIncrement.fromString(profile.turretIncrementName)
        userSettingsRepository.updateSettings { current ->
            current.copy(
                unitSystem = unitSys,
                scaleUnit = scaleUnit,
                distanceUnit = distUnit,
                turretIncrement = turret
            )
        }
    }
}