package com.eli.ballisticspec.ui.favorites.di

import com.eli.ballisticspec.ui.favorites.AddEditProfileUseCases
import com.eli.ballisticspec.ui.favorites.AddEditProfileViewModel
import com.eli.ballisticspec.ui.favorites.FavoritesUseCases
import com.eli.ballisticspec.ui.favorites.FavoritesViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val favoritesFeatureModule = module {
    single {
        AddEditProfileUseCases(
            saveFavoriteProfile = get(),
            validateProfileInput = get(),
            getProfileById = get(),
            cleanUpTempImage = get(),
            observeActiveCalibration = get(),
            observeUserSettings = get(),
            prepareProfileDraft = get()
        )
    }

    single {
        FavoritesUseCases(
            getFavorites = get(),
            selectActiveProfile = get(),
            deleteFavoriteProfile = get()
        )
    }

    viewModelOf(::AddEditProfileViewModel)
    viewModelOf(::FavoritesViewModel)
}
