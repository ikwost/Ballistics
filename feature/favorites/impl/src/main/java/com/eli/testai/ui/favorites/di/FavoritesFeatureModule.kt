package com.eli.testai.ui.favorites.di

import com.eli.testai.ui.favorites.AddEditProfileUseCases
import com.eli.testai.ui.favorites.AddEditProfileViewModel
import com.eli.testai.ui.favorites.FavoritesUseCases
import com.eli.testai.ui.favorites.FavoritesViewModel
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
