package com.eli.ballisticspec.ui.target.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.TargetAnalysisUiState
import kotlinx.collections.immutable.persistentListOf

class TargetAnalysisUiStateProvider : PreviewParameterProvider<TargetAnalysisUiState> {
    override val values: Sequence<TargetAnalysisUiState> = sequenceOf(
        // S1: Nominal 5-Shot Group Populated
        TargetBitmapPreviewFixtures.populated,
        // S2: Uncalibrated Photo / Empty
        TargetBitmapPreviewFixtures.calibratedEmpty.copy(calibration = TargetCalibration()),
        // S3: Scanner Perspective Quad Adjustment
        TargetBitmapPreviewFixtures.calibratedEmpty.copy(isScannerMode = true),
        // S4: Calculation or Texture Load Error
        TargetAnalysisUiState.Error(message = "Corrupted target bitmap texture"),
        // S5: Multi-Group (Group 1 Red, Group 2 Blue)
        TargetBitmapPreviewFixtures.multipleGroups,
        // S6: Single Shot Boundary (Extreme Spread = 0)
        TargetBitmapPreviewFixtures.calibratedEmpty.copy(
            groups = persistentListOf(
                TargetBitmapPreviewFixtures.fiveShot.copy(
                    impacts = persistentListOf(BulletImpact("single-shot", PointF(0.5f, 0.5f))),
                    result = null
                )
            )
        ),
        // S7: Processing / Loading Overlay Active
        TargetAnalysisUiState.Loading
    )
}
