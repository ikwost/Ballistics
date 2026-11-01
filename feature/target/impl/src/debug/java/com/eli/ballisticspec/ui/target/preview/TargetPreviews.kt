package com.eli.ballisticspec.ui.target.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.ui.target.TargetAnalysisScreen
import com.eli.ballisticspec.ui.target.TargetAnalysisUiState
import kotlinx.collections.immutable.persistentListOf

internal object TargetPreviewFixtures {
    val noPhoto = TargetAnalysisUiState.Success(
        groups = persistentListOf(ShotGroup(id = "preview-group", name = "Group 1", colorHex = 0xFF006C40L))
    )
}

@Composable
private fun TargetPreview(state: TargetAnalysisUiState) {
    val success = state as? TargetAnalysisUiState.Success
    BallisticPreviewEnvironment(darkTheme = false) {
        TargetAnalysisScreen(
            uiState = state, onAction = {}, onOpenDrawer = {},
            visibleTopBarActions = success?.visibleTopBarActions ?: TopBarAction.entries,
            hideInlineMetricButtons = success?.hideInlineMetricButtons ?: true,
            onPickGalleryPhoto = {}, onTakeCameraPhoto = {}, onLaunchMlKitScanner = {}, isImportingPhoto = false
        )
    }
}

@Preview(name = "Target - loading", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TargetLoadingPreview() = TargetPreview(TargetAnalysisUiState.Loading)

@Preview(name = "Target - screen error", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TargetErrorPreview() = TargetPreview(
    TargetAnalysisUiState.Error(message = stringResource(R.string.err_target_image_load_failed))
)

@Preview(name = "Target - no photo Success", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun TargetNoPhotoPreview() = TargetPreview(TargetPreviewFixtures.noPhoto)

@BallisticThemePreviews
@Composable
private fun TargetAnalysisScreen_StateMatrix_Preview(
    @PreviewParameter(TargetAnalysisUiStateProvider::class) state: TargetAnalysisUiState
) {
    val success = state as? TargetAnalysisUiState.Success
    BallisticPreviewEnvironment {
        TargetAnalysisScreen(
            uiState = state,
            onAction = {},
            onOpenDrawer = {},
            visibleTopBarActions = success?.visibleTopBarActions ?: TopBarAction.entries,
            hideInlineMetricButtons = success?.hideInlineMetricButtons ?: true,
            onPickGalleryPhoto = {},
            onTakeCameraPhoto = {},
            onLaunchMlKitScanner = {},
            isImportingPhoto = false
        )
    }
}
