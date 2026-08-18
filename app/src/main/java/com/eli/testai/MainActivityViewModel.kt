package com.eli.testai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class MainActivityViewModel(
    settingsRepository: UserSettingsRepository
) : ViewModel() {

    val userSettings: StateFlow<UserSettings> = settingsRepository.userSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings()
        )

    fun resolveDeepLink(intent: android.content.Intent?): androidx.navigation3.runtime.NavKey {
        val data = intent?.dataString ?: return com.eli.testai.ui.navigation.AppDestinations.TargetAnalysis
        return if (data.contains("ballistics")) {
            com.eli.testai.ui.navigation.AppDestinations.BallisticTable
        } else {
            com.eli.testai.ui.navigation.AppDestinations.TargetAnalysis
        }
    }
}

