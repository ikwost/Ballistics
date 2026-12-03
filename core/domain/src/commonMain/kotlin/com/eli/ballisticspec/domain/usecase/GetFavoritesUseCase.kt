package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import dev.zacsweers.metro.Inject

/**
 * Use Case for retrieving saved shooting profiles sorted with the active profile first,
 * followed by remaining profiles ordered by most recently updated timestamp descending.
 */
@Inject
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