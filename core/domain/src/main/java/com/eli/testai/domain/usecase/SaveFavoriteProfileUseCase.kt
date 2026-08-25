package com.eli.testai.domain.usecase

import com.eli.testai.core.model.ProfileInput
import com.eli.testai.core.model.ProfileSaveError
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.domain.repository.TargetRepository
import kotlinx.coroutines.flow.first
import java.util.UUID

/**
 * Domain Use Case encapsulating strict validation, FPS unit normalization,
 * auto-activation, and profile persistence.
 */
class SaveFavoriteProfileUseCase (
    private val repository: TargetRepository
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

        // Distance validation (1 to 3000 yards)
        if (input.distanceYards < 1f || input.distanceYards > 3000f) {
            return Result.Error(ProfileSaveError.InvalidDistance)
        }

        if (input.zeroDistanceYards < 1f || input.zeroDistanceYards > 3000f) {
            return Result.Error(ProfileSaveError.InvalidZeroDistance)
        }

        // Ballistic Coefficient validation (0.001 to 1.500)
        if (input.ballisticCoefficient < 0.001f || input.ballisticCoefficient > 1.500f) {
            return Result.Error(ProfileSaveError.InvalidBallisticCoefficient)
        }

        // Muzzle Velocity validation (100 to 5000 FPS)
        val parsedVelocity = input.velocityFps.toFloatOrNull()
        if (parsedVelocity != null && (parsedVelocity < 100f || parsedVelocity > 5000f)) {
            return Result.Error(ProfileSaveError.InvalidVelocity)
        }

        // Bullet Grain validation (1 to 1000 gr) if provided
        val parsedGrain = input.bulletGrain.toFloatOrNull()
        if (input.bulletGrain.isNotBlank() && (parsedGrain == null || parsedGrain < 1f || parsedGrain > 1000f)) {
            return Result.Error(ProfileSaveError.InvalidGrain)
        }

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
            timestampEpochMillis = System.currentTimeMillis()
        )

        val saveResult = repository.saveShootingProfile(profile)
        return when (saveResult) {
            is Result.Success -> {
                repository.setActiveShootingProfile(profile)
                Result.Success(Unit)
            }
            is Result.Error -> Result.Error(ProfileSaveError.DatabaseError)
        }
    }
}