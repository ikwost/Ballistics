package com.eli.testai.ui.target

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.util.ImageTransformUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

internal data class TargetAnalysisDataState(
    val mode: AnalysisMode = AnalysisMode.CALIBRATE_SCALE,
    val targetImageUri: String? = null,
    val imageRotationDegrees: Float = 0f,
    val activeGroupIndex: Int = 0,
    val showStatsCard: Boolean = true,
    val showTargetGrid: Boolean = false,
    val showMetadataDialog: Boolean = false,
    val zoomScale: Float = 1.0f,
    val showGroupRow: Boolean = false,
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
            id = UUID.randomUUID().toString(),
            name = "A",
            colorHex = GROUP_COLORS[0],
            aimPoint = null,
            impacts = emptyList()
        )
    )
)

@HiltViewModel
class TargetAnalysisViewModel @Inject constructor(
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase,
    private val repository: TargetRepository,
    private val scannerManager: TargetScannerManager
) : ViewModel() {

    private val _dataState = MutableStateFlow(TargetAnalysisDataState())

    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        _dataState,
        scannerManager.isScannerMode,
        scannerManager.scannerQuad,
        scannerManager.isMagicColorEnabled,
        scannerManager.isScannerProcessing
    ) { state, isScannerMode, sQuad, isMagic, isProcessing ->
        val validGroupIndex = state.activeGroupIndex.coerceIn(
            0,
            (state.groups.size - 1).coerceAtLeast(0)
        )

        TargetAnalysisUiState.Success(
            mode = state.mode,
            targetImageUri = state.targetImageUri,
            imageRotationDegrees = state.imageRotationDegrees,
            calibration = state.calibration,
            groups = state.groups,
            activeGroupIndex = validGroupIndex,
            showStatsCard = state.showStatsCard,
            showTargetGrid = state.showTargetGrid,
            showMetadataDialog = state.showMetadataDialog,
            zoomScale = state.zoomScale,
            showGroupRow = state.showGroupRow,
            isScannerMode = isScannerMode,
            scannerQuad = sQuad,
            isMagicColorEnabled = isMagic,
            originalTargetImageUri = scannerManager.originalTargetImageUri.value,
            isScannerProcessing = isProcessing
        ) as TargetAnalysisUiState
    }
    .catch { emit(TargetAnalysisUiState.Error(it.message ?: "Target Analysis Pipeline Error")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TargetAnalysisUiState.Loading
    )

    suspend fun saveCurrentSession() {
        val currentState = uiState.value as? TargetAnalysisUiState.Success ?: return
        repository.saveTargetSession(
            calibration = currentState.calibration,
            activeResult = currentState.result,
            groups = currentState.groups
        )
    }

    fun onAction(action: TargetAnalysisUiAction) {
        when (action) {
            is TargetAnalysisUiAction.SetTargetImageUri -> {
                _dataState.update { current ->
                    val isNewImage = current.targetImageUri != action.uriString
                    scannerManager.discardScannerState()
                    if (isNewImage) {
                        createResetState(current.calibration).copy(
                            targetImageUri = action.uriString,
                            imageRotationDegrees = 0f
                        )
                    } else {
                        current.copy(
                            targetImageUri = action.uriString,
                            imageRotationDegrees = 0f
                        )
                    }
                }
            }
            is TargetAnalysisUiAction.ClearTargetImage -> {
                scannerManager.discardScannerState()
                _dataState.update { current ->
                    createResetState(current.calibration).copy(
                        targetImageUri = null,
                        imageRotationDegrees = 0f,
                        showTargetGrid = false,
                        mode = AnalysisMode.CALIBRATE_SCALE
                    )
                }
            }
            is TargetAnalysisUiAction.RotateTargetImage -> {
                val w = action.canvasWidth
                val h = action.canvasHeight
                _dataState.update { current ->
                    val newRotation = (current.imageRotationDegrees + 90f) % 360f
                    if (w > 0f && h > 0f) {
                        val rotatedCal = ImageTransformUtil.rotateCalibration(current.calibration, w, h)
                        val rotatedGroups = ImageTransformUtil.rotateGroups(current.groups, w, h)
                        current.copy(
                            imageRotationDegrees = newRotation,
                            calibration = rotatedCal,
                            groups = recalculateShotGroups(rotatedGroups, rotatedCal)
                        )
                    } else {
                        current.copy(imageRotationDegrees = newRotation)
                    }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                if (!scannerManager.isScannerMode.value) {
                    _dataState.update { current ->
                        val newCal = current.calibration.copy(referenceP1 = action.offset)
                        current.copy(
                            calibration = newCal,
                            groups = recalculateShotGroups(current.groups, newCal)
                        )
                    }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (!scannerManager.isScannerMode.value) {
                    _dataState.update { current ->
                        val newCal = current.calibration.copy(referenceP2 = action.offset)
                        current.copy(
                            calibration = newCal,
                            groups = recalculateShotGroups(current.groups, newCal)
                        )
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val newLength = action.length.coerceAtLeast(0.01f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(referenceLength = newLength)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.SelectGunType -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(
                        gunType = action.gunType,
                        caliber = action.gunType.defaultCaliber,
                        turretIncrement = action.gunType.defaultTurret,
                        riserHeightInches = 0.0f
                    )
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.UpdateRiserHeight -> {
                val validHeight = action.heightInches.coerceAtLeast(0.0f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(riserHeightInches = validHeight)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(unit = action.unit)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(turretIncrement = action.increment)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.UpdateDistance -> {
                val newDist = action.yards.coerceAtLeast(1.0f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(distanceValue = newDist)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.UpdateZeroDistance -> {
                val newZeroDist = action.yards.coerceAtLeast(1.0f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(zeroDistanceValue = newZeroDist)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.UpdateSightHeight -> {
                val newHeight = action.heightInches.coerceAtLeast(0.1f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(
                        riserHeightInches = (newHeight - current.calibration.gunType.baseSightHeightInches).coerceAtLeast(0.0f)
                    )
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(distanceUnit = action.unit)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(caliber = action.caliber)
                    current.copy(
                        calibration = newCal,
                        groups = recalculateShotGroups(current.groups, newCal)
                    )
                }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                if (!scannerManager.isScannerMode.value) {
                    _dataState.update { current ->
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == current.activeGroupIndex) group.copy(aimPoint = action.offset) else group
                        }
                        current.copy(groups = recalculateShotGroups(updatedGroups, current.calibration))
                    }
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                if (!scannerManager.isScannerMode.value) {
                    _dataState.update { current ->
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == current.activeGroupIndex) {
                                val newImpact = BulletImpact(
                                    id = UUID.randomUUID().toString(),
                                    offset = action.offset
                                )
                                group.copy(impacts = group.impacts + newImpact)
                            } else group
                        }
                        current.copy(groups = recalculateShotGroups(updatedGroups, current.calibration))
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateImpactOffset -> {
                _dataState.update { current ->
                    val updatedGroups = current.groups.mapIndexed { idx, group ->
                        if (idx == current.activeGroupIndex && action.index in group.impacts.indices) {
                            val updatedImpacts = group.impacts.toMutableList().apply {
                                this[action.index] = this[action.index].copy(offset = action.offset)
                            }
                            group.copy(impacts = updatedImpacts)
                        } else group
                    }
                    current.copy(groups = recalculateShotGroups(updatedGroups, current.calibration))
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                _dataState.update { current ->
                    if (current.mode == AnalysisMode.SET_AIM_POINT) {
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == current.activeGroupIndex) group.copy(aimPoint = null) else group
                        }
                        val updatedCal = current.calibration.copy(aimPoint = null)
                        current.copy(
                            calibration = updatedCal,
                            groups = recalculateShotGroups(updatedGroups, updatedCal)
                        )
                    } else if (current.mode == AnalysisMode.MARK_IMPACTS) {
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == current.activeGroupIndex && group.impacts.isNotEmpty()) {
                                group.copy(impacts = group.impacts.dropLast(1))
                            } else group
                        }
                        current.copy(groups = recalculateShotGroups(updatedGroups, current.calibration))
                    } else current
                }
            }
            is TargetAnalysisUiAction.ClearAllImpacts -> {
                _dataState.update { current ->
                    val updatedGroups = current.groups.mapIndexed { idx, group ->
                        if (idx == current.activeGroupIndex) group.copy(impacts = emptyList()) else group
                    }
                    current.copy(groups = recalculateShotGroups(updatedGroups, current.calibration))
                }
            }
            is TargetAnalysisUiAction.ResetCalibration -> {
                _dataState.update { current ->
                    createResetState(current.calibration).copy(
                        targetImageUri = current.targetImageUri,
                        imageRotationDegrees = current.imageRotationDegrees
                    )
                }
            }
            is TargetAnalysisUiAction.SetMode -> {
                _dataState.update { it.copy(mode = action.mode) }
            }
            is TargetAnalysisUiAction.ToggleStatsCard -> {
                _dataState.update { it.copy(showStatsCard = !it.showStatsCard) }
            }
            is TargetAnalysisUiAction.ToggleTargetGrid -> {
                _dataState.update { it.copy(showTargetGrid = !it.showTargetGrid) }
            }
            is TargetAnalysisUiAction.ToggleGroupRow -> {
                _dataState.update { it.copy(showGroupRow = !it.showGroupRow) }
            }
            is TargetAnalysisUiAction.AddGroup -> {
                _dataState.update { current ->
                    if (current.groups.size < 5) {
                        val newIndex = current.groups.size
                        val newGroup = ShotGroup(
                            id = UUID.randomUUID().toString(),
                            name = generateGroupLabel(newIndex),
                            colorHex = GROUP_COLORS[newIndex % GROUP_COLORS.size],
                            aimPoint = null,
                            impacts = emptyList()
                        )
                        current.copy(
                            groups = current.groups + newGroup,
                            activeGroupIndex = newIndex
                        )
                    } else current
                }
            }
            is TargetAnalysisUiAction.SelectGroup -> {
                _dataState.update { current ->
                    val maxIdx = current.groups.size - 1
                    if (action.index in 0..maxIdx) {
                        current.copy(activeGroupIndex = action.index)
                    } else current
                }
            }
            is TargetAnalysisUiAction.UpdateMetadata -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(metadata = action.metadata)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.ToggleMetadataDialog -> {
                _dataState.update { it.copy(showMetadataDialog = action.show) }
            }
            is TargetAnalysisUiAction.SetZoomScale -> {
                _dataState.update { it.copy(zoomScale = action.scale.coerceIn(0.5f, 5.0f)) }
            }
            is TargetAnalysisUiAction.StartScannerEdit -> {
                scannerManager.startScannerEdit(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight,
                    _dataState.value.targetImageUri
                )
                _dataState.update { current ->
                    createResetState(current.calibration).copy(
                        targetImageUri = current.targetImageUri,
                        zoomScale = 1.0f
                    )
                }
            }
            is TargetAnalysisUiAction.UpdateScannerCorner -> {
                scannerManager.updateCorner(action.cornerIndex, action.offset)
            }
            is TargetAnalysisUiAction.ToggleMagicColor -> {
                scannerManager.toggleMagicColor()
            }
            is TargetAnalysisUiAction.ApproveScanner -> {
                viewModelScope.launch {
                    val result = scannerManager.applyScannerCrop(
                        action.canvasWidth,
                        action.canvasHeight,
                        _dataState.value.targetImageUri
                    )
                    result.onSuccess { newUri ->
                        _dataState.update { current ->
                            createResetState(current.calibration).copy(
                                targetImageUri = newUri,
                                imageRotationDegrees = 0f
                            )
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.DiscardScanner -> {
                scannerManager.discardScannerState()
            }
        }
    }

    private fun recalculateShotGroups(groups: List<ShotGroup>, calibration: TargetCalibration): List<ShotGroup> {
        return groups.map { group ->
            val res = calculateShotGroupUseCase(
                impacts = group.impacts,
                calibration = calibration,
                aimPoint = group.aimPoint
            )
            group.copy(result = res)
        }
    }

    private fun generateGroupLabel(index: Int): String {
        var n = index
        val sb = StringBuilder()
        while (n >= 0) {
            val rem = n % 26
            sb.append(('A' + rem))
            n = (n / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun createResetState(existingCalibration: TargetCalibration): TargetAnalysisDataState {
        val resetCal = existingCalibration.copy(
            referenceP1 = null,
            referenceP2 = null,
            aimPoint = null
        )
        val initialGroup = ShotGroup(
            id = UUID.randomUUID().toString(),
            name = "A",
            colorHex = GROUP_COLORS[0],
            aimPoint = null,
            impacts = emptyList()
        )
        return TargetAnalysisDataState(
            activeGroupIndex = 0,
            mode = AnalysisMode.CALIBRATE_SCALE,
            showTargetGrid = false,
            calibration = resetCal,
            groups = listOf(initialGroup)
        )
    }
}
