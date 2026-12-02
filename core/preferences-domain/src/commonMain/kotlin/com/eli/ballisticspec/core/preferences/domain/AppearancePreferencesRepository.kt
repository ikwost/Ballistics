package com.eli.ballisticspec.core.preferences.domain

import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import kotlinx.coroutines.flow.Flow

interface AppearancePreferencesRepository {
    val appearancePreferences: Flow<AppearancePreferences>

    /**
     * Applies one field to the current record within a single store transaction. Returns after
     * the transaction completes, including when the selected value is already stored.
     */
    suspend fun apply(change: AppearancePreferenceChange)
}
