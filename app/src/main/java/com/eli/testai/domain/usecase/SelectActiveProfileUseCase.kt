package com.eli.testai.domain.usecase

import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.ShootingProfile
import javax.inject.Inject

/**
 * Domain Use Case to set a shooting profile as the active selection for target analysis sessions.
 */
class SelectActiveProfileUseCase @Inject constructor(
    private val repository: TargetRepository
) {
    suspend operator fun invoke(profile: ShootingProfile) {
        repository.setActiveShootingProfile(profile)
    }
}
