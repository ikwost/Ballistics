package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.preferences.data.UserSettingsAppearancePreferencesAdapter
import com.eli.ballisticspec.core.preferences.data.createIosUserSettingsRepository
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin

/** The iOS app owns one instance for its settings lifetime. */
class IosAppearanceSettings {
    private val storeJob = SupervisorJob()

    val repository: AppearancePreferencesRepository = UserSettingsAppearancePreferencesAdapter(
        createIosUserSettingsRepository(CoroutineScope(storeJob + Dispatchers.Default))
    )

    /** Releases the settings file before the app opens a replacement instance. */
    suspend fun close() {
        storeJob.cancelAndJoin()
    }
}
