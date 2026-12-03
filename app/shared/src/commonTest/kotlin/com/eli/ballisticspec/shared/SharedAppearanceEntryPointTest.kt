package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.localization.StringKey
import com.eli.ballisticspec.core.localization.UiText
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.preferences.domain.AppearanceMutationResult
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class SharedAppearanceEntryPointTest {
    @Test
    fun entryPointWiresRepositoryAndAppliesThemeAndLanguageChanges() = runTest {
        val repository = FakeAppearancePreferencesRepository()
        val entryPoint = createSharedAppearanceEntryPoint(repository)

        assertSame(repository, entryPoint.repository)

        val themeResult = entryPoint.setAppearancePreference(
            AppearancePreferenceChange.SelectTheme(ThemeChoice.Dark),
        )
        val languageResult = entryPoint.setAppearancePreference(
            AppearancePreferenceChange.SelectLanguage(AppLanguage.FRENCH),
        )

        assertEquals(AppearanceMutationResult.Applied, themeResult)
        assertEquals(AppearanceMutationResult.Applied, languageResult)
        assertEquals(
            AppearancePreferences(theme = AppearanceTheme.Dark, language = AppLanguage.FRENCH),
            entryPoint.repository.appearancePreferences.first(),
        )
    }

    @Test
    fun repositoryWriteFailureReturnsFailedAndExportsLocalizationKeys() = runTest {
        val repository = FakeAppearancePreferencesRepository(
            failure = IllegalStateException("disk full"),
        )
        val entryPoint = createSharedAppearanceEntryPoint(repository)

        val result = entryPoint.setAppearancePreference(
            AppearancePreferenceChange.SelectTheme(ThemeChoice.Light),
        )

        assertEquals(AppearanceMutationResult.Failed, result)
        assertEquals(
            AppearancePreferences(theme = AppearanceTheme.System, language = AppLanguage.SYSTEM),
            entryPoint.repository.appearancePreferences.first(),
        )

        val saveFailedText: UiText = UiText.Keyed(StringKey.SettingsSaveFailed)
        val keyed = saveFailedText as UiText.Keyed
        assertEquals("err_settings_save_failed", keyed.key.stableCode)
        assertEquals("settings_title", StringKey.SettingsTitle.stableCode)
        assertEquals("err_settings_load_failed", StringKey.SettingsLoadFailed.stableCode)
    }

    @Test
    fun cancellationPropagatesWithoutBeingConvertedToFailed() = runTest {
        val repository = FakeAppearancePreferencesRepository(
            failure = CancellationException("cancelled"),
        )
        val entryPoint = createSharedAppearanceEntryPoint(repository)

        assertFailsWith<CancellationException> {
            entryPoint.setAppearancePreference(
                AppearancePreferenceChange.SelectLanguage(AppLanguage.GERMAN),
            )
        }
    }

    private class FakeAppearancePreferencesRepository(
        initial: AppearancePreferences = AppearancePreferences(),
        private val failure: Throwable? = null,
    ) : AppearancePreferencesRepository {
        private val state = MutableStateFlow(initial)

        override val appearancePreferences: Flow<AppearancePreferences> = state

        override suspend fun apply(change: AppearancePreferenceChange) {
            failure?.let { throw it }
            state.value = when (change) {
                is AppearancePreferenceChange.SelectTheme -> state.value.copy(
                    theme = when (change.theme) {
                        ThemeChoice.System -> AppearanceTheme.System
                        ThemeChoice.Light -> AppearanceTheme.Light
                        ThemeChoice.Dark -> AppearanceTheme.Dark
                    },
                )
                is AppearancePreferenceChange.SelectLanguage -> state.value.copy(
                    language = change.language,
                )
            }
        }
    }
}
