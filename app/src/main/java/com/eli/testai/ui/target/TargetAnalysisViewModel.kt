package com.eli.testai.ui.target

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.database.TargetDatabase
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.data.repository.OfflineFirstTargetRepository
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.domain.util.PerspectiveWarpUtil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Type-safe Domain Calculation State Tuple
 */
private data class BallisticDomainState(
    val calibration: TargetCalibration,
    val groups: List<ShotGroup>
)

/**
 * Type-safe UI Display Toggles Tuple
 */
private data class UiToggles(
    val showStatsCard: Boolean,
    val showTargetGrid: Boolean,
    val showMetadataDialog: Boolean,
    val zoomScale: Float,
    val showGroupRow: Boolean
)

/**
 * Type-safe UI Controls State Tuple
 */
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

class TargetAnalysisViewModel(
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase = CalculateShotGroupUseCase(),
    private var repository: TargetRepository? = null
) : ViewModel() {

    // 1. Reactive state flows backed by SavedStateHandle (Survives process death)
    private val modeFlow = savedStateHandle.getStateFlow("mode", AnalysisMode.CALIBRATE_SCALE)
    private val targetImageUriFlow = savedStateHandle.getStateFlow<String?>("target_image_uri", null)
    private val imageRotationDegreesFlow = savedStateHandle.getStateFlow("image_rotation", 0f)
    private val activeGroupIndexFlow = savedStateHandle.getStateFlow("active_group_idx", 0)
    private val showStatsCardFlow = savedStateHandle.getStateFlow("show_stats_card", true)
    private val showTargetGridFlow = savedStateHandle.getStateFlow("show_target_grid", false)
    private val showMetadataDialogFlow = savedStateHandle.getStateFlow("show_meta_dialog", false)
    private val zoomScaleFlow = savedStateHandle.getStateFlow("zoom_scale", 1.0f)
    private val showGroupRowFlow = savedStateHandle.getStateFlow("show_group_row", false)

    // Document Scanner state flows
    private val isScannerModeFlow = MutableStateFlow(false)
    private val scannerQuadFlow = MutableStateFlow<PerspectiveQuad?>(null)
    private val isMagicColorEnabledFlow = MutableStateFlow(false)
    private val originalTargetImageUriFlow = MutableStateFlow<String?>(null)
    private val isScannerProcessingFlow = MutableStateFlow(false)

    // 2. Data Streams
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

    // Tier 1 Stream: Ballistic Math Calculations (Runs ONLY when calibration or groups change)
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

    // Tier 2 Sub-Stream: UI Toggles (5-flow combine)
    private val uiTogglesStream = combine(
        showStatsCardFlow,
        showTargetGridFlow,
        showMetadataDialogFlow,
        zoomScaleFlow,
        showGroupRowFlow
    ) { showStats, showGrid, showMeta, zoom, showGroupRow ->
        UiToggles(showStats, showGrid, showMeta, zoom, showGroupRow)
    }

    // Tier 2 Stream: Full UI Controls (multi-flow combine, 100% type-safe)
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

    // Combined NiA 2-Tier Pipeline Output
    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        ballisticDomainStream,
        uiControlsStream,
        isScannerModeFlow,
        scannerQuadFlow,
        isMagicColorEnabledFlow,
        isScannerProcessingFlow
    ) { flows: Array<Any?> ->
        val domainState = flows[0] as BallisticDomainState
        val controls = flows[1] as UiControlsState
        val isScannerMode = flows[2] as Boolean
        val sQuad = flows[3] as PerspectiveQuad?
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
            originalTargetImageUri = originalTargetImageUriFlow.value,
            isScannerProcessing = isProcessing
        ) as TargetAnalysisUiState
    }
    .catch { emit(TargetAnalysisUiState.Error(it.message ?: "Target Analysis Pipeline Error")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TargetAnalysisUiState.Loading
    )

    /**
     * Persists the active session analysis to Room Database.
     */
    suspend fun saveCurrentSession(context: Context? = null) {
        val currentState = uiState.value as? TargetAnalysisUiState.Success ?: return
        val repo = repository ?: run {
            val ctx = requireNotNull(context) { "Context is required to initialize TargetDatabase" }
            OfflineFirstTargetRepository(TargetDatabase.getDatabase(ctx).targetDao()).also { repository = it }
        }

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
        repo.saveTargetAnalysis(entity)
    }

    fun onAction(action: TargetAnalysisUiAction) {
        when (action) {
            is TargetAnalysisUiAction.SetTargetImageUri -> {
                val previousUri = savedStateHandle.get<String?>("target_image_uri")
                savedStateHandle["target_image_uri"] = action.uriString
                savedStateHandle["image_rotation"] = 0f
                discardScannerState()
                if (previousUri != action.uriString) {
                    resetCalibrationState()
                }
            }
            is TargetAnalysisUiAction.ClearTargetImage -> {
                savedStateHandle["target_image_uri"] = null
                savedStateHandle["image_rotation"] = 0f
                savedStateHandle["show_target_grid"] = false
                savedStateHandle["mode"] = AnalysisMode.CALIBRATE_SCALE
                discardScannerState()
                resetCalibrationState()
            }
            is TargetAnalysisUiAction.RotateTargetImage -> {
                val current = imageRotationDegreesFlow.value
                savedStateHandle["image_rotation"] = (current + 90f) % 360f

                val w = action.canvasWidth
                val h = action.canvasHeight
                if (w > 0f && h > 0f) {
                    fun rotatePoint(o: Offset?): Offset? {
                        if (o == null) return null
                        val cx = w / 2f
                        val cy = h / 2f
                        val dx = o.x - cx
                        val dy = o.y - cy
                        return Offset(cx - dy, cy + dx)
                    }

                    calibrationFlow.update { cal ->
                        cal.copy(
                            referenceP1 = rotatePoint(cal.referenceP1),
                            referenceP2 = rotatePoint(cal.referenceP2),
                            aimPoint = rotatePoint(cal.aimPoint)
                        )
                    }

                    groupsFlow.update { currentGroups ->
                        currentGroups.map { g ->
                            g.copy(
                                aimPoint = rotatePoint(g.aimPoint),
                                impacts = g.impacts.map { imp ->
                                    imp.copy(offset = rotatePoint(imp.offset) ?: imp.offset)
                                }
                            )
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                if (!isScannerModeFlow.value) {
                    calibrationFlow.update { it.copy(referenceP1 = action.offset) }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (!isScannerModeFlow.value) {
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
                if (!isScannerModeFlow.value) {
                    val activeIdx = activeGroupIndexFlow.value
                    groupsFlow.update { currentGroups ->
                        currentGroups.mapIndexed { idx, group ->
                            if (idx == activeIdx) group.copy(aimPoint = action.offset) else group
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                if (!isScannerModeFlow.value) {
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
                savedStateHandle["mode"] = action.mode
            }
            is TargetAnalysisUiAction.ToggleStatsCard -> {
                val curr = showStatsCardFlow.value
                savedStateHandle["show_stats_card"] = !curr
            }
            is TargetAnalysisUiAction.ToggleTargetGrid -> {
                val curr = showTargetGridFlow.value
                savedStateHandle["show_target_grid"] = !curr
            }
            is TargetAnalysisUiAction.ToggleGroupRow -> {
                val curr = showGroupRowFlow.value
                savedStateHandle["show_group_row"] = !curr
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
                    savedStateHandle["active_group_idx"] = newIndex
                }
            }
            is TargetAnalysisUiAction.SelectGroup -> {
                val maxIdx = groupsFlow.value.size - 1
                if (action.index in 0..maxIdx) {
                    savedStateHandle["active_group_idx"] = action.index
                }
            }
            is TargetAnalysisUiAction.UpdateMetadata -> {
                calibrationFlow.update { cal -> cal.copy(metadata = action.metadata) }
            }
            is TargetAnalysisUiAction.ToggleMetadataDialog -> {
                savedStateHandle["show_meta_dialog"] = action.show
            }
            is TargetAnalysisUiAction.SetZoomScale -> {
                val clamped = action.scale.coerceIn(0.5f, 5.0f)
                savedStateHandle["zoom_scale"] = clamped
            }
            is TargetAnalysisUiAction.StartScannerEdit -> {
                val quad = PerspectiveWarpUtil.createDefaultQuad(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight
                )
                scannerQuadFlow.value = quad
                isScannerModeFlow.value = true
                if (originalTargetImageUriFlow.value == null) {
                    originalTargetImageUriFlow.value = savedStateHandle.get<String?>("target_image_uri")
                }
                savedStateHandle["zoom_scale"] = 1.0f
                resetCalibrationState()
            }

            is TargetAnalysisUiAction.UpdateScannerCorner -> {
                val currentQuad = scannerQuadFlow.value ?: return
                val newQuad = when (action.cornerIndex) {
                    0 -> currentQuad.copy(topLeft = action.offset)
                    1 -> currentQuad.copy(topRight = action.offset)
                    2 -> currentQuad.copy(bottomRight = action.offset)
                    3 -> currentQuad.copy(bottomLeft = action.offset)
                    else -> currentQuad
                }
                scannerQuadFlow.value = newQuad
            }
            is TargetAnalysisUiAction.ToggleMagicColor -> {
                isMagicColorEnabledFlow.value = !isMagicColorEnabledFlow.value
            }
            is TargetAnalysisUiAction.ApproveScanner -> {
                val quad = scannerQuadFlow.value ?: return
                val sourceUri = originalTargetImageUriFlow.value
                    ?: savedStateHandle.get<String?>("target_image_uri") ?: return

                isScannerProcessingFlow.value = true
                viewModelScope.launch {
                    try {
                        val scannedUri = PerspectiveWarpUtil.applyDocumentScan(
                            context = action.context,
                            sourceImageUri = sourceUri,
                            quad = quad,
                            canvasWidth = action.canvasWidth,
                            canvasHeight = action.canvasHeight,
                            applyMagicColor = isMagicColorEnabledFlow.value
                        )
                        val newUriString = scannedUri.toString()
                        savedStateHandle["target_image_uri"] = newUriString
                        originalTargetImageUriFlow.value = newUriString
                        savedStateHandle["image_rotation"] = 0f
                        isScannerModeFlow.value = false
                        scannerQuadFlow.value = null
                        isScannerProcessingFlow.value = false
                        resetCalibrationState()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        isScannerProcessingFlow.value = false
                    }
                }
            }
            is TargetAnalysisUiAction.DiscardScanner -> {
                discardScannerState()
            }
        }
    }

    /**
     * Safe multi-character group label generator (A, B, ..., Z, AA, AB, ...)
     */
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
        savedStateHandle["active_group_idx"] = 0
        savedStateHandle["mode"] = AnalysisMode.CALIBRATE_SCALE
        savedStateHandle["show_target_grid"] = false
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

    /**
     * Cleanly exits document scanner mode and restores pre-edit state.
     */
    private fun discardScannerState() {
        isScannerModeFlow.value = false
        scannerQuadFlow.value = null
        isScannerProcessingFlow.value = false
        if (calibrationFlow.value.referenceP1 == null || calibrationFlow.value.referenceP2 == null) {
            savedStateHandle["show_target_grid"] = false
        }
        originalTargetImageUriFlow.value = null
    }
}
