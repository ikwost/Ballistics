package com.eli.ballisticspec.ui.settings.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.ui.settings.SettingsDialogState
import com.eli.ballisticspec.ui.settings.SettingsUiState

class SettingsUiStateProvider : PreviewParameterProvider<SettingsUiState> {
    override val values: Sequence<SettingsUiState> = sequenceOf(
        // S1: Metric System Default
        SettingsPreviewFixtures.defaults,
        // S2: Imperial System AMOLED Dark
        SettingsPreviewFixtures.defaults.copy(
            userSettings = SettingsPreviewFixtures.defaults.userSettings.copy(
                unitSystem = MeasurementUnitSystem.IMPERIAL,
                themeMode = ThemeMode.DARK
            )
        ),
        // S3: Imperial Light Mode
        SettingsPreviewFixtures.defaults.copy(
            userSettings = SettingsPreviewFixtures.defaults.userSettings.copy(
                unitSystem = MeasurementUnitSystem.IMPERIAL,
                themeMode = ThemeMode.LIGHT
            )
        ),
        // S4: Night Vision Mode (Green Phosphor)
        SettingsPreviewFixtures.defaults.copy(
            userSettings = SettingsPreviewFixtures.defaults.userSettings.copy(
                themeMode = ThemeMode.NIGHT_VISION,
                nightVisionColor = com.eli.ballisticspec.core.model.NightVisionColor.GREEN
            )
        ),
        // S5: Reset Confirmation Dialog Active
        SettingsPreviewFixtures.defaults.copy(
            dialogState = SettingsDialogState.ResetConfirmation
        ),
        // S5: Loading State
        SettingsUiState.Loading
    )
}
