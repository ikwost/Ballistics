package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.repository.TargetRepository

/**
 * Domain Use Case to set a shooting profile as the active selection for target analysis sessions.
 */
class SelectActiveProfileUseCase (
    private val repository: TargetRepository
) {
    suspend operator fun invoke(profile: ShootingProfile) {
        repository.setActiveShootingProfile(profile)
    }
}

