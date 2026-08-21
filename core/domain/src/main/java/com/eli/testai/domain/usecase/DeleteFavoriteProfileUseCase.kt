package com.eli.testai.domain.usecase

import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result
import com.eli.testai.domain.repository.TargetRepository
import kotlinx.coroutines.flow.first

/**
 * Domain Use Case to delete a shooting profile and automatically
 * fall back active profile selection to the next most recently updated profile.
 */
class DeleteFavoriteProfileUseCase (
    private val repository: TargetRepository
) {
    suspend operator fun invoke(id: String): Result<Unit, DataError.LocalDatabase> {
        val existingProfiles = repository.getShootingProfiles().first()
        val wasActive = repository.activeProfile.first()?.id == id

        val deleteResult = repository.deleteShootingProfile(id)
        if (deleteResult is Result.Success) {
            if (wasActive) {
                val remainingProfiles = repository.getShootingProfiles().first()
                val nextActive = remainingProfiles
                    .filter { it.id != id }
                    .maxByOrNull { it.timestampEpochMillis }
                repository.setActiveShootingProfile(nextActive)
            }
        }

        return deleteResult
    }
}
