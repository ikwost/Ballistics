package com.eli.testai.ui.favorites

import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase

/**
 * Aggregates all Use Cases required by [FavoritesViewModel].
 */
data class FavoritesUseCases(
    val getFavorites: GetFavoritesUseCase,
    val selectActiveProfile: SelectActiveProfileUseCase,
    val deleteFavoriteProfile: DeleteFavoriteProfileUseCase
)
