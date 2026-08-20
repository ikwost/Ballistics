package com.eli.testai

import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase

/**
 * Aggregates all Use Cases required by [MainActivityViewModel].
 */
data class MainActivityUseCases(
    val observeUserSettings: ObserveUserSettingsUseCase
)
