package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import dev.zacsweers.metro.Inject

/**
 * Retrieves all saved shooting profiles as a reactive stream.
 */
@Inject
class GetShootingProfilesUseCase(
    private val repository: TargetRepository
) {
    operator fun invoke(): Flow<List<ShootingProfile>> = repository.getShootingProfiles()
}
