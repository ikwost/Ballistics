package com.eli.testai.ui.favorites

import com.eli.testai.domain.usecase.CleanUpTempImageUseCase
import com.eli.testai.domain.usecase.GetProfileByIdUseCase
import com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.testai.domain.usecase.validation.ValidateProfileInputUseCase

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
    val prepareProfileDraft: com.eli.testai.domain.usecase.PrepareProfileDraftUseCase = com.eli.testai.domain.usecase.PrepareProfileDraftUseCase()
)
