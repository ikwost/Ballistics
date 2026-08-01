package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlin.math.hypot
import kotlin.math.roundToInt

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
    val showGroupRow: Boolean,
    val isPerspectiveMode: Boolean,
    val perspectiveQuad: PerspectiveQuad?,
    val originalTargetImageUri: String?,
    val isPerspectiveProcessing: Boolean
)

class TargetAnalysisViewModel(
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase = CalculateShotGroupUseCase()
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

    // Perspective correction state flows
    private val isPerspectiveModeFlow = MutableStateFlow(false)
    private val perspectiveQuadFlow = MutableStateFlow<PerspectiveQuad?>(null)
    private val originalTargetImageUriFlow = MutableStateFlow<String?>(null)
    private val isPerspectiveProcessingFlow = MutableStateFlow(false)

    // Crop mode state flows
    private val isCropModeFlow = MutableStateFlow(false)
    private val cropRectFlow = MutableStateFlow<com.eli.testai.domain.util.CropRect?>(null)
    private val isCropProcessingFlow = MutableStateFlow(false)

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
            showGroupRow = toggles.showGroupRow,
            isPerspectiveMode = false,
            perspectiveQuad = null,
            originalTargetImageUri = null,
            isPerspectiveProcessing = false
        )
    }

    // Sub-Stream: Crop State
    private val cropStateStream = combine(
        isCropModeFlow,
        cropRectFlow
    ) { isCrop, cRect ->
        Pair(isCrop, cRect)
    }

    // Combined NiA 2-Tier Pipeline Output
    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        ballisticDomainStream,
        uiControlsStream,
        isPerspectiveModeFlow,
        perspectiveQuadFlow,
        cropStateStream
    ) { domainState, controls, isPerspMode, perspQuad, cropState ->
        val validGroupIndex = controls.activeGroupIndex.coerceIn(
            0,
            (domainState.groups.size - 1).coerceAtLeast(0)
        )
        val (isCrop, cRect) = cropState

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
            isPerspectiveMode = isPerspMode,
            perspectiveQuad = perspQuad,
            originalTargetImageUri = originalTargetImageUriFlow.value,
            isPerspectiveProcessing = isPerspectiveProcessingFlow.value,
            isCropMode = isCrop,
            cropRect = cRect,
            isCropProcessing = isCropProcessingFlow.value
        ) as TargetAnalysisUiState
    }
    .catch { emit(TargetAnalysisUiState.Error(it.message ?: "Target Analysis Pipeline Error")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TargetAnalysisUiState.Loading
    )

    fun onAction(action: TargetAnalysisUiAction) {
        when (action) {
            is TargetAnalysisUiAction.SetTargetImageUri -> {
                val previousUri = savedStateHandle.get<String?>("target_image_uri")
                savedStateHandle["target_image_uri"] = action.uriString
                savedStateHandle["image_rotation"] = 0f
                // Auto-discard perspective mode on photo change
                discardPerspectiveState()
                if (previousUri != action.uriString) {
                    resetCalibrationState()
                }
            }
            is TargetAnalysisUiAction.ClearTargetImage -> {
                savedStateHandle["target_image_uri"] = null
                savedStateHandle["image_rotation"] = 0f
                savedStateHandle["show_target_grid"] = false
                savedStateHandle["mode"] = AnalysisMode.CALIBRATE_SCALE
                discardPerspectiveState()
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
                        return Offset(h - o.y, o.x)
                    }

                    calibrationFlow.update { cal ->
                        cal.copy(
                            referenceP1 = rotatePoint(cal.referenceP1),
                            referenceP2 = rotatePoint(cal.referenceP2)
                        )
                    }

                    groupsFlow.update { currentGroups ->
                        currentGroups.map { group ->
                            group.copy(
                                aimPoint = rotatePoint(group.aimPoint),
                                impacts = group.impacts.map { impact ->
                                    impact.copy(offset = rotatePoint(impact.offset) ?: impact.offset)
                                }
                            )
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                calibrationFlow.update { it.copy(referenceP1 = action.offset) }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                calibrationFlow.update { current ->
                    val p1 = current.referenceP1
                    if (p1 != null && hypot((action.offset.x - p1.x).toDouble(), (action.offset.y - p1.y).toDouble()) < 10.0) {
                        current
                    } else {
                        savedStateHandle["show_target_grid"] = true
                        current.copy(referenceP2 = action.offset)
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val validLength = action.length.coerceAtLeast(0.1f)
                calibrationFlow.update { it.copy(referenceLength = validLength) }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                calibrationFlow.update { current ->
                    if (current.unit == action.unit) return@update current

                    // Smart metric/imperial snapping for clean UI values
                    val newLength = if (action.unit == MeasurementUnit.CENTIMETERS) {
                        if (current.referenceLength == 1.0f) 2.5f
                        else ((current.referenceLength * 2.54f * 10f).roundToInt() / 10f)
                    } else {
                        if (current.referenceLength == 2.5f || current.referenceLength == 2.54f) 1.0f
                        else ((current.referenceLength / 2.54f * 10f).roundToInt() / 10f)
                    }
                    current.copy(unit = action.unit, referenceLength = newLength.coerceAtLeast(0.1f))
                }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                calibrationFlow.update { it.copy(turretIncrement = action.increment) }
            }
            is TargetAnalysisUiAction.UpdateDistance -> {
                val validValue = action.yards.coerceAtLeast(1.0f)
                calibrationFlow.update { current ->
                    if (current.distanceValue == current.zeroDistanceValue) {
                        current.copy(distanceValue = validValue, zeroDistanceValue = validValue)
                    } else {
                        current.copy(distanceValue = validValue)
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateZeroDistance -> {
                val validValue = action.yards.coerceAtLeast(1.0f)
                calibrationFlow.update { it.copy(zeroDistanceValue = validValue) }
            }
            is TargetAnalysisUiAction.SelectGunType -> {
                calibrationFlow.update { current ->
                    current.copy(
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
            is TargetAnalysisUiAction.UpdateSightHeight -> {
                val validHeight = action.heightInches.coerceAtLeast(0.5f)
                calibrationFlow.update { it.copy(riserHeightInches = (validHeight - it.gunType.baseSightHeightInches).coerceAtLeast(0.0f)) }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                calibrationFlow.update { current ->
                    if (current.distanceUnit == action.unit) current
                    else current.copy(distanceUnit = action.unit)
                }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                calibrationFlow.update { it.copy(caliber = action.caliber) }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                val activeIdx = activeGroupIndexFlow.value
                groupsFlow.update { currentGroups ->
                    if (activeIdx in currentGroups.indices) {
                        val mutable = currentGroups.toMutableList()
                        mutable[activeIdx] = mutable[activeIdx].copy(aimPoint = action.offset)
                        mutable
                    } else currentGroups
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                val activeIdx = activeGroupIndexFlow.value
                groupsFlow.update { currentGroups ->
                    if (activeIdx in currentGroups.indices) {
                        val mutable = currentGroups.toMutableList()
                        val targetGroup = mutable[activeIdx]
                        val newImpact = BulletImpact(id = UUID.randomUUID().toString(), offset = action.offset)
                        mutable[activeIdx] = targetGroup.copy(impacts = targetGroup.impacts + newImpact)
                        mutable
                    } else currentGroups
                }
            }
            is TargetAnalysisUiAction.UpdateImpactOffset -> {
                val activeIdx = activeGroupIndexFlow.value
                groupsFlow.update { currentGroups ->
                    if (activeIdx in currentGroups.indices) {
                        val mutable = currentGroups.toMutableList()
                        val targetGroup = mutable[activeIdx]
                        if (action.index in targetGroup.impacts.indices) {
                            val updatedImpacts = targetGroup.impacts.toMutableList()
                            updatedImpacts[action.index] = updatedImpacts[action.index].copy(offset = action.offset)
                            mutable[activeIdx] = targetGroup.copy(impacts = updatedImpacts)
                            mutable
                        } else currentGroups
                    } else currentGroups
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                val mode = modeFlow.value
                val cal = calibrationFlow.value
                val activeIdx = activeGroupIndexFlow.value
                val activeGroup = groupsFlow.value.getOrNull(activeIdx)

                when (mode) {
                    AnalysisMode.CALIBRATE_SCALE -> {
                        if (cal.referenceP2 != null) {
                            calibrationFlow.update { it.copy(referenceP2 = null) }
                            savedStateHandle["show_target_grid"] = false
                        } else if (cal.referenceP1 != null) {
                            calibrationFlow.update { it.copy(referenceP1 = null) }
                        }
                    }
                    AnalysisMode.SET_AIM_POINT -> {
                        if (activeGroup?.aimPoint != null) {
                            groupsFlow.update { currentGroups ->
                                if (activeIdx in currentGroups.indices) {
                                    val mutable = currentGroups.toMutableList()
                                    mutable[activeIdx] = mutable[activeIdx].copy(aimPoint = null)
                                    mutable
                                } else currentGroups
                            }
                        } else if (cal.referenceP2 != null) {
                            calibrationFlow.update { it.copy(referenceP2 = null) }
                        } else if (cal.referenceP1 != null) {
                            calibrationFlow.update { it.copy(referenceP1 = null) }
                        }
                    }
                    AnalysisMode.MARK_IMPACTS -> {
                        if (activeGroup != null && activeGroup.impacts.isNotEmpty()) {
                            groupsFlow.update { currentGroups ->
                                if (activeIdx in currentGroups.indices) {
                                    val mutable = currentGroups.toMutableList()
                                    val targetGroup = mutable[activeIdx]
                                    mutable[activeIdx] = targetGroup.copy(impacts = targetGroup.impacts.dropLast(1))
                                    mutable
                                } else currentGroups
                            }
                        } else if (activeGroup?.aimPoint != null) {
                            groupsFlow.update { currentGroups ->
                                if (activeIdx in currentGroups.indices) {
                                    val mutable = currentGroups.toMutableList()
                                    mutable[activeIdx] = mutable[activeIdx].copy(aimPoint = null)
                                    mutable
                                } else currentGroups
                            }
                        } else if (cal.referenceP2 != null) {
                            calibrationFlow.update { it.copy(referenceP2 = null) }
                        } else if (cal.referenceP1 != null) {
                            calibrationFlow.update { it.copy(referenceP1 = null) }
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.ClearAllImpacts -> {
                val activeIdx = activeGroupIndexFlow.value
                groupsFlow.update { currentGroups ->
                    if (activeIdx in currentGroups.indices) {
                        val mutable = currentGroups.toMutableList()
                        mutable[activeIdx] = mutable[activeIdx].copy(impacts = emptyList(), aimPoint = null)
                        mutable
                    } else currentGroups
                }
            }
            is TargetAnalysisUiAction.ResetCalibration -> {
                resetCalibrationState()
            }
            is TargetAnalysisUiAction.SetMode -> {
                // Auto-discard perspective if switching modes during perspective edit
                if (isPerspectiveModeFlow.value) {
                    discardPerspectiveState()
                }
                savedStateHandle["mode"] = action.mode
            }
            is TargetAnalysisUiAction.ToggleStatsCard -> {
                val current = savedStateHandle.get<Boolean>("show_stats_card") ?: true
                savedStateHandle["show_stats_card"] = !current
            }
            is TargetAnalysisUiAction.ToggleTargetGrid -> {
                val current = showTargetGridFlow.value
                savedStateHandle["show_target_grid"] = !current
            }
            is TargetAnalysisUiAction.ToggleGroupRow -> {
                val current = savedStateHandle.get<Boolean>("show_group_row") ?: false
                savedStateHandle["show_group_row"] = !current
            }
            is TargetAnalysisUiAction.AddGroup -> {
                groupsFlow.update { currentGroups ->
                    val nextLabel = generateGroupLabel(currentGroups.size)
                    val colorIndex = currentGroups.size % GROUP_COLORS.size
                    val newGroup = ShotGroup(
                        id = UUID.randomUUID().toString(),
                        name = nextLabel,
                        colorHex = GROUP_COLORS[colorIndex],
                        aimPoint = null,
                        impacts = emptyList()
                    )
                    val updated = currentGroups + newGroup
                    savedStateHandle["active_group_idx"] = updated.lastIndex
                    updated
                }
            }
            is TargetAnalysisUiAction.SelectGroup -> {
                val currentGroups = groupsFlow.value
                if (action.index in currentGroups.indices) {
                    savedStateHandle["active_group_idx"] = action.index
                }
            }
            is TargetAnalysisUiAction.UpdateMetadata -> {
                calibrationFlow.update { it.copy(metadata = action.metadata) }
                savedStateHandle["show_meta_dialog"] = false
            }
            is TargetAnalysisUiAction.ToggleMetadataDialog -> {
                savedStateHandle["show_meta_dialog"] = action.show
            }
            is TargetAnalysisUiAction.SetZoomScale -> {
                savedStateHandle["zoom_scale"] = action.scale.coerceIn(1.0f, 4.0f)
            }
            is TargetAnalysisUiAction.StartPerspectiveEdit -> {
                val quad = PerspectiveWarpUtil.createDefaultQuad(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight
                )
                perspectiveQuadFlow.value = quad
                isPerspectiveModeFlow.value = true
                savedStateHandle["show_target_grid"] = true
                // Preserve the current URI as original (if not already in a re-edit)
                if (originalTargetImageUriFlow.value == null) {
                    originalTargetImageUriFlow.value = savedStateHandle.get<String?>("target_image_uri")
                }
                // Reset zoom/pan for full visibility (handled in composable via LaunchedEffect)
                savedStateHandle["zoom_scale"] = 1.0f
            }
            is TargetAnalysisUiAction.UpdatePerspectiveCorner -> {
                val currentQuad = perspectiveQuadFlow.value ?: return
                val newQuad = when (action.cornerIndex) {
                    0 -> currentQuad.copy(topLeft = action.offset)
                    1 -> currentQuad.copy(topRight = action.offset)
                    2 -> currentQuad.copy(bottomRight = action.offset)
                    3 -> currentQuad.copy(bottomLeft = action.offset)
                    else -> currentQuad
                }
                perspectiveQuadFlow.value = newQuad
            }
            is TargetAnalysisUiAction.ApprovePerspective -> {
                val quad = perspectiveQuadFlow.value ?: return
                if (!PerspectiveWarpUtil.isConvexQuad(quad)) return
                val sourceUri = originalTargetImageUriFlow.value
                    ?: savedStateHandle.get<String?>("target_image_uri") ?: return

                isPerspectiveProcessingFlow.value = true
                viewModelScope.launch {
                    try {
                        val warpedUri = PerspectiveWarpUtil.applyPerspectiveWarp(
                            context = action.context,
                            sourceImageUri = sourceUri,
                            quad = quad,
                            canvasWidth = action.canvasWidth,
                            canvasHeight = action.canvasHeight
                        )
                        // Update target image and original reference URI to the new warped result
                        val newUriString = warpedUri.toString()
                        savedStateHandle["target_image_uri"] = newUriString
                        originalTargetImageUriFlow.value = newUriString
                        savedStateHandle["image_rotation"] = 0f
                        // Exit perspective mode
                        isPerspectiveModeFlow.value = false
                        perspectiveQuadFlow.value = null
                        isPerspectiveProcessingFlow.value = false
                        // Reset calibration since geometry changed
                        resetCalibrationState()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        isPerspectiveProcessingFlow.value = false
                    }
                }
            }
            is TargetAnalysisUiAction.DiscardPerspective -> {
                discardPerspectiveState()
            }
            is TargetAnalysisUiAction.StartCropEdit -> {
                val rect = PerspectiveWarpUtil.createDefaultCropRect(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight
                )
                cropRectFlow.value = rect
                isCropModeFlow.value = true
                if (originalTargetImageUriFlow.value == null) {
                    originalTargetImageUriFlow.value = savedStateHandle.get<String?>("target_image_uri")
                }
                savedStateHandle["zoom_scale"] = 1.0f
            }
            is TargetAnalysisUiAction.UpdateCropCorner -> {
                val currentRect = cropRectFlow.value ?: return
                val minSize = 30f
                val cw = action.canvasWidth
                val ch = action.canvasHeight
                val pos = action.offset

                val newRect = when (action.cornerIndex) {
                    0 -> {
                        val newL = pos.x.coerceIn(0f, currentRect.right - minSize)
                        val newT = pos.y.coerceIn(0f, currentRect.bottom - minSize)
                        currentRect.copy(left = newL, top = newT)
                    }
                    1 -> {
                        val newR = pos.x.coerceIn(currentRect.left + minSize, cw)
                        val newT = pos.y.coerceIn(0f, currentRect.bottom - minSize)
                        currentRect.copy(right = newR, top = newT)
                    }
                    2 -> {
                        val newR = pos.x.coerceIn(currentRect.left + minSize, cw)
                        val newB = pos.y.coerceIn(currentRect.top + minSize, ch)
                        currentRect.copy(right = newR, bottom = newB)
                    }
                    3 -> {
                        val newL = pos.x.coerceIn(0f, currentRect.right - minSize)
                        val newB = pos.y.coerceIn(currentRect.top + minSize, ch)
                        currentRect.copy(left = newL, bottom = newB)
                    }
                    else -> currentRect
                }
                cropRectFlow.value = newRect
            }
            is TargetAnalysisUiAction.ApproveCrop -> {
                val rect = cropRectFlow.value ?: return
                val sourceUri = originalTargetImageUriFlow.value
                    ?: savedStateHandle.get<String?>("target_image_uri") ?: return

                isCropProcessingFlow.value = true
                viewModelScope.launch {
                    try {
                        val croppedUri = PerspectiveWarpUtil.applyImageCrop(
                            context = action.context,
                            sourceImageUri = sourceUri,
                            cropRect = rect,
                            canvasWidth = action.canvasWidth,
                            canvasHeight = action.canvasHeight
                        )
                        val newUriString = croppedUri.toString()
                        savedStateHandle["target_image_uri"] = newUriString
                        originalTargetImageUriFlow.value = newUriString
                        savedStateHandle["image_rotation"] = 0f
                        isCropModeFlow.value = false
                        cropRectFlow.value = null
                        isCropProcessingFlow.value = false
                        resetCalibrationState()
                    } catch (e: Exception) {
                        e.printStackTrace()
                        isCropProcessingFlow.value = false
                    }
                }
            }
            is TargetAnalysisUiAction.DiscardCrop -> {
                discardCropState()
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
     * Cleanly exits perspective editing mode and restores pre-edit state.
     */
    private fun discardPerspectiveState() {
        isPerspectiveModeFlow.value = false
        perspectiveQuadFlow.value = null
        isPerspectiveProcessingFlow.value = false
        if (calibrationFlow.value.referenceP1 == null || calibrationFlow.value.referenceP2 == null) {
            savedStateHandle["show_target_grid"] = false
        }
        // Restore original image if it was preserved and we haven't approved yet
        val origUri = originalTargetImageUriFlow.value
        if (origUri != null) {
            val currentUri = savedStateHandle.get<String?>("target_image_uri")
            // Only restore if the current URI is different (meaning a warp was applied)
            // On simple discard, the URI hasn't changed, so no restoration needed
            originalTargetImageUriFlow.value = null
        }
    }

    /**
     * Cleanly exits crop editing mode.
     */
    private fun discardCropState() {
        isCropModeFlow.value = false
        cropRectFlow.value = null
        isCropProcessingFlow.value = false
        if (calibrationFlow.value.referenceP1 == null || calibrationFlow.value.referenceP2 == null) {
            savedStateHandle["show_target_grid"] = false
        }
    }
}
