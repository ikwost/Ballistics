package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import dev.zacsweers.metro.Inject

/**
 * Observes the currently active shooting profile as a reactive Flow.
 */
@Inject
class ObserveActiveProfileUseCase(
    private val repository: TargetRepository
) {
    operator fun invoke(): Flow<ShootingProfile?> = repository.activeProfile
}
