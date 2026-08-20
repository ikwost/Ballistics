package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.repository.TargetRepository
import kotlinx.coroutines.flow.StateFlow

/**
 * Observes the currently active shooting profile as a reactive StateFlow.
 */
class ObserveActiveProfileUseCase(
    private val repository: TargetRepository
) {
    operator fun invoke(): StateFlow<ShootingProfile?> = repository.activeProfile
}
