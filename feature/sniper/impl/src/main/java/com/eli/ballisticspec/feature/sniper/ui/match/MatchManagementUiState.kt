package com.eli.ballisticspec.feature.sniper.ui.match

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.model.WindSpeedUnit

@Immutable
data class MatchManagementUiState(
    val sectors: List<SectorWithStages> = emptyList(),
    val selectedSectorId: String? = null,
    val expandedStageIds: Set<String> = emptySet(),
    val qrCodeBitmap: Bitmap? = null,
    val qrCodePayload: String? = null,
    val isExportDialogVisible: Boolean = false,
    val isImportDialogVisible: Boolean = false,
    val isCreateSectorDialogVisible: Boolean = false,
    val isCreateStageDialogVisible: Boolean = false,
    val targetSectorIdForNewStage: String? = null,
    val isCreateTargetDialogVisible: Boolean = false,
    val targetCardIdForNewTarget: String? = null,
    val isMetric: Boolean = false,
    val windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

sealed interface MatchManagementUiAction {
    data class SelectSector(val sectorId: String?) : MatchManagementUiAction
    data class ToggleStageExpanded(val stageId: String) : MatchManagementUiAction
    data class CreateSector(val name: String) : MatchManagementUiAction
    data class DeleteSector(val sectorId: String) : MatchManagementUiAction
    data class OpenCreateStageDialog(val sectorId: String) : MatchManagementUiAction
    data class CreateStage(
        val sectorId: String,
        val name: String,
        val timeLimitSeconds: Int,
        val description: String,
        val defaultCardName: String = "DOPE Card"
    ) : MatchManagementUiAction
    data class DeleteStage(val stageId: String) : MatchManagementUiAction
    data class OpenCreateTargetDialog(val cardId: String) : MatchManagementUiAction
    data class CreateTargetEntry(
        val cardId: String,
        val label: String,
        val distanceMeters: Float,
        val inclinationDegrees: Float,
        val azimuthDegrees: Float,
        val windSpeedMps: Float?,
        val windDirectionClock: Float?
    ) : MatchManagementUiAction
    data class DeleteTargetEntry(val entryId: String) : MatchManagementUiAction
    data class ExportSector(val sector: SectorWithStages) : MatchManagementUiAction
    data class ImportSector(val encodedPayload: String) : MatchManagementUiAction
    data object OpenImportDialog : MatchManagementUiAction
    data object DismissExportDialog : MatchManagementUiAction
    data object DismissImportDialog : MatchManagementUiAction
    data class SetCreateSectorDialogVisible(val visible: Boolean) : MatchManagementUiAction
    data class SetCreateStageDialogVisible(val visible: Boolean) : MatchManagementUiAction
    data class SetCreateTargetDialogVisible(val visible: Boolean) : MatchManagementUiAction
    data object DismissMessages : MatchManagementUiAction
}
