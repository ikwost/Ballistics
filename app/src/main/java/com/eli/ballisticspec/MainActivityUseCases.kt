package com.eli.ballisticspec

import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase

/**
 * Aggregates all Use Cases required by [MainActivityViewModel].
 */
data class MainActivityUseCases(
    val observeUserSettings: ObserveUserSettingsUseCase
)
