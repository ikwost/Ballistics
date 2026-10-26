package com.eli.ballisticspec.feature.sniper.ui.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.SectorWithStages
import com.eli.ballisticspec.core.model.Stage
import com.eli.ballisticspec.core.model.StageWithCards
import com.eli.ballisticspec.core.model.TargetCard
import com.eli.ballisticspec.core.model.TargetCardWithEntries
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.ui.qr.QrCodeGenerator
import com.eli.ballisticspec.domain.match.MatchExchangeManager
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class MatchManagementViewModel(
    private val sectorRepository: SectorRepository,
    private val userSettingsRepository: UserSettingsRepository? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _uiState = MutableStateFlow(MatchManagementUiState())
    val uiState: StateFlow<MatchManagementUiState> = _uiState.asStateFlow()

    init {
        // Observe metric preferences
        if (userSettingsRepository != null) {
            viewModelScope.launch {
                userSettingsRepository.userSettings.collect { settings ->
                    _uiState.update { it.copy(
                        isMetric = settings.unitPreferences.isMetricDistance,
                        windSpeedUnit = settings.unitPreferences.windSpeedUnit
                    ) }
                }
            }
        }

        loadSectors()
    }

    private fun loadSectors() {
        viewModelScope.launch(ioDispatcher) {
            sectorRepository.getSectorsWithStages().collect { fullSectors ->
                _uiState.update { current ->
                    val validSelectedId = if (fullSectors.any { it.sector.id == current.selectedSectorId }) {
                        current.selectedSectorId
                    } else {
                        fullSectors.firstOrNull()?.sector?.id
                    }
                    current.copy(
                        sectors = fullSectors,
                        selectedSectorId = validSelectedId
                    )
                }
            }
        }
    }

    fun onAction(action: MatchManagementUiAction) {
        when (action) {
            is MatchManagementUiAction.SelectSector -> {
                _uiState.update { it.copy(selectedSectorId = action.sectorId) }
            }
            is MatchManagementUiAction.ToggleStageExpanded -> {
                _uiState.update { current ->
                    val newSet = if (current.expandedStageIds.contains(action.stageId)) {
                        current.expandedStageIds - action.stageId
                    } else {
                        current.expandedStageIds + action.stageId
                    }
                    current.copy(expandedStageIds = newSet)
                }
            }
            is MatchManagementUiAction.CreateSector -> {
                viewModelScope.launch(ioDispatcher) {
                    val newSector = Sector(
                        id = UUID.randomUUID().toString(),
                        name = action.name,
                        sortOrder = _uiState.value.sectors.size,
                        createdAtEpochMillis = System.currentTimeMillis()
                    )
                    sectorRepository.saveSector(newSector)
                    _uiState.update { it.copy(isCreateSectorDialogVisible = false, selectedSectorId = newSector.id) }
                }
            }
            is MatchManagementUiAction.DeleteSector -> {
                viewModelScope.launch(ioDispatcher) {
                    val remainingSectors = _uiState.value.sectors.filter { it.sector.id != action.sectorId }
                    _uiState.update { current ->
                        current.copy(
                            selectedSectorId = remainingSectors.firstOrNull()?.sector?.id
                        )
                    }
                    sectorRepository.deleteSector(action.sectorId)
                }
            }
            is MatchManagementUiAction.OpenCreateStageDialog -> {
                _uiState.update {
                    it.copy(
                        isCreateStageDialogVisible = true,
                        targetSectorIdForNewStage = action.sectorId
                    )
                }
            }
            is MatchManagementUiAction.CreateStage -> {
                viewModelScope.launch(ioDispatcher) {
                    val stageId = UUID.randomUUID().toString()
                    val newStage = Stage(
                        id = stageId,
                        sectorId = action.sectorId,
                        name = action.name,
                        timeLimitSeconds = action.timeLimitSeconds,
                        description = action.description,
                        sortOrder = 0
                    )
                    sectorRepository.saveStage(newStage)

                    // Automatically create default DOPE target card for the stage
                    val defaultCard = TargetCard(
                        id = UUID.randomUUID().toString(),
                        stageId = stageId,
                        cardName = action.defaultCardName
                    )
                    sectorRepository.saveTargetCard(defaultCard)

                    _uiState.update {
                        it.copy(
                            isCreateStageDialogVisible = false,
                            targetSectorIdForNewStage = null,
                            expandedStageIds = it.expandedStageIds + stageId
                        )
                    }
                }
            }
            is MatchManagementUiAction.DeleteStage -> {
                viewModelScope.launch(ioDispatcher) {
                    sectorRepository.deleteStage(action.stageId)
                }
            }
            is MatchManagementUiAction.OpenCreateTargetDialog -> {
                _uiState.update {
                    it.copy(
                        isCreateTargetDialogVisible = true,
                        targetCardIdForNewTarget = action.cardId
                    )
                }
            }
            is MatchManagementUiAction.CreateTargetEntry -> {
                viewModelScope.launch(ioDispatcher) {
                    val newEntry = TargetEntry(
                        id = UUID.randomUUID().toString(),
                        cardId = action.cardId,
                        label = action.label,
                        distanceMeters = action.distanceMeters,
                        inclinationDegrees = action.inclinationDegrees,
                        azimuthDegrees = action.azimuthDegrees,
                        windSpeedMps = action.windSpeedMps,
                        windDirectionClock = action.windDirectionClock,
                        targetWidthCm = 30f,
                        targetHeightCm = 30f,
                        targetShape = "CIRCLE",
                        sortOrder = 0
                    )
                    sectorRepository.saveTargetEntry(newEntry)
                    _uiState.update {
                        it.copy(
                            isCreateTargetDialogVisible = false,
                            targetCardIdForNewTarget = null
                        )
                    }
                }
            }
            is MatchManagementUiAction.DeleteTargetEntry -> {
                viewModelScope.launch(ioDispatcher) {
                    sectorRepository.deleteTargetEntry(action.entryId)
                }
            }
            is MatchManagementUiAction.ExportSector -> {
                viewModelScope.launch(ioDispatcher) {
                    try {
                        val payload = MatchExchangeManager.exportToCompressedBase64(action.sector)
                        val qrBitmap = QrCodeGenerator.generateQrBitmap(payload, sizePx = 512)
                        _uiState.update {
                            it.copy(
                                qrCodeBitmap = qrBitmap,
                                qrCodePayload = payload,
                                isExportDialogVisible = true
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update { it.copy(errorMessage = "Failed to export match: ${e.message}") }
                    }
                }
            }
            is MatchManagementUiAction.ImportSector -> {
                viewModelScope.launch(ioDispatcher) {
                    try {
                        val imported = MatchExchangeManager.importFromCompressedBase64(action.encodedPayload)
                        sectorRepository.saveSector(imported.sector)
                        for (stageWithCards in imported.stages) {
                            sectorRepository.saveStage(stageWithCards.stage)
                            for (cardWithEntries in stageWithCards.cards) {
                                sectorRepository.saveTargetCard(cardWithEntries.card)
                                sectorRepository.saveTargetEntries(cardWithEntries.entries)
                            }
                        }
                        _uiState.update {
                            it.copy(
                                isImportDialogVisible = false,
                                selectedSectorId = imported.sector.id,
                                successMessage = "Match imported: ${imported.sector.name}"
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        _uiState.update { it.copy(errorMessage = "Invalid QR code or match format: ${e.message}") }
                    }
                }
            }
            is MatchManagementUiAction.OpenImportDialog -> {
                _uiState.update { it.copy(isImportDialogVisible = true) }
            }
            is MatchManagementUiAction.DismissExportDialog -> {
                _uiState.update { it.copy(isExportDialogVisible = false, qrCodeBitmap = null, qrCodePayload = null) }
            }
            is MatchManagementUiAction.DismissImportDialog -> {
                _uiState.update { it.copy(isImportDialogVisible = false) }
            }
            is MatchManagementUiAction.SetCreateSectorDialogVisible -> {
                _uiState.update { it.copy(isCreateSectorDialogVisible = action.visible) }
            }
            is MatchManagementUiAction.SetCreateStageDialogVisible -> {
                _uiState.update { it.copy(isCreateStageDialogVisible = action.visible) }
            }
            is MatchManagementUiAction.SetCreateTargetDialogVisible -> {
                _uiState.update { it.copy(isCreateTargetDialogVisible = action.visible) }
            }
            is MatchManagementUiAction.DismissMessages -> {
                _uiState.update { it.copy(errorMessage = null, successMessage = null) }
            }
        }
    }
}
