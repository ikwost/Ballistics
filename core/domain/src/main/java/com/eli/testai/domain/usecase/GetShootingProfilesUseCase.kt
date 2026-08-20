package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow

/**
 * Retrieves all saved shooting profiles as a reactive stream.
 */
class GetShootingProfilesUseCase(
    private val repository: TargetRepository
) {
    operator fun invoke(): Flow<List<ShootingProfile>> = repository.getShootingProfiles()
}
