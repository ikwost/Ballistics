package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.GetFavoritesUseCase
import com.eli.ballisticspec.domain.usecase.SelectActiveProfileUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Aggregates all Use Cases required by [FavoritesViewModel].
 */
@SingleIn(AppScope::class)
@Inject
data class FavoritesUseCases(
    val getFavorites: GetFavoritesUseCase,
    val selectActiveProfile: SelectActiveProfileUseCase,
    val deleteFavoriteProfile: DeleteFavoriteProfileUseCase
)
