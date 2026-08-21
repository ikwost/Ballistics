package com.eli.testai.domain.usecase

import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Use Case for retrieving saved shooting profiles sorted with the active profile first,
 * followed by remaining profiles ordered by most recently updated timestamp descending.
 */
class GetFavoritesUseCase (
    private val repository: TargetRepository
) {
    operator fun invoke(): Flow<List<ShootingProfile>> {
        return combine(
            repository.getShootingProfiles(),
            repository.activeProfile
        ) { list, activeProfile ->
            val activeId = activeProfile?.id
            list.sortedWith(
                compareByDescending<ShootingProfile> { it.id == activeId || it.isActive }
                    .thenByDescending { it.timestampEpochMillis }
            )
        }
    }
}