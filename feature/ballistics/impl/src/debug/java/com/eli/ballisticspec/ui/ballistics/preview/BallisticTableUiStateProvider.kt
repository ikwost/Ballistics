package com.eli.ballisticspec.ui.ballistics.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiState

class BallisticTableUiStateProvider : PreviewParameterProvider<BallisticTableUiState> {
    override val values: Sequence<BallisticTableUiState> = sequenceOf(
        // S1: Standard 1000m Metric Table
        BallisticTablePreviewFixtures.populated,
        // S2: Alternate MIL columns / Custom Distances
        BallisticTablePreviewFixtures.alternate,
        // S3: Imperial Unit System (Yards, Inches, FPS)
        BallisticTablePreviewFixtures.populated.copy(
            params = BallisticTablePreviewFixtures.params.copy(unitSystem = MeasurementUnitSystem.IMPERIAL)
        ),
        // S4: Zero Muzzle Velocity Solver Error
        BallisticTableUiState.Error(
            message = "Muzzle velocity must be greater than zero",
            params = BallisticTablePreviewFixtures.params
        ),
        // S5: Solver Computing / Loading State
        BallisticTableUiState.Loading
    )
}
