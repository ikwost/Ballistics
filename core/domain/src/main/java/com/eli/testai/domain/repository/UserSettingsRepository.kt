package com.eli.testai.domain.repository

import com.eli.testai.core.model.UserSettings
import kotlinx.coroutines.flow.StateFlow

interface UserSettingsRepository {
    val userSettings: StateFlow<UserSettings>
    suspend fun updateSettings(transform: (UserSettings) -> UserSettings)
    suspend fun resetToDefaults()
}

