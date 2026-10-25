package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.ProfileInput
import com.eli.ballisticspec.core.model.ProfileSaveError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Domain Use Case encapsulating strict validation, FPS unit normalization,
 * auto-activation, and profile persistence.
 */
class SaveFavoriteProfileUseCase(
    private val repository: TargetRepository,
    private val selectActiveProfile: SelectActiveProfileUseCase,
    private val validateProfileInput: ValidateProfileInputUseCase = ValidateProfileInputUseCase()
) {
    suspend operator fun invoke(input: ProfileInput): Result<Unit, ProfileSaveError> {
        val trimmedTitle = input.title.trim()
        if (trimmedTitle.isBlank()) {
            return Result.Error(ProfileSaveError.EmptyTitle)
        }

        val existingProfiles = repository.getShootingProfiles().first()
        val duplicateExists = existingProfiles.any { existing ->
            existing.id != input.id && existing.title.equals(trimmedTitle, ignoreCase = true)
        }
        if (duplicateExists) {
            return Result.Error(ProfileSaveError.DuplicateTitle)
        }

        val isMps = input.velocityUnitName == VelocityUnit.METERS_PER_SECOND.name
        val distanceUnit = DistanceUnit.fromValue(input.distanceUnitName)

        val distanceDisplay = if (distanceUnit == DistanceUnit.METERS) {
            com.eli.ballisticspec.domain.util.UnitConverterUtil.formatDistanceValue(input.distanceYards, DistanceUnit.METERS)
        } else {
            input.distanceYards.toString()
        }
        val zeroDistanceDisplay = if (distanceUnit == DistanceUnit.METERS) {
            com.eli.ballisticspec.domain.util.UnitConverterUtil.formatDistanceValue(input.zeroDistanceYards, DistanceUnit.METERS)
        } else {
            input.zeroDistanceYards.toString()
        }

        val validationResult = validateProfileInput(
            title = trimmedTitle,
            grain = input.bulletGrain,
            bc = input.ballisticCoefficient.toString(),
            velocity = input.velocityFps,
            isMps = isMps,
            distance = distanceDisplay,
            distanceUnit = distanceUnit,
            zeroDistance = zeroDistanceDisplay,
            notes = input.notes
        )

        if (validationResult.titleError != null) return Result.Error(ProfileSaveError.EmptyTitle)
        if (validationResult.grainError != null) return Result.Error(ProfileSaveError.InvalidGrain)
        if (validationResult.bcError != null) return Result.Error(ProfileSaveError.InvalidBallisticCoefficient)
        if (validationResult.velocityError != null) return Result.Error(ProfileSaveError.InvalidVelocity)
        if (validationResult.distanceError != null) return Result.Error(ProfileSaveError.InvalidDistance)
        if (validationResult.zeroDistanceError != null) return Result.Error(ProfileSaveError.InvalidZeroDistance)
        if (validationResult.notesError != null) return Result.Error(ProfileSaveError.NotesTooLong)

        val profile = ShootingProfile(
            id = input.id ?: UUID.randomUUID().toString(),
            title = trimmedTitle,
            distanceYards = input.distanceYards,
            caliberName = input.caliberName,
            unitSymbol = input.unitSymbol,
            turretIncrementName = input.turretIncrementName,
            rifleName = input.rifleName.ifBlank { trimmedTitle },
            bulletGrain = input.bulletGrain,
            velocityFps = input.velocityFps,
            gunTypeName = input.gunTypeName,
            riserHeightInches = input.riserHeightInches,
            zeroDistanceYards = input.zeroDistanceYards,
            ballisticCoefficient = input.ballisticCoefficient,
            distanceUnitName = input.distanceUnitName,
            velocityUnitName = input.velocityUnitName,
            notes = input.notes,
            imageUri = input.imageUri,
            isActive = true,
            timestampEpochMillis = System.currentTimeMillis(),
            zeroRelativeHumidityPercent = input.zeroRelativeHumidityPercent,
            zeroPowderTempCelsius = input.zeroPowderTempCelsius,
            zeroLookAngleDegrees = input.zeroLookAngleDegrees,
            zeroAzimuthDegrees = input.zeroAzimuthDegrees,
            zeroLatitudeDegrees = input.zeroLatitudeDegrees,
            zeroCrosswindMps = input.zeroCrosswindMps,
            zeroOffsetElevationMeters = input.zeroOffsetElevationMeters,
            zeroOffsetWindageMeters = input.zeroOffsetWindageMeters,
            zeroingLevelName = input.zeroingLevelName,
            zeroTemperatureCelsius = input.zeroTemperatureCelsius,
            zeroPressureHpa = input.zeroPressureHpa,
            mvTempTable = input.mvTempTable,
            isMvTempTableEnabled = input.isMvTempTableEnabled,
            twistDirectionName = input.twistDirectionName,
            barrelTwistInches = input.barrelTwistInches,
            bulletLengthInches = input.bulletLengthInches,
            zeroHeightInches = input.zeroHeightInches,
            zeroHeightDirectionName = input.zeroHeightDirectionName,
            zeroOffsetInches = input.zeroOffsetInches,
            zeroOffsetDirectionName = input.zeroOffsetDirectionName,
            ssfElevation = input.ssfElevation,
            ssfWindage = input.ssfWindage
        )

        val saveResult = repository.saveShootingProfile(profile)
        return when (saveResult) {
            is Result.Success -> {
                selectActiveProfile(profile)
                Result.Success(Unit)
            }
            is Result.Error -> Result.Error(ProfileSaveError.DatabaseError)
        }
    }
}