package com.eli.testai.ui.target

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.entity.TargetAnalysisEntity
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

private data class BallisticDomainState(
    val calibration: TargetCalibration,
    val groups: List<ShotGroup>
)

private data class UiToggles(
    val showStatsCard: Boolean,
    val showTargetGrid: Boolean,
    val showMetadataDialog: Boolean,
    val zoomScale: Float,
    val showGroupRow: Boolean
)

private data class UiControlsState(
    val mode: AnalysisMode,
    val targetImageUri: String?,
    val imageRotationDegrees: Float,
    val activeGroupIndex: Int,
    val showStatsCard: Boolean,
    val showTargetGrid: Boolean,
    val showMetadataDialog: Boolean,
    val zoomScale: Float,
    val showGroupRow: Boolean
)

@HiltViewModel
class TargetAnalysisViewModel @Inject constructor(
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase = CalculateShotGroupUseCase(),
    private val repository: TargetRepository,
    private val scannerManager: TargetScannerManager = TargetScannerManager()
) : ViewModel() {

    // Reactive in-memory state flows
    private val modeFlow = MutableStateFlow(AnalysisMode.CALIBRATE_SCALE)
    private val targetImageUriFlow = MutableStateFlow<String?>(null)
    private val imageRotationDegreesFlow = MutableStateFlow(0f)
    private val activeGroupIndexFlow = MutableStateFlow(0)
    private val showStatsCardFlow = MutableStateFlow(true)
    private val showTargetGridFlow = MutableStateFlow(false)
    private val showMetadataDialogFlow = MutableStateFlow(false)
    private val zoomScaleFlow = MutableStateFlow(1.0f)
    private val showGroupRowFlow = MutableStateFlow(false)

    private val calibrationFlow = MutableStateFlow(
        TargetCalibration(
            referenceP1 = null,
            referenceP2 = null,
            referenceLength = 1.0f,
            unit = MeasurementUnit.INCHES,
            distanceValue = 100.0f,
            caliber = CaliberPreset.CAL_223_REM,
            turretIncrement = TurretIncrement.MOA_QUARTER,
            metadata = TargetMetadata()
        )
    )

    private val groupsFlow = MutableStateFlow(
        listOf(
            ShotGroup(
                id = UUID.randomUUID().toString(),
                name = "A",
                colorHex = GROUP_COLORS[0],
                aimPoint = null,
                impacts = emptyList()
            )
        )
    )

    private val ballisticDomainStream = combine(
        calibrationFlow,
        groupsFlow
    ) { calib, currentGroups ->
        val recalculatedGroups = currentGroups.map { group ->
            val res = calculateShotGroupUseCase(
                impacts = group.impacts,
                calibration = calib,
                aimPoint = group.aimPoint
            )
            group.copy(result = res)
        }
        BallisticDomainState(calibration = calib, groups = recalculatedGroups)
    }

    private val uiTogglesStream = combine(
        showStatsCardFlow,
        showTargetGridFlow,
        showMetadataDialogFlow,
        zoomScaleFlow,
        showGroupRowFlow
    ) { showStats, showGrid, showMeta, zoom, showGroupRow ->
        UiToggles(showStats, showGrid, showMeta, zoom, showGroupRow)
    }

    private val uiControlsStream = combine(
        modeFlow,
        targetImageUriFlow,
        imageRotationDegreesFlow,
        activeGroupIndexFlow,
        uiTogglesStream
    ) { mode, uri, rotation, index, toggles ->
        UiControlsState(
            mode = mode,
            targetImageUri = uri,
            imageRotationDegrees = rotation,
            activeGroupIndex = index,
            showStatsCard = toggles.showStatsCard,
            showTargetGrid = toggles.showTargetGrid,
            showMetadataDialog = toggles.showMetadataDialog,
            zoomScale = toggles.zoomScale,
            showGroupRow = toggles.showGroupRow
        )
    }

    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        ballisticDomainStream,
        uiControlsStream,
        scannerManager.isScannerMode,
        scannerManager.scannerQuad,
        scannerManager.isMagicColorEnabled,
        scannerManager.isScannerProcessing
    ) { flows: Array<Any?> ->
        val domainState = flows[0] as BallisticDomainState
        val controls = flows[1] as UiControlsState
        val isScannerMode = flows[2] as Boolean
        val sQuad = flows[3] as com.eli.testai.domain.util.PerspectiveQuad?
        val isMagic = flows[4] as Boolean
        val isProcessing = flows[5] as Boolean

        val validGroupIndex = controls.activeGroupIndex.coerceIn(
            0,
            (domainState.groups.size - 1).coerceAtLeast(0)
        )

        TargetAnalysisUiState.Success(
            mode = controls.mode,
            targetImageUri = controls.targetImageUri,
            imageRotationDegrees = controls.imageRotationDegrees,
            calibration = domainState.calibration,
            groups = domainState.groups,
            activeGroupIndex = validGroupIndex,
            showStatsCard = controls.showStatsCard,
            showTargetGrid = controls.showTargetGrid,
            showMetadataDialog = controls.showMetadataDialog,
            zoomScale = controls.zoomScale,
            showGroupRow = controls.showGroupRow,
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
        val activeResult = currentState.result
        val entity = TargetAnalysisEntity(
            id = UUID.randomUUID().toString(),
            title = currentState.calibration.metadata.rifleName.ifBlank { "Session Analysis" },
            distanceYards = currentState.calibration.distanceValue,
            caliberName = currentState.calibration.caliber.displayName,
            unitSymbol = currentState.calibration.unit.name,
            turretIncrementName = currentState.calibration.turretIncrement.displayName,
            rifleName = currentState.calibration.metadata.rifleName,
            bulletGrain = currentState.calibration.metadata.bulletGrain,
            velocityFps = currentState.calibration.metadata.velocityFps,
            groupCount = currentState.groups.size,
            totalShotCount = currentState.groups.sumOf { it.impacts.size },
            extremeSpreadInches = activeResult?.extremeSpreadInches ?: 0f,
            extremeSpreadMOA = activeResult?.extremeSpreadMOA ?: 0f,
            extremeSpreadMIL = activeResult?.extremeSpreadMIL ?: 0f,
            timestampEpochMillis = System.currentTimeMillis()
        )
        repository.saveTargetAnalysis(entity)
    }

    fun onAction(action: TargetAnalysisUiAction) {
        when (action) {
            is TargetAnalysisUiAction.SetTargetImageUri -> {
                val previousUri = targetImageUriFlow.value
                targetImageUriFlow.value = action.uriString
                imageRotationDegreesFlow.value = 0f
                scannerManager.discardScannerState()
                if (previousUri != action.uriString) {
                    resetCalibrationState()
                }
            }
            is TargetAnalysisUiAction.ClearTargetImage -> {
                targetImageUriFlow.value = null
                imageRotationDegreesFlow.value = 0f
                showTargetGridFlow.value = false
                modeFlow.value = AnalysisMode.CALIBRATE_SCALE
                scannerManager.discardScannerState()
                resetCalibrationState()
            }
            is TargetAnalysisUiAction.RotateTargetImage -> {
                val current = imageRotationDegreesFlow.value
                imageRotationDegreesFlow.value = (current + 90f) % 360f

                val w = action.canvasWidth
                val h = action.canvasHeight
                if (w > 0f && h > 0f) {
                    calibrationFlow.update { cal -> ImageTransformUtil.rotateCalibration(cal, w, h) }
                    groupsFlow.update { groups -> ImageTransformUtil.rotateGroups(groups, w, h) }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                if (!scannerManager.isScannerMode.value) {
                    calibrationFlow.update { it.copy(referenceP1 = action.offset) }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (!scannerManager.isScannerMode.value) {
                    calibrationFlow.update { it.copy(referenceP2 = action.offset) }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val newLength = action.length.coerceAtLeast(0.01f)
                calibrationFlow.update { it.copy(referenceLength = newLength) }
            }
            is TargetAnalysisUiAction.SelectGunType -> {
                calibrationFlow.update { cal ->
                    cal.copy(
                        gunType = action.gunType,
                        caliber = action.gunType.defaultCaliber,
                        turretIncrement = action.gunType.defaultTurret,
                        riserHeightInches = 0.0f
                    )
                }
            }
            is TargetAnalysisUiAction.UpdateRiserHeight -> {
                val validHeight = action.heightInches.coerceAtLeast(0.0f)
                calibrationFlow.update { it.copy(riserHeightInches = validHeight) }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                calibrationFlow.update { it.copy(unit = action.unit) }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                calibrationFlow.update { it.copy(turretIncrement = action.increment) }
            }
            is TargetAnalysisUiAction.UpdateDistance -> {
                val newDist = action.yards.coerceAtLeast(1.0f)
                calibrationFlow.update { it.copy(distanceValue = newDist) }
            }
            is TargetAnalysisUiAction.UpdateZeroDistance -> {
                val newZeroDist = action.yards.coerceAtLeast(1.0f)
                calibrationFlow.update { it.copy(zeroDistanceValue = newZeroDist) }
            }
            is TargetAnalysisUiAction.UpdateSightHeight -> {
                val newHeight = action.heightInches.coerceAtLeast(0.1f)
                calibrationFlow.update { cal -> cal.copy(riserHeightInches = (newHeight - cal.gunType.baseSightHeightInches).coerceAtLeast(0.0f)) }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                calibrationFlow.update { cal -> cal.copy(distanceUnit = action.unit) }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                calibrationFlow.update { it.copy(caliber = action.caliber) }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                if (!scannerManager.isScannerMode.value) {
                    val activeIdx = activeGroupIndexFlow.value
                    groupsFlow.update { currentGroups ->
                        currentGroups.mapIndexed { idx, group ->
                            if (idx == activeIdx) group.copy(aimPoint = action.offset) else group
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                if (!scannerManager.isScannerMode.value) {
                    val activeIdx = activeGroupIndexFlow.value
                    groupsFlow.update { currentGroups ->
                        currentGroups.mapIndexed { idx, group ->
                            if (idx == activeIdx) {
                                val newImpact = BulletImpact(
                                    id = UUID.randomUUID().toString(),
                                    offset = action.offset
                                )
                                group.copy(impacts = group.impacts + newImpact)
                            } else group
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateImpactOffset -> {
                val activeIdx = activeGroupIndexFlow.value
                groupsFlow.update { currentGroups ->
                    currentGroups.mapIndexed { idx, group ->
                        if (idx == activeIdx && action.index in group.impacts.indices) {
                            val updatedImpacts = group.impacts.toMutableList().apply {
                                this[action.index] = this[action.index].copy(offset = action.offset)
                            }
                            group.copy(impacts = updatedImpacts)
                        } else group
                    }
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                val activeIdx = activeGroupIndexFlow.value
                val currentMode = modeFlow.value
                if (currentMode == AnalysisMode.SET_AIM_POINT) {
                    groupsFlow.update { currentGroups ->
                        currentGroups.mapIndexed { idx, group ->
                            if (idx == activeIdx) group.copy(aimPoint = null) else group
                        }
                    }
                    calibrationFlow.update { it.copy(aimPoint = null) }
                } else if (currentMode == AnalysisMode.MARK_IMPACTS) {
                    groupsFlow.update { currentGroups ->
                        currentGroups.mapIndexed { idx, group ->
                            if (idx == activeIdx && group.impacts.isNotEmpty()) {
                                group.copy(impacts = group.impacts.dropLast(1))
                            } else group
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.ClearAllImpacts -> {
                val activeIdx = activeGroupIndexFlow.value
                groupsFlow.update { currentGroups ->
                    currentGroups.mapIndexed { idx, group ->
                        if (idx == activeIdx) group.copy(impacts = emptyList()) else group
                    }
                }
            }
            is TargetAnalysisUiAction.ResetCalibration -> {
                resetCalibrationState()
            }
            is TargetAnalysisUiAction.SetMode -> {
                modeFlow.value = action.mode
            }
            is TargetAnalysisUiAction.ToggleStatsCard -> {
                showStatsCardFlow.value = !showStatsCardFlow.value
            }
            is TargetAnalysisUiAction.ToggleTargetGrid -> {
                showTargetGridFlow.value = !showTargetGridFlow.value
            }
            is TargetAnalysisUiAction.ToggleGroupRow -> {
                showGroupRowFlow.value = !showGroupRowFlow.value
            }
            is TargetAnalysisUiAction.AddGroup -> {
                val currentGroups = groupsFlow.value
                if (currentGroups.size < 5) {
                    val newIndex = currentGroups.size
                    val newGroup = ShotGroup(
                        id = UUID.randomUUID().toString(),
                        name = generateGroupLabel(newIndex),
                        colorHex = GROUP_COLORS[newIndex % GROUP_COLORS.size],
                        aimPoint = null,
                        impacts = emptyList()
                    )
                    groupsFlow.update { it + newGroup }
                    activeGroupIndexFlow.value = newIndex
                }
            }
            is TargetAnalysisUiAction.SelectGroup -> {
                val maxIdx = groupsFlow.value.size - 1
                if (action.index in 0..maxIdx) {
                    activeGroupIndexFlow.value = action.index
                }
            }
            is TargetAnalysisUiAction.UpdateMetadata -> {
                calibrationFlow.update { cal -> cal.copy(metadata = action.metadata) }
            }
            is TargetAnalysisUiAction.ToggleMetadataDialog -> {
                showMetadataDialogFlow.value = action.show
            }
            is TargetAnalysisUiAction.SetZoomScale -> {
                zoomScaleFlow.value = action.scale.coerceIn(0.5f, 5.0f)
            }
            is TargetAnalysisUiAction.StartScannerEdit -> {
                scannerManager.startScannerEdit(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight,
                    targetImageUriFlow.value
                )
                zoomScaleFlow.value = 1.0f
                resetCalibrationState()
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
                        action.context,
                        action.canvasWidth,
                        action.canvasHeight,
                        targetImageUriFlow.value
                    )
                    result.onSuccess { newUri ->
                        targetImageUriFlow.value = newUri
                        imageRotationDegreesFlow.value = 0f
                        resetCalibrationState()
                    }
                }
            }
            is TargetAnalysisUiAction.DiscardScanner -> {
                scannerManager.discardScannerState()
            }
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

    private fun resetCalibrationState() {
        activeGroupIndexFlow.value = 0
        modeFlow.value = AnalysisMode.CALIBRATE_SCALE
        showTargetGridFlow.value = false
        calibrationFlow.update { current ->
            current.copy(
                referenceP1 = null,
                referenceP2 = null,
                aimPoint = null
            )
        }
        groupsFlow.update {
            listOf(
                ShotGroup(
                    id = UUID.randomUUID().toString(),
                    name = "A",
                    colorHex = GROUP_COLORS[0],
                    aimPoint = null,
                    impacts = emptyList()
                )
            )
        }
    }
}
