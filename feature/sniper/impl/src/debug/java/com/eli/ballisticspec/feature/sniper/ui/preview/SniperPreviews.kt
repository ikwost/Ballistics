package com.eli.ballisticspec.feature.sniper.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.feature.sniper.ui.SniperHudScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState

@Preview(name = "Sniper HUD - no solution", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SniperNoSolutionPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        SniperHudScreen(
            uiState = SniperUiState(
                targetInput = com.eli.ballisticspec.core.model.SniperTargetInput(distanceMeters = 500f),
                isMetric = true
            ),
            onAction = {},
            onNavigateBack = {},
            onOpenDrawer = {}
        )
    }
}

@BallisticThemePreviews
@Composable
private fun SniperHudScreen_StateMatrix_Preview(
    @PreviewParameter(SniperHudUiStateProvider::class) state: SniperUiState
) {
    BallisticPreviewEnvironment {
        SniperHudScreen(
            uiState = state,
            onAction = {},
            onNavigateBack = {},
            onOpenDrawer = {}
        )
    }
}
