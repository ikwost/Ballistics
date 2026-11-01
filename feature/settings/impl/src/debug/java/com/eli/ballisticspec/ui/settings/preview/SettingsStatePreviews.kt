package com.eli.ballisticspec.ui.settings.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.ui.settings.SettingsDialogState
import com.eli.ballisticspec.ui.settings.SettingsStateContent
import com.eli.ballisticspec.ui.settings.SettingsUiState

@Composable
private fun SettingsStatePreview(state: SettingsUiState) {
    BallisticPreviewEnvironment(darkTheme = false) {
        SettingsStateContent(uiState = state, onAction = {}, onNavigateBack = {})
    }
}

@Preview(name = "Settings state - loading", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsLoadingPreview() = SettingsStatePreview(SettingsUiState.Loading)

@Preview(name = "Settings state - error", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsErrorPreview() = SettingsStatePreview(
    SettingsUiState.Error(message = stringResource(R.string.err_settings_load_failed))
)

@Preview(name = "Settings state - ready", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsReadyStatePreview() = SettingsStatePreview(SettingsPreviewFixtures.defaults)

@Preview(name = "Settings state - reset confirmation", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsResetConfirmationPreview() = SettingsStatePreview(
    SettingsPreviewFixtures.defaults.copy(dialogState = SettingsDialogState.ResetConfirmation)
)

@BallisticThemePreviews
@Composable
private fun SettingsScreen_StateMatrix_Preview(
    @PreviewParameter(SettingsUiStateProvider::class) state: SettingsUiState
) {
    BallisticPreviewEnvironment {
        SettingsStateContent(uiState = state, onAction = {}, onNavigateBack = {})
    }
}
