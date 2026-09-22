package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UnitPreferences
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull

/**
 * Single SSOT gateway to atomically synchronize unit preferences across
 * [UserSettingsRepository], [ActiveSessionRepository], and [TargetRepository].
 */
class UpdateUnitPreferencesUseCase(
    private val userSettingsRepository: UserSettingsRepository,
    private val activeSessionRepository: ActiveSessionRepository,
    private val targetRepository: TargetRepository
) {
    suspend operator fun invoke(transform: (UnitPreferences) -> UnitPreferences) {
        val currentSettings = userSettingsRepository.userSettings.first()
        val currentUnits = currentSettings.unitPreferences
        val newUnits = transform(currentUnits)

        activeSessionRepository.updateCalibration { current ->
            current.copy(
                unit = newUnits.scaleUnit,
                distanceUnit = newUnits.distanceUnit,
                turretIncrement = newUnits.turretIncrement,
                velocityUnit = newUnits.velocityUnit
            )
        }

        val activeProfile = targetRepository.activeProfile.firstOrNull()
        if (activeProfile != null) {
            val updatedProfile = activeProfile.copy(
                unitSymbol = newUnits.scaleUnit.symbol,
                distanceUnitName = newUnits.distanceUnit.name,
                turretIncrementName = newUnits.turretIncrement.name,
                velocityUnitName = newUnits.velocityUnit.name
            )
            val saveResult = targetRepository.saveShootingProfile(updatedProfile)
            if (saveResult is com.eli.ballisticspec.core.model.Result.Error) {
                return
            }
        }

        userSettingsRepository.updateSettings { current ->
            current.copy(
                unitSystem = newUnits.systemPreset,
                scaleUnit = newUnits.scaleUnit,
                distanceUnit = newUnits.distanceUnit,
                turretIncrement = newUnits.turretIncrement,
                velocityUnit = newUnits.velocityUnit,
                bulletWeightUnit = newUnits.bulletWeightUnit,
                temperatureUnit = newUnits.temperatureUnit,
                pressureUnit = newUnits.pressureUnit,
                altitudeUnit = newUnits.altitudeUnit,
                windSpeedUnit = newUnits.windSpeedUnit,
                energyUnit = newUnits.energyUnit,
                bulletDimensionUnit = newUnits.bulletDimensionUnit,
                windReference = newUnits.windReference,
                targetDesignation = newUnits.targetDesignation,
                holdIndicatorStyle = newUnits.holdIndicatorStyle,
                holdPrecision = newUnits.holdPrecision
            )
        }
    }
}
