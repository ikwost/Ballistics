package com.eli.ballisticspec.feature.settings.presentation

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.localization.UiText
import com.eli.ballisticspec.core.preferences.domain.AppearanceMutationResult
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.SetAppearancePreferenceUseCase

sealed interface AppearanceHandleOutcome {
    data object Applied : AppearanceHandleOutcome
    data class Failed(val message: UiText.Keyed) : AppearanceHandleOutcome
}

class AppearanceActionHandler(
    private val setAppearancePreference: SetAppearancePreferenceUseCase
) {
    suspend fun handle(change: AppearancePreferenceChange): AppearanceHandleOutcome =
        when (setAppearancePreference(change)) {
            AppearanceMutationResult.Applied -> AppearanceHandleOutcome.Applied
            AppearanceMutationResult.Failed ->
                AppearanceHandleOutcome.Failed(UiText.Keyed(StringKey.SettingsSaveFailed))
        }
}
