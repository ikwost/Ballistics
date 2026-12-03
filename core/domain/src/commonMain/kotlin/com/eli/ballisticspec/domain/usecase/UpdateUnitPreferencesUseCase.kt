package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.UnitPreferences
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.UnitSynchronizationError
import com.eli.ballisticspec.domain.mapper.convertVelocityDisplayText
import com.eli.ballisticspec.domain.mapper.withDisplayUnits
import com.eli.ballisticspec.domain.repository.ActiveSessionRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.CancellationException
import dev.zacsweers.metro.Inject

/**
 * Sequentially synchronizes unit preferences across
 * [UserSettingsRepository], [ActiveSessionRepository], and [TargetRepository].
 */
@Inject
class UpdateUnitPreferencesUseCase(
    private val userSettingsRepository: UserSettingsRepository,
    private val activeSessionRepository: ActiveSessionRepository,
    private val targetRepository: TargetRepository
) {
    suspend operator fun invoke(transform: (UnitPreferences) -> UnitPreferences): Result<Unit, UnitSynchronizationError> {
        var failedBoundary = UnitSynchronizationError.READ_FAILED
        try {
            val currentSettings = userSettingsRepository.userSettings.first()
            val currentUnits = currentSettings.unitPreferences
            val newUnits = transform(currentUnits)

            val activeProfile = targetRepository.activeProfile.firstOrNull()
            val calibration = activeSessionRepository.activeCalibration.value
            if (convertVelocityDisplayText(calibration.metadata.velocityFps, calibration.velocityUnit, newUnits.velocityUnit) == null ||
                activeProfile?.let {
                    convertVelocityDisplayText(it.velocityFps, VelocityUnit.fromValue(it.velocityUnitName), newUnits.velocityUnit) == null
                } == true) {
                return Result.Error(UnitSynchronizationError.INVALID_VELOCITY_CONVERSION)
            }

            failedBoundary = UnitSynchronizationError.CALIBRATION_UPDATE_FAILED
            activeSessionRepository.updateCalibration { current ->
                current.withDisplayUnits(
                    scaleUnit = newUnits.scaleUnit,
                    distanceUnit = newUnits.distanceUnit,
                    velocityUnit = newUnits.velocityUnit,
                    turretIncrement = newUnits.turretIncrement
                )
            }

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
                    velocityFps = checkNotNull(convertVelocityDisplayText(
                        activeProfile.velocityFps,
                        VelocityUnit.fromValue(activeProfile.velocityUnitName),
                        newUnits.velocityUnit
                    )),
                    velocityUnitName = newUnits.velocityUnit.name
                )
                failedBoundary = UnitSynchronizationError.PROFILE_WRITE_FAILED
                val saveResult = targetRepository.saveShootingProfile(updatedProfile)
                if (saveResult is Result.Error) {
                    return Result.Error(UnitSynchronizationError.PROFILE_WRITE_FAILED)
                }
            }

            failedBoundary = UnitSynchronizationError.SETTINGS_WRITE_FAILED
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
            return Result.Success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return Result.Error(failedBoundary)
        }
    }

    private fun convertDistance(value: Float, from: DistanceUnit, to: DistanceUnit): Float = when {
        from == to -> value
        from == DistanceUnit.YARDS -> UnitConverterUtil.convertNominalDistanceYardsToMeters(value)
        else -> UnitConverterUtil.convertNominalDistanceMetersToYards(value)
    }

}
