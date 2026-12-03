package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ProfileDeleteFailure
import com.eli.ballisticspec.core.model.ProfileDeleteRetryContext
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.TargetRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case to delete a shooting profile and automatically
 * fall back active profile selection to the next most recently updated profile.
 */
@Inject
class DeleteFavoriteProfileUseCase(
    private val repository: TargetRepository,
    private val selectActiveProfile: SelectActiveProfileUseCase
) {
    suspend operator fun invoke(
        id: String,
        retryContext: ProfileDeleteRetryContext? = null
    ): Result<Unit, ProfileDeleteFailure> {
        require(retryContext == null || retryContext.deletedProfileId == id)
        var context = retryContext ?: ProfileDeleteRetryContext(id)
        try {
            if (!context.deleteCompleted) {
                val wasActive = repository.activeProfile.first()?.id == id
                if (repository.deleteShootingProfile(id) is Result.Error) {
                    return Result.Error(ProfileDeleteFailure(context))
                }
                context = context.copy(deleteCompleted = true)
                if (!wasActive) return Result.Success(Unit)
            }
            val currentActiveId = repository.activeProfile.first()?.id
            // An intervening selection or clear takes precedence over this old fallback.
            if (context.activeProfileObserved &&
                currentActiveId != context.observedActiveProfileId) return Result.Success(Unit)
            context = context.copy(
                observedActiveProfileId = currentActiveId,
                activeProfileObserved = true
            )

            val remainingProfiles = repository.getShootingProfiles().first().filter { it.id != id }
            val nextActive = if (context.fallbackResolved) {
                remainingProfiles.firstOrNull { it.id == context.fallbackProfileId }
            } else {
                remainingProfiles.maxByOrNull { it.timestampEpochMillis }
            }
            context = context.copy(fallbackResolved = true, fallbackProfileId = nextActive?.id)
            return when (selectActiveProfile(nextActive)) {
                is Result.Success -> Result.Success(Unit)
                is Result.Error -> {
                    // Selection may have changed the active profile before a later store failed.
                    // A failed observation must not retain the earlier snapshot as known.
                    context = context.copy(activeProfileObserved = false)
                    val activeAfterFailure = repository.activeProfile.first()?.id
                    context = context.copy(
                        observedActiveProfileId = activeAfterFailure,
                        activeProfileObserved = true
                    )
                    Result.Error(ProfileDeleteFailure(context))
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return Result.Error(ProfileDeleteFailure(context))
        }
    }
}
