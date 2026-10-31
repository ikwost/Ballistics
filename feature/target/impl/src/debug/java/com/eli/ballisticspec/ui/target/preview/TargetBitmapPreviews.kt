package com.eli.ballisticspec.ui.target.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.ui.target.TargetAnalysisScreen
import com.eli.ballisticspec.ui.target.TargetAnalysisUiState
import com.eli.ballisticspec.ui.target.components.canvas.TargetBitmapState
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasCallbacks
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasOverlay
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasScannerState
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasState
import com.eli.ballisticspec.ui.target.util.UiPerspectiveQuad

@Composable
internal fun LoadedTargetPreview(state: TargetAnalysisUiState.Success, bitmap: TargetBitmapState = TargetBitmapPreviewFixtures.bitmap(), dark: Boolean = false) {
    BallisticPreviewEnvironment(darkTheme = dark) {
        TargetAnalysisScreen(
            uiState = state, onAction = {}, onOpenDrawer = {},
            visibleTopBarActions = state.visibleTopBarActions,
            hideInlineMetricButtons = state.hideInlineMetricButtons,
            predecodedBitmapState = bitmap
        )
    }
}

@Composable
private fun BitmapBranchPreview(bitmap: TargetBitmapState) {
    val state = TargetBitmapPreviewFixtures.calibratedEmpty
    BallisticPreviewEnvironment(darkTheme = false) {
        Box(Modifier.fillMaxSize()) {
            TargetCanvasOverlay(
                state = TargetCanvasState(
                    mode = state.mode, calibration = state.calibration, groups = state.groups,
                    activeGroupIndex = 0, impacts = state.impacts, result = state.result,
                    targetImageUri = if (bitmap == TargetBitmapState.Empty) null else state.targetImageUri,
                    showTargetGrid = false
                ),
                scannerState = TargetCanvasScannerState(), callbacks = TargetCanvasCallbacks(),
                predecodedBitmapState = bitmap
            )
        }
    }
}

@Preview(name = "Bitmap Empty", group = "Target bitmap", widthDp = 360, heightDp = 480, locale = "en")
@Composable
internal fun TargetBitmapEmptyPreview() = BitmapBranchPreview(TargetBitmapState.Empty)

@Preview(name = "Bitmap Loading", group = "Target bitmap", widthDp = 360, heightDp = 480, locale = "en")
@Composable
internal fun TargetBitmapLoadingPreview() = BitmapBranchPreview(TargetBitmapState.Loading)

@Preview(name = "Bitmap Error fallback", group = "Target bitmap", widthDp = 360, heightDp = 480, locale = "en")
@Composable
internal fun TargetBitmapErrorPreview() = BitmapBranchPreview(TargetBitmapState.Error(stringResource(R.string.err_target_image_load_failed)))

@Preview(name = "Bitmap Success", group = "Target bitmap", widthDp = 360, heightDp = 480, locale = "en")
@Composable
internal fun TargetBitmapSuccessPreview() = BitmapBranchPreview(TargetBitmapPreviewFixtures.bitmap())

@Preview(name = "Calibration pending", group = "Target loaded", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun TargetCalibrationPendingPreview() = LoadedTargetPreview(TargetBitmapPreviewFixtures.calibrationPending)

@Preview(name = "Calibrated empty group", group = "Target loaded", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun TargetCalibratedEmptyPreview() = LoadedTargetPreview(TargetBitmapPreviewFixtures.calibratedEmpty)

@Preview(name = "Five shots with overlap", group = "Target loaded", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun TargetFiveShotPreview() = LoadedTargetPreview(TargetBitmapPreviewFixtures.populated)

@Preview(name = "Multiple groups", group = "Target loaded", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun TargetMultipleGroupsPreview() = LoadedTargetPreview(TargetBitmapPreviewFixtures.multipleGroups)

@Composable
private fun ScannerPreview(valid: Boolean, processing: Boolean = false) {
    // Scanner corners are physical display pixels, unlike normalized impacts.
    // At these fixed bounds the width-fitted 800x1000 image occupies 360x450 dp, top aligned.
    val density = LocalDensity.current.density
    val quad = UiPerspectiveQuad(
        topLeft = PointF(36f * density, 45f * density),
        topRight = PointF(324f * density, 45f * density),
        bottomRight = PointF((if (valid) 324f else 20f) * density, 405f * density),
        bottomLeft = PointF((if (valid) 36f else 340f) * density, 405f * density)
    )
    LoadedTargetPreview(TargetBitmapPreviewFixtures.calibratedEmpty.copy(isScannerMode = true, scannerQuad = quad, isScannerProcessing = processing))
}

@Preview(name = "Scanner valid quad", group = "Target loaded", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun TargetScannerValidPreview() = ScannerPreview(valid = true)

@Preview(name = "Scanner invalid quad", group = "Target loaded", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun TargetScannerInvalidPreview() = ScannerPreview(valid = false)

@Preview(name = "Scanner processing", group = "Target loaded", widthDp = 360, heightDp = 800, locale = "en")
@Composable
internal fun TargetScannerProcessingPreview() = ScannerPreview(valid = true, processing = true)
