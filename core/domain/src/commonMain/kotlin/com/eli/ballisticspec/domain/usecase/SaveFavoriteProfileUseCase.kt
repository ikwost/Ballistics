package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.ProfileTitlePolicy
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.ProfileInput
import com.eli.ballisticspec.core.model.ProfileSaveError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.portableCurrentTimeMillis
import com.eli.ballisticspec.core.model.portableRandomUuid
import com.eli.ballisticspec.domain.repository.TargetRepository
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase
import kotlinx.coroutines.flow.first
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case encapsulating strict tagged-input validation,
 * auto-activation, and profile persistence.
 */
@Inject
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

        if (input.title.length > ProfileTitlePolicy.MAX_LENGTH) return Result.Error(ProfileSaveError.DatabaseError)

        val existingProfiles = repository.getShootingProfiles().first()
        val duplicateExists = existingProfiles.any { existing ->
            existing.id != input.id && ProfileTitlePolicy.key(existing.title) == ProfileTitlePolicy.key(trimmedTitle)
        }
        if (duplicateExists) {
            return Result.Error(ProfileSaveError.DuplicateTitle)
        }

        val isMps = input.velocityUnitName == VelocityUnit.METERS_PER_SECOND.name
        val distanceUnit = DistanceUnit.fromValue(input.distanceUnitName)

        // Validate the exact tagged values that will be stored, never rounded UI text.
        val distanceDisplay = input.distanceYards.toString()
        val zeroDistanceDisplay = input.zeroDistanceYards.toString()

        val validationResult = validateProfileInput(
            title = trimmedTitle,
            grain = input.bulletGrain,
            bc = input.ballisticCoefficient.toString(),
            velocity = input.velocityFps,
            isMps = isMps,
            distance = distanceDisplay,
            distanceUnit = distanceUnit,
            zeroDistance = zeroDistanceDisplay,
            notes = input.notes,
            zeroTemperature = input.zeroTemperatureCelsius.toString(),
            zeroPressure = input.zeroPressureHpa.toString(),
            zeroHumidity = input.zeroRelativeHumidityPercent.toString(),
            zeroPowderTemp = input.zeroPowderTempCelsius.toString(),
            zeroLookAngle = input.zeroLookAngleDegrees.toString(),
            zeroAzimuth = input.zeroAzimuthDegrees.toString(),
            zeroCrosswind = input.zeroCrosswindMps.toString(),
            zeroOffsetElevation = (input.zeroOffsetElevationMeters * 100f).toString(),
            zeroOffsetWindage = (input.zeroOffsetWindageMeters * 100f).toString(),
            barrelTwist = input.barrelTwistInches.toString(),
            bulletLength = input.bulletLengthInches.toString(),
            ssfElevation = input.ssfElevation.toString(),
            ssfWindage = input.ssfWindage.toString(),
            zeroHeight = input.zeroHeightInches.toString(),
            zeroOffset = input.zeroOffsetInches.toString()
        )

        if (validationResult.titleError != null) return Result.Error(ProfileSaveError.EmptyTitle)
        if (validationResult.grainError != null) return Result.Error(ProfileSaveError.InvalidGrain)
        if (validationResult.bcError != null) return Result.Error(ProfileSaveError.InvalidBallisticCoefficient)
        if (validationResult.velocityError != null) return Result.Error(ProfileSaveError.InvalidVelocity)
        if (validationResult.distanceError != null) return Result.Error(ProfileSaveError.InvalidDistance)
        if (validationResult.zeroDistanceError != null) return Result.Error(ProfileSaveError.InvalidZeroDistance)
        if (validationResult.notesError != null) return Result.Error(ProfileSaveError.NotesTooLong)

        // The existing sealed save contract has no advanced-input category. Preserve
        // its generic failed-save presentation rather than mislabeling velocity errors.
        if (!validationResult.isValid || !input.zeroLatitudeDegrees.isFinite() ||
            input.zeroLatitudeDegrees !in -90f..90f || !input.riserHeightInches.isFinite() ||
            input.riserHeightInches < 0f) return Result.Error(ProfileSaveError.DatabaseError)

        if (!validateProfileInput.validateMvTempTable(input.mvTempTable)) {
            return Result.Error(ProfileSaveError.DatabaseError)
        }

        val existingProfile = input.id?.let { id -> existingProfiles.firstOrNull { it.id == id } }
        val profile = ShootingProfile(
            id = input.id ?: portableRandomUuid(),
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
            timestampEpochMillis = portableCurrentTimeMillis(),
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
            ssfWindage = input.ssfWindage,
            dragModelName = existingProfile?.dragModelName ?: "G1",
            powderTempSensitivityFpsPerF = existingProfile?.powderTempSensitivityFpsPerF ?: 0f,
            trueClickValueRatio = existingProfile?.trueClickValueRatio ?: 1f,
            defaultReticleId = existingProfile?.defaultReticleId ?: "mil_dot"
        )

        val saveResult = repository.saveShootingProfile(profile)
        return when (saveResult) {
            is Result.Success -> {
                when (selectActiveProfile(profile)) {
                    is Result.Success -> Result.Success(Unit)
                    is Result.Error -> Result.Error(ProfileSaveError.DatabaseError)
                }
            }
            is Result.Error -> Result.Error(
                if (saveResult.error == DataError.LocalDatabase.DUPLICATE_PROFILE_TITLE) ProfileSaveError.DuplicateTitle
                else ProfileSaveError.DatabaseError
            )
        }
    }
}
