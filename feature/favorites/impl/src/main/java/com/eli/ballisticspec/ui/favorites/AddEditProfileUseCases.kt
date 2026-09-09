package com.eli.ballisticspec.ui.favorites

import com.eli.ballisticspec.domain.usecase.CleanUpTempImageUseCase
import com.eli.ballisticspec.domain.usecase.GetProfileByIdUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import com.eli.ballisticspec.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.ballisticspec.domain.usecase.validation.ValidateProfileInputUseCase

/**
 * Aggregates all Use Cases required by [AddEditProfileViewModel].
 */
data class AddEditProfileUseCases(
    val saveFavoriteProfile: SaveFavoriteProfileUseCase,
    val validateProfileInput: ValidateProfileInputUseCase,
    val getProfileById: GetProfileByIdUseCase,
    val cleanUpTempImage: CleanUpTempImageUseCase,
    val observeActiveCalibration: ObserveActiveCalibrationUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val prepareProfileDraft: com.eli.ballisticspec.domain.usecase.PrepareProfileDraftUseCase = com.eli.ballisticspec.domain.usecase.PrepareProfileDraftUseCase()
)
