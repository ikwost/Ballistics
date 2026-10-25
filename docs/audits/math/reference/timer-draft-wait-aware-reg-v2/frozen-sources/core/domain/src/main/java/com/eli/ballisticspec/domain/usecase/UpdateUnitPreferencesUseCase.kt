package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UnitPreferences
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.domain.mapper.withDisplayUnits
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
            current.withDisplayUnits(
                scaleUnit = newUnits.scaleUnit,
                distanceUnit = newUnits.distanceUnit,
                velocityUnit = newUnits.velocityUnit,
                turretIncrement = newUnits.turretIncrement
            )
        }

        val activeProfile = targetRepository.activeProfile.firstOrNull()
        if (activeProfile != null) {
            val updatedProfile = activeProfile.copy(
                distanceYards = convertDistance(
                    activeProfile.distanceYards,
                    DistanceUnit.fromValue(activeProfile.distanceUnitName),
                    newUnits.distanceUnit
                ),
                zeroDistanceYards = convertDistance(
                    activeProfile.zeroDistanceYards,
                    DistanceUnit.fromValue(activeProfile.distanceUnitName),
                    newUnits.distanceUnit
                ),
                unitSymbol = newUnits.scaleUnit.symbol,
                distanceUnitName = newUnits.distanceUnit.name,
                turretIncrementName = newUnits.turretIncrement.name,
                velocityFps = convertVelocityText(
                    activeProfile.velocityFps,
                    VelocityUnit.fromValue(activeProfile.velocityUnitName),
                    newUnits.velocityUnit
                ),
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

    private fun convertDistance(value: Float, from: DistanceUnit, to: DistanceUnit): Float = when {
        from == to -> value
        from == DistanceUnit.YARDS -> UnitConverterUtil.yardsToMeters(value)
        else -> UnitConverterUtil.metersToYards(value)
    }

    private fun convertVelocityText(value: String, from: VelocityUnit, to: VelocityUnit): String {
        if (from == to) return value
        val numeric = value.toFloatOrNull()?.takeIf(Float::isFinite) ?: return value
        val converted = if (from == VelocityUnit.FEET_PER_SECOND) {
            UnitConverterUtil.fpsToMps(numeric)
        } else {
            UnitConverterUtil.mpsToFps(numeric)
        }
        return if (converted.isFinite()) converted.toString() else value
    }
}
