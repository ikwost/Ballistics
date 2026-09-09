package com.eli.ballisticspec

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.ui.navigation.AppDestinations
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn

class MainActivityViewModel(
    useCases: MainActivityUseCases
) : ViewModel() {

    val userSettings: StateFlow<UserSettings?> = useCases.observeUserSettings()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val _deepLinkEvents = MutableSharedFlow<NavKey>(extraBufferCapacity = 1)
    val deepLinkEvents: SharedFlow<NavKey> = _deepLinkEvents.asSharedFlow()

    fun resolveDeepLink(intent: Intent?): NavKey {
        return AppDestinations.fromIntent(intent)
    }

    fun handleNewIntent(intent: Intent?) {
        val dest = AppDestinations.fromIntentOrNull(intent) ?: return
        _deepLinkEvents.tryEmit(dest)
    }
}
