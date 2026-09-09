package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.first

/**
 * Domain Use Case to delete a shooting profile and automatically
 * fall back active profile selection to the next most recently updated profile.
 */
class DeleteFavoriteProfileUseCase(
    private val repository: TargetRepository,
    private val selectActiveProfile: SelectActiveProfileUseCase
) {
    suspend operator fun invoke(id: String): Result<Unit, DataError.LocalDatabase> {
        val wasActive = repository.activeProfile.first()?.id == id

        val deleteResult = repository.deleteShootingProfile(id)
        if (deleteResult is Result.Success) {
            if (wasActive) {
                val remainingProfiles = repository.getShootingProfiles().first()
                val nextActive = remainingProfiles
                    .filter { it.id != id }
                    .maxByOrNull { it.timestampEpochMillis }
                selectActiveProfile(nextActive)
            }
        }

        return deleteResult
    }
}
