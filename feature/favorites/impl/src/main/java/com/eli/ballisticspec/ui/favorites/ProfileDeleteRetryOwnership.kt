package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.core.model.ProfileDeleteFailure
import com.eli.ballisticspec.core.model.ProfileDeleteRetryContext
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.usecase.DeleteFavoriteProfileUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Owned by the existing Favorites ViewModel; no durable retry or navigation lifetime. */
internal class ProfileDeleteRetryOwnership {
    private var context: ProfileDeleteRetryContext? = null
    private var supersededCompletedId: String? = null
    private val pendingId = MutableStateFlow<String?>(null)
    val retryId = pendingId.asStateFlow()

    fun selectionSucceeded() {
        supersededCompletedId = context?.takeIf { it.deleteCompleted }?.deletedProfileId
        context = null
        pendingId.value = null
    }

    suspend fun delete(id: String, useCase: DeleteFavoriteProfileUseCase): Result<Unit, ProfileDeleteFailure> {
        context?.takeIf { it.deletedProfileId != id }?.let {
            // Finish or supersede the pending synchronization before deleting another row.
            return Result.Error(ProfileDeleteFailure(it))
        }
        if (supersededCompletedId == id) {
            supersededCompletedId = null
            return Result.Success(Unit)
        }
        val result = useCase(id, context?.takeIf { it.deletedProfileId == id })
        when (result) {
            is Result.Success -> {
                context = null
                pendingId.value = null
            }
            is Result.Error -> {
                context = result.error.retryContext
                pendingId.value = id
            }
        }
        return result
    }
}
