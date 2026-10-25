package com.eli.ballisticspec.ui.target

import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TargetMetadata
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.ui.UserMessage
import com.eli.ballisticspec.domain.util.ShotGroupDomainFactory
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasStyling
import com.eli.ballisticspec.ui.target.util.TargetScannerQuadUtil
import com.eli.ballisticspec.ui.target.util.UiPerspectiveQuad
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.serialization.Serializable

/**
 * Serializable transient state to persist lightweight UI states across process death
 */
@Serializable
@Immutable
data class TargetTransientState(
    val targetImageUri: String? = null,
    val modeName: String = AnalysisMode.CALIBRATE_SCALE.name,
    val activeGroupIndex: Int = 0,
    val showStatsCard: Boolean = true,
    val showTargetGrid: Boolean = false,
    val showGroupRow: Boolean = false
)

/**
 * Tier 1 Domain Input State (Triggers heavy math calculations)
 */
@Immutable
internal data class TargetDomainState(
    val targetImageUri: String? = null,
    val imageRotationDegrees: Float = 0f,
    val aspectRatio: Float = 1.0f,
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
    val groups: ImmutableList<ShotGroup> = persistentListOf(
        ShotGroupDomainFactory.createInitialGroup()
    )
)

/**
 * Tier 2 Lightweight UI Toggles (Does NOT trigger math recalculation)
 */
@Immutable
internal data class TargetUiToggles(
    val mode: AnalysisMode = AnalysisMode.CALIBRATE_SCALE,
    val activeGroupIndex: Int = 0,
    val showStatsCard: Boolean = true,
    val showTargetGrid: Boolean = false,
    val showGroupRow: Boolean = false
)

/**
 * Sealed MVI UiState hierarchy following Now in Android (NiA) architecture
 */
@Immutable
sealed interface TargetAnalysisUiState {
    @Immutable
    data object Loading : TargetAnalysisUiState

    @Immutable
    data class Success(
        val mode: AnalysisMode = AnalysisMode.CALIBRATE_SCALE,
        val targetImageUri: String? = null,
        val imageRotationDegrees: Float = 0f,
        val aspectRatio: Float = 1.0f,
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
        val groups: ImmutableList<ShotGroup> = persistentListOf(
            ShotGroupDomainFactory.createInitialGroup()
        ),
        val activeGroupIndex: Int = 0,
        val showStatsCard: Boolean = true,
        val showTargetGrid: Boolean = false,
        val showGroupRow: Boolean = false,
        val isScannerMode: Boolean = false,
        val scannerQuad: UiPerspectiveQuad? = null,
        val isMagicColorEnabled: Boolean = false,
        val originalTargetImageUri: String? = null,
        val isScannerProcessing: Boolean = false,
        val styling: TargetCanvasStyling = TargetCanvasStyling(),
        val hasSavedProfiles: Boolean = false,
        val activeProfile: ShootingProfile? = null,
        val userMessages: ImmutableList<UserMessage> = persistentListOf(),
        val visibleTopBarActions: ImmutableList<TopBarAction> = persistentListOf(
            TopBarAction.PHOTO_DROPDOWN,
            TopBarAction.BALLISTIC_TABLE,
            TopBarAction.GRID_TOGGLE
        ),
        val hideInlineMetricButtons: Boolean = true
    ) : TargetAnalysisUiState {
        val activeGroup: ShotGroup?
            get() = groups.getOrNull(activeGroupIndex)

        val impacts: ImmutableList<BulletImpact>
            get() = activeGroup?.impacts ?: persistentListOf()

        val result: ShotGroupResult?
            get() = activeGroup?.result

        val isQuadValid: Boolean
            get() {
                val q = scannerQuad ?: return false
                return TargetScannerQuadUtil.isConvexQuad(q)
            }
    }

    @Immutable
    data class Error(val message: String) : TargetAnalysisUiState
}

/**
 * Sealed MVI UiAction for user intents (Pure Domain Contracts with zero Compose UI dependencies)
 */
sealed interface TargetAnalysisUiAction {
    data class CanvasTap(val point: PointF) : TargetAnalysisUiAction
    data class ImageLoadFailed(val message: String) : TargetAnalysisUiAction
    data class SetTargetImageUri(val uriString: String?) : TargetAnalysisUiAction
    data class SetImageAspectRatio(val aspectRatio: Float) : TargetAnalysisUiAction
    data class ImportImage(val uriString: String?) : TargetAnalysisUiAction
    data object ClearTargetImage : TargetAnalysisUiAction
    data class RotateTargetImage(val canvasWidth: Float = 0f, val canvasHeight: Float = 0f) : TargetAnalysisUiAction
    data class SetReferenceP1(val point: PointF) : TargetAnalysisUiAction
    data class SetReferenceP2(val point: PointF) : TargetAnalysisUiAction
    data class UpdateReferenceLength(val length: Float) : TargetAnalysisUiAction
    data class SelectGunType(val gunType: GunTypePreset) : TargetAnalysisUiAction
    data class UpdateRiserHeight(val heightInches: Float) : TargetAnalysisUiAction
    data class SelectUnit(val unit: MeasurementUnit) : TargetAnalysisUiAction
    data class SelectTurretIncrement(val increment: TurretIncrement) : TargetAnalysisUiAction
    data class UpdateDistance(val yards: Float) : TargetAnalysisUiAction
    data class UpdateZeroDistance(val yards: Float) : TargetAnalysisUiAction
    data class UpdateSightHeight(val heightInches: Float) : TargetAnalysisUiAction
    data class SelectDistanceUnit(val unit: DistanceUnit) : TargetAnalysisUiAction
    data class SelectCaliber(val caliber: CaliberPreset) : TargetAnalysisUiAction
    data class SetAimPoint(val point: PointF?) : TargetAnalysisUiAction
    data class AddImpact(val point: PointF) : TargetAnalysisUiAction
    data class UpdateImpactOffset(val index: Int, val point: PointF) : TargetAnalysisUiAction
    data object UndoImpact : TargetAnalysisUiAction
    data object ClearAllImpacts : TargetAnalysisUiAction
    data object ResetCalibration : TargetAnalysisUiAction
    data class SetMode(val mode: AnalysisMode) : TargetAnalysisUiAction
    data object ToggleStatsCard : TargetAnalysisUiAction
    data object ToggleTargetGrid : TargetAnalysisUiAction
    data object ToggleGroupRow : TargetAnalysisUiAction
    data object AddGroup : TargetAnalysisUiAction
    data class SelectGroup(val index: Int) : TargetAnalysisUiAction
    data class StartScannerEdit(val canvasWidth: Float, val canvasHeight: Float, val bitmapWidth: Int = 1000, val bitmapHeight: Int = 1000) : TargetAnalysisUiAction
    data class UpdateScannerCorner(val cornerIndex: Int, val point: PointF) : TargetAnalysisUiAction
    data object ToggleMagicColor : TargetAnalysisUiAction
    data class ApproveScanner(val canvasWidth: Float, val canvasHeight: Float) : TargetAnalysisUiAction
    data object DiscardScanner : TargetAnalysisUiAction
    data class MessageConsumed(val messageId: Long) : TargetAnalysisUiAction
    data object SaveSession : TargetAnalysisUiAction
}



