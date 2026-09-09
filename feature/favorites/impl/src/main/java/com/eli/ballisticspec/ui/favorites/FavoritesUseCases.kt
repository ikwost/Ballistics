package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.GetFavoritesUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase

/**
 * Aggregates all Use Cases required by [FavoritesViewModel].
 */
data class FavoritesUseCases(
    val getFavorites: GetFavoritesUseCase,
    val selectActiveProfile: SelectActiveProfileUseCase,
    val deleteFavoriteProfile: DeleteFavoriteProfileUseCase
)
