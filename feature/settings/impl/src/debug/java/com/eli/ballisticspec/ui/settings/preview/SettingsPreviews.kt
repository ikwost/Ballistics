package com.eli.ballisticspec.ui.settings.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.ui.settings.SettingsScreen
import com.eli.ballisticspec.ui.settings.SettingsUiState

internal object SettingsPreviewFixtures {
    val defaults = SettingsUiState.Success(
        userSettings = UserSettings(themeMode = ThemeMode.LIGHT, language = AppLanguage.ENGLISH_US)
    )
}

@Preview(name = "Settings - defaults", widthDp = 360, heightDp = 1200, locale = "en")
@Composable
private fun SettingsDefaultsPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        SettingsScreen(uiState = SettingsPreviewFixtures.defaults, onAction = {}, onNavigateBack = {})
    }
}

@Preview(name = "Settings - tablet expanded", widthDp = 840, heightDp = 1000, locale = "en")
@Composable
private fun SettingsTabletPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        SettingsScreen(
            uiState = SettingsPreviewFixtures.defaults.copy(
                userSettings = SettingsPreviewFixtures.defaults.userSettings.copy(
                    keepScreenOn = true,
                    startScreen = AppStartScreen.BALLISTIC_TABLE
                )
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview(name = "Settings - German large text", widthDp = 360, heightDp = 800, locale = "de", fontScale = 1.3f)
@Composable
private fun SettingsGermanPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        SettingsScreen(uiState = SettingsPreviewFixtures.defaults.copy(userSettings = SettingsPreviewFixtures.defaults.userSettings.copy(language = AppLanguage.entries.first { it.code == "de" })), onAction = {}, onNavigateBack = {})
    }
}

@Preview(name = "Settings - Arabic dark", widthDp = 360, heightDp = 800, locale = "ar")
@Composable
private fun SettingsArabicPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        BallisticPreviewEnvironment(darkTheme = true) {
            SettingsScreen(uiState = SettingsPreviewFixtures.defaults.copy(userSettings = SettingsPreviewFixtures.defaults.userSettings.copy(themeMode = ThemeMode.DARK, language = AppLanguage.ARABIC_EGYPT)), onAction = {}, onNavigateBack = {})
        }
    }
}

@Preview(name = "Settings - Night Vision", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsNightVisionPreview() {
    BallisticPreviewEnvironment(
        darkTheme = true,
        nightVision = true,
        nightVisionPalette = com.eli.ballisticspec.core.designsystem.ui.theme.BallisticNightVisionPalette.GREEN
    ) {
        SettingsScreen(
            uiState = SettingsPreviewFixtures.defaults.copy(
                userSettings = SettingsPreviewFixtures.defaults.userSettings.copy(
                    themeMode = ThemeMode.NIGHT_VISION,
                    nightVisionColor = com.eli.ballisticspec.core.model.NightVisionColor.GREEN
                )
            ),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
