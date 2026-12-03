package com.eli.ballisticspec

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation3.runtime.NavKey
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.ui.navigation.AppDestinations
import com.eli.ballisticspec.ui.navigation.toNavKey
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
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

    fun resolveStartDestination(
        intent: Intent?,
        defaultStartScreen: AppStartScreen = userSettings.value?.startScreen ?: AppStartScreen.TARGET_ANALYSIS
    ): NavKey {
        return AppDestinations.fromIntent(intent, fallback = defaultStartScreen.toNavKey())
    }

    fun resolveDeepLink(intent: Intent?): NavKey {
        return resolveStartDestination(intent)
    }

    fun handleNewIntent(intent: Intent?) {
        val dest = AppDestinations.fromIntentOrNull(intent) ?: return
        _deepLinkEvents.tryEmit(dest)
    }
}
