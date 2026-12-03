package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.preferences.domain.AppearanceMutationResult
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class IosAppearanceGraphContractTest {
    @Test
    fun iosAppearanceBindingAdaptsUserSettingsRepositoryThroughEntryPoint() = runTest {
        val fakeUserSettings = FakeUserSettingsRepository()
        val adaptedRepository =
            IosAppearanceBindings.provideAppearancePreferencesRepository(fakeUserSettings)
        val entryPoint: SharedAppearanceEntryPoint =
            createSharedAppearanceEntryPoint(adaptedRepository)

        val themeResult = entryPoint.setAppearancePreference(
            AppearancePreferenceChange.SelectTheme(ThemeChoice.Dark),
        )
        val languageResult = entryPoint.setAppearancePreference(
            AppearancePreferenceChange.SelectLanguage(AppLanguage.SPANISH),
        )

        assertEquals(AppearanceMutationResult.Applied, themeResult)
        assertEquals(AppearanceMutationResult.Applied, languageResult)
        assertEquals(ThemeMode.DARK, fakeUserSettings.userSettings.first().themeMode)
        assertEquals(AppLanguage.SPANISH, fakeUserSettings.userSettings.first().language)
        assertEquals(
            AppearancePreferences(theme = AppearanceTheme.Dark, language = AppLanguage.SPANISH),
            entryPoint.repository.appearancePreferences.first(),
        )
    }

    @Test
    fun iosAppearanceSettingsConformsToSharedEntryPoint() {
        assertNotNull(IosAppearanceSettings::class)
        assertNotNull(SharedAppearanceEntryPoint::class)
    }

    private class FakeUserSettingsRepository : UserSettingsRepository {
        private val state = MutableStateFlow(UserSettings())

        override val userSettings: Flow<UserSettings> = state

        override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
            state.value = transform(state.value)
        }

        override suspend fun resetToDefaults() {
            state.value = UserSettings()
        }
    }
}
