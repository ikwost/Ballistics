package com.eli.testai.domain.usecase

import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.ShootingProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Use Case for retrieving saved shooting profiles sorted with the active profile first,
 * followed by remaining profiles ordered by most recently updated timestamp descending.
 */
class GetFavoritesUseCase @Inject constructor(
    private val repository: TargetRepository
) {
    val activeProfile: StateFlow<ShootingProfile?> = repository.activeProfile

    fun getProfiles(): Flow<List<ShootingProfile>> {
        return repository.getShootingProfiles().map { list ->
            val activeId = activeProfile.value?.id
            list.sortedWith(
                compareByDescending<ShootingProfile> { it.id == activeId || it.isActive }
                    .thenByDescending { it.timestampEpochMillis }
            )
        }
    }
}
