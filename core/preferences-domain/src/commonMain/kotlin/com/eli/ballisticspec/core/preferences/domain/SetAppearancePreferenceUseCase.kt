package com.eli.ballisticspec.core.preferences.domain

import kotlinx.coroutines.CancellationException

sealed interface AppearanceMutationResult {
    data object Applied : AppearanceMutationResult

    data object Failed : AppearanceMutationResult
}

class SetAppearancePreferenceUseCase(
    private val repository: AppearancePreferencesRepository,
) {
    suspend operator fun invoke(change: AppearancePreferenceChange): AppearanceMutationResult {
        return try {
            repository.apply(change)
            AppearanceMutationResult.Applied
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            AppearanceMutationResult.Failed
        }
    }
}
