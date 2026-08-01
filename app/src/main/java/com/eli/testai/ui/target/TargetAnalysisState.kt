package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.util.PerspectiveQuad

/**
 * Mode Step for Ballistic-X workflow
 */
enum class AnalysisMode {
    CALIBRATE_SCALE,
    SET_AIM_POINT,
    MARK_IMPACTS
}

/**
 * Palette of colors for multi-group tracking
 */
val GROUP_COLORS = listOf(
    0xFFFF3D00, // Red
    0xFF00E676, // Green
    0xFF29B6F6, // Blue
    0xFFFFD600, // Yellow
    0xFFE040FB  // Purple
)

/**
 * Sealed MVI UiState hierarchy following Now in Android (NiA) architecture
 */
sealed interface TargetAnalysisUiState {
    data object Loading : TargetAnalysisUiState

    data class Success(
        val mode: AnalysisMode = AnalysisMode.CALIBRATE_SCALE,
        val targetImageUri: String? = null,
        val imageRotationDegrees: Float = 0f,
        val calibration: TargetCalibration = TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            caliber = CaliberPreset.CAL_223_REM,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            metadata = TargetMetadata()
        ),
        val groups: List<ShotGroup> = listOf(
            ShotGroup(
                id = "group_a",
                name = "A",
                colorHex = GROUP_COLORS[0],
                aimPoint = null,
                impacts = emptyList()
            )
        ),
        val activeGroupIndex: Int = 0,
        val showStatsCard: Boolean = true,
        val showTargetGrid: Boolean = false,
        val showMetadataDialog: Boolean = false,
        val zoomScale: Float = 1.0f,
        val showGroupRow: Boolean = false,
        val isPerspectiveMode: Boolean = false,
        val perspectiveQuad: PerspectiveQuad? = null,
        val originalTargetImageUri: String? = null,
        val isPerspectiveProcessing: Boolean = false,
        val isCropMode: Boolean = false,
        val cropRect: com.eli.testai.domain.util.CropRect? = null,
        val isCropProcessing: Boolean = false
    ) : TargetAnalysisUiState {
        val activeGroup: ShotGroup?
            get() = groups.getOrNull(activeGroupIndex)

        val impacts: List<BulletImpact>
            get() = activeGroup?.impacts ?: emptyList()

        val result: ShotGroupResult?
            get() = activeGroup?.result

        val isQuadValid: Boolean
            get() {
                val q = perspectiveQuad ?: return false
                return com.eli.testai.domain.util.PerspectiveWarpUtil.isConvexQuad(q)
            }

        val isCropRectValid: Boolean
            get() {
                val r = cropRect ?: return false
                return r.width >= 20f && r.height >= 20f
            }
    }

    data class Error(val message: String) : TargetAnalysisUiState
}

/**
 * Sealed MVI UiAction for user intents
 */
sealed interface TargetAnalysisUiAction {
    data class SetTargetImageUri(val uriString: String?) : TargetAnalysisUiAction
    data object ClearTargetImage : TargetAnalysisUiAction
    data class RotateTargetImage(val canvasWidth: Float = 0f, val canvasHeight: Float = 0f) : TargetAnalysisUiAction
    data class SetReferenceP1(val offset: Offset) : TargetAnalysisUiAction
    data class SetReferenceP2(val offset: Offset) : TargetAnalysisUiAction
    data class UpdateReferenceLength(val length: Float) : TargetAnalysisUiAction
    data class SelectGunType(val gunType: com.eli.testai.domain.model.GunTypePreset) : TargetAnalysisUiAction
    data class UpdateRiserHeight(val heightInches: Float) : TargetAnalysisUiAction
    data class SelectUnit(val unit: MeasurementUnit) : TargetAnalysisUiAction
    data class SelectTurretIncrement(val increment: TurretIncrement) : TargetAnalysisUiAction
    data class UpdateDistance(val yards: Float) : TargetAnalysisUiAction
    data class UpdateZeroDistance(val yards: Float) : TargetAnalysisUiAction
    data class UpdateSightHeight(val heightInches: Float) : TargetAnalysisUiAction
    data class SelectDistanceUnit(val unit: com.eli.testai.domain.model.DistanceUnit) : TargetAnalysisUiAction
    data class SelectCaliber(val caliber: CaliberPreset) : TargetAnalysisUiAction
    data class SetAimPoint(val offset: Offset?) : TargetAnalysisUiAction
    data class AddImpact(val offset: Offset) : TargetAnalysisUiAction
    data class UpdateImpactOffset(val index: Int, val offset: Offset) : TargetAnalysisUiAction
    data object UndoImpact : TargetAnalysisUiAction
    data object ClearAllImpacts : TargetAnalysisUiAction
    data object ResetCalibration : TargetAnalysisUiAction
    data class SetMode(val mode: AnalysisMode) : TargetAnalysisUiAction
    data object ToggleStatsCard : TargetAnalysisUiAction
    data object ToggleTargetGrid : TargetAnalysisUiAction
    data object ToggleGroupRow : TargetAnalysisUiAction
    data object AddGroup : TargetAnalysisUiAction
    data class SelectGroup(val index: Int) : TargetAnalysisUiAction
    data class UpdateMetadata(val metadata: TargetMetadata) : TargetAnalysisUiAction
    data class ToggleMetadataDialog(val show: Boolean) : TargetAnalysisUiAction
    data class SetZoomScale(val scale: Float) : TargetAnalysisUiAction
    data class StartPerspectiveEdit(val canvasWidth: Float, val canvasHeight: Float, val bitmapWidth: Int = 1000, val bitmapHeight: Int = 1000) : TargetAnalysisUiAction
    data class UpdatePerspectiveCorner(val cornerIndex: Int, val offset: Offset) : TargetAnalysisUiAction
    data class ApprovePerspective(val canvasWidth: Float, val canvasHeight: Float, val context: android.content.Context) : TargetAnalysisUiAction
    data object DiscardPerspective : TargetAnalysisUiAction
    data class StartCropEdit(val canvasWidth: Float, val canvasHeight: Float, val bitmapWidth: Int = 1000, val bitmapHeight: Int = 1000) : TargetAnalysisUiAction
    data class UpdateCropCorner(val cornerIndex: Int, val offset: Offset, val canvasWidth: Float, val canvasHeight: Float) : TargetAnalysisUiAction
    data class ApproveCrop(val canvasWidth: Float, val canvasHeight: Float, val context: android.content.Context) : TargetAnalysisUiAction
    data object DiscardCrop : TargetAnalysisUiAction
}
