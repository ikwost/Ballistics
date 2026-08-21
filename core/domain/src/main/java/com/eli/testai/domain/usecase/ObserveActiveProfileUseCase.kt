package com.eli.testai.domain.usecase

import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow

/**
 * Observes the currently active shooting profile as a reactive Flow.
 */
class ObserveActiveProfileUseCase(
    private val repository: TargetRepository
) {
    operator fun invoke(): Flow<ShootingProfile?> = repository.activeProfile
}
