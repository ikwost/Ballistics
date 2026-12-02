package com.eli.ballisticspec.core.preferences.data

import androidx.datastore.core.DataStore
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DataStoreAppearancePreferencesRepository(
    private val store: DataStore<StoredAppearanceRecord>
) : AppearancePreferencesRepository {
    override val appearancePreferences = store.data.map { record ->
        AppearancePreferences(theme = record.theme, language = record.language)
    }.distinctUntilChanged()

    override suspend fun apply(change: AppearancePreferenceChange) {
        store.updateData { current ->
            when (change) {
                is AppearancePreferenceChange.SelectLanguage -> current.copy(language = change.language)
                is AppearancePreferenceChange.SelectTheme -> current.copy(theme = when (change.theme) {
                    ThemeChoice.System -> AppearanceTheme.System
                    ThemeChoice.Light -> AppearanceTheme.Light
                    ThemeChoice.Dark -> AppearanceTheme.Dark
                })
            }
        }
    }
}
