package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.first

/**
 * Retrieves a single shooting profile by ID from persistent storage.
 */
class GetProfileByIdUseCase(
    private val repository: TargetRepository
) {
    suspend operator fun invoke(id: String): ShootingProfile? {
        return repository.getShootingProfiles().first().find { it.id == id }
    }
}
