package com.eli.testai.ui.settings

import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.ResetUserSettingsUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase

/**
 * Aggregates all Use Cases required by [SettingsViewModel].
 */
data class SettingsUseCases(
    val observeUserSettings: ObserveUserSettingsUseCase,
    val updateUserSettings: UpdateUserSettingsUseCase,
    val resetUserSettings: ResetUserSettingsUseCase
)
