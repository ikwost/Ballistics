package com.eli.testai.ui.target

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.common.R
import com.eli.testai.core.model.PointF
import com.eli.testai.core.model.Result
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.ui.UiMessageManager
import com.eli.testai.domain.usecase.ModeTransitionValidationResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TargetAnalysisViewModel(
    private val useCases: TargetUseCases,
    private val scannerManager: TargetScannerManager,
    private val savedStateHandle: SavedStateHandle,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val transientStateManager = TargetTransientStateManager(savedStateHandle)

    private val domainStateHolder = TargetDomainStateHolder(
        initialTargetImageUri = transientStateManager.currentState.targetImageUri,
        activeProfileFlow = useCases.observeActiveProfile(),
        userSettingsFlow = useCases.observeUserSettings(),
        calculateShotGroupUseCase = useCases.calculateShotGroup,
        rotateTargetImageUseCase = useCases.rotateTargetImage,
        addTargetImpactUseCase = useCases.addTargetImpact,
        updateTargetImpactUseCase = useCases.updateTargetImpact,
        undoTargetImpactUseCase = useCases.undoTargetImpact,
        clearTargetImpactsUseCase = useCases.clearTargetImpacts,
        setTargetAimPointUseCase = useCases.setTargetAimPoint,
        addTargetGroupUseCase = useCases.addTargetGroup,
        defaultDispatcher = defaultDispatcher
    )

    val messageManager = UiMessageManager()

    val activeProfile: StateFlow<ShootingProfile?> = useCases.observeActiveProfile()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private fun updateCalibration(transform: (TargetCalibration) -> TargetCalibration) {
        domainStateHolder.updateCalibration(transform)
        useCases.updateActiveCalibration(transform)
    }

    private fun resetCalibration() {
        domainStateHolder.resetCalibration()
        useCases.resetActiveCalibration()
    }

    private val hasSavedProfilesFlow: Flow<Boolean> = useCases.getShootingProfiles()
        .map { it.isNotEmpty() }

    private val scannerMessagesAndProfilesFlow = combine(
        scannerManager.scannerState,
        messageManager.messages,
        hasSavedProfilesFlow
    ) { scanner, messages, hasProfiles ->
        Triple(scanner, messages, hasProfiles)
    }

    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        domainStateHolder.domainCalculationsFlow,
        useCases.observeUserSettings(),
        transientStateManager.uiToggles,
        scannerMessagesAndProfilesFlow
    ) { domainMath, userSettings, toggles, (scannerState, messages, hasSavedProfiles) ->
        val calculatedGroups = domainMath.groups
        val validGroupIndex = toggles.activeGroupIndex.coerceIn(
            0, (calculatedGroups.size - 1).coerceAtLeast(0)
        )

        TargetAnalysisUiState.Success(
            mode = toggles.mode,
            targetImageUri = domainMath.targetImageUri,
            imageRotationDegrees = domainMath.imageRotationDegrees,
            calibration = domainMath.calibration,
            groups = calculatedGroups,
            activeGroupIndex = validGroupIndex,
            showStatsCard = toggles.showStatsCard,
            showTargetGrid = toggles.showTargetGrid,
            zoomScale = toggles.zoomScale,
            showGroupRow = toggles.showGroupRow,
            isScannerMode = scannerState.isScannerMode,
            scannerQuad = scannerState.scannerQuad,
            isMagicColorEnabled = scannerState.isMagicColorEnabled,
            originalTargetImageUri = scannerState.originalTargetImageUri,
            isScannerProcessing = scannerState.isScannerProcessing,
            calibrationDotStyle = userSettings.calibrationDotStyle,
            calibrationDotColor = userSettings.calibrationDotColor,
            aimDotStyle = userSettings.aimDotStyle,
            aimDotColor = userSettings.aimDotColor,
            shotDotStyle = userSettings.shotDotStyle,
            shotDotColor = userSettings.shotDotColor,
            moaDotStyle = userSettings.moaDotStyle,
            moaDotColor = userSettings.moaDotColor,
            showImpactNumbersOnCanvas = userSettings.showImpactNumbersOnCanvas,
            hasSavedProfiles = hasSavedProfiles,
            activeProfile = domainMath.activeProfile,
            userMessages = messages
        ) as TargetAnalysisUiState
    }
    .onStart {
        emit(TargetAnalysisUiState.Loading)
        ensureInitialActiveProfile()
    }
    .catch { emit(TargetAnalysisUiState.Error(it.message ?: "Target Analysis Pipeline Error")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TargetAnalysisUiState.Loading
    )

    private fun ensureInitialActiveProfile() {
        viewModelScope.launch {
            val active = useCases.observeActiveProfile().firstOrNull()
            if (active == null) {
                val firstProfile = useCases.getShootingProfiles().firstOrNull()?.firstOrNull()
                if (firstProfile != null) {
                    useCases.selectActiveProfile(firstProfile)
                }
            }
        }
    }

    fun onAction(action: TargetAnalysisUiAction) {
        when (action) {
            is TargetAnalysisUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
            is TargetAnalysisUiAction.SetMode -> {
                val currentDomain = domainStateHolder.domainState.value
                val currentToggles = transientStateManager.uiToggles.value
                val activeGroup = currentDomain.groups.getOrNull(currentToggles.activeGroupIndex)
                val validation = useCases.validateAnalysisModeTransition(
                    targetMode = action.mode.name,
                    targetImageUri = currentDomain.targetImageUri,
                    calibration = currentDomain.calibration,
                    activeGroup = activeGroup
                )
                when (validation) {
                    is ModeTransitionValidationResult.Valid -> {
                        transientStateManager.setMode(action.mode)
                    }
                    is ModeTransitionValidationResult.RequiresScaleCalibration -> {
                        messageManager.showMessage(R.string.msg_calibrate_scale_first)
                    }
                    is ModeTransitionValidationResult.RequiresAimPoint -> {
                        messageManager.showMessage(R.string.msg_set_aim_point_first)
                    }
                }
            }

            is TargetAnalysisUiAction.SetTargetImageUri -> {
                domainStateHolder.setTargetImageUri(action.uriString)
                transientStateManager.setTargetImageUri(action.uriString)
                scannerManager.discardScannerState()
            }
            is TargetAnalysisUiAction.ImportImage -> {
                viewModelScope.launch {
                    val result = useCases.importTargetImage(action.uriString)
                    when (result) {
                        is Result.Success -> {
                            domainStateHolder.setTargetImageUri(result.data)
                            transientStateManager.setTargetImageUri(result.data)
                            scannerManager.discardScannerState()
                        }
                        is Result.Error -> {
                            messageManager.showMessage(R.string.err_target_image_load_failed)
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.ClearTargetImage -> {
                domainStateHolder.clearTargetImageUri()
                transientStateManager.clearTargetImageUri()
                scannerManager.discardScannerState()
            }
            is TargetAnalysisUiAction.RotateTargetImage -> {
                domainStateHolder.rotateTargetImage(action.canvasWidth, action.canvasHeight)
                useCases.updateActiveCalibration(domainStateHolder.domainState.value.calibration)
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                if (isValidPoint(action.point) && !scannerManager.scannerState.value.isScannerMode) {
                    updateCalibration { it.copy(referenceP1 = action.point) }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (isValidPoint(action.point) && !scannerManager.scannerState.value.isScannerMode) {
                    updateCalibration { it.copy(referenceP2 = action.point) }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val newLength = action.length.coerceIn(0.01f, 500f)
                updateCalibration { it.copy(referenceLength = newLength) }
            }
            is TargetAnalysisUiAction.SelectGunType -> {
                updateCalibration { current ->
                    useCases.changeTargetGunType(current, action.gunType)
                }
            }
            is TargetAnalysisUiAction.UpdateRiserHeight -> {
                val validHeight = action.heightInches.coerceAtLeast(0.0f)
                updateCalibration { it.copy(riserHeightInches = validHeight) }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                updateCalibration { current ->
                    current.copy(unit = action.unit)
                }
                viewModelScope.launch {
                    useCases.changeTargetMeasurementUnit(action.unit)
                }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                viewModelScope.launch {
                    useCases.changeTargetTurretIncrement(action.increment)
                }
            }
            is TargetAnalysisUiAction.UpdateDistance -> {
                val newDist = action.yards.coerceAtLeast(1.0f)
                updateCalibration { it.copy(distanceValue = newDist) }
            }
            is TargetAnalysisUiAction.UpdateZeroDistance -> {
                val newZeroDist = action.yards.coerceAtLeast(1.0f)
                updateCalibration { it.copy(zeroDistanceValue = newZeroDist) }
            }
            is TargetAnalysisUiAction.UpdateSightHeight -> {
                val currentCal = domainStateHolder.domainState.value.calibration
                val newRiserHeight = useCases.calculateRiserSightHeight(currentCal.gunType, action.heightInches)
                updateCalibration { current ->
                    current.copy(riserHeightInches = newRiserHeight)
                }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                updateCalibration { current ->
                    current.copy(distanceUnit = action.unit)
                }
                viewModelScope.launch {
                    useCases.changeTargetDistanceUnit(action.unit)
                }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                updateCalibration { it.copy(caliber = action.caliber) }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                if (isValidPoint(action.point) && !scannerManager.scannerState.value.isScannerMode) {
                    val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                    domainStateHolder.setAimPoint(activeIdx, action.point)
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                if (isValidPoint(action.point) && !scannerManager.scannerState.value.isScannerMode) {
                    val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                    domainStateHolder.addImpact(activeIdx, action.point)
                }
            }
            is TargetAnalysisUiAction.UpdateImpactOffset -> {
                if (isValidPoint(action.point)) {
                    val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                    domainStateHolder.updateImpactOffset(activeIdx, action.index, action.point)
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                val modeName = transientStateManager.uiToggles.value.mode.name
                domainStateHolder.undoLastImpact(activeIdx, modeName)
            }

            is TargetAnalysisUiAction.ClearAllImpacts -> {
                val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                domainStateHolder.clearAllImpacts(activeIdx)
            }
            is TargetAnalysisUiAction.ResetCalibration -> {
                resetCalibration()
            }
            is TargetAnalysisUiAction.ToggleStatsCard -> {
                transientStateManager.toggleStatsCard()
            }
            is TargetAnalysisUiAction.ToggleTargetGrid -> {
                transientStateManager.toggleTargetGrid()
            }
            is TargetAnalysisUiAction.ToggleGroupRow -> {
                transientStateManager.toggleGroupRow()
            }
            is TargetAnalysisUiAction.AddGroup -> {
                val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                val newIdx = domainStateHolder.addGroup(activeIdx)
                if (newIdx != activeIdx) {
                    transientStateManager.setActiveGroupIndex(newIdx)
                }
            }
            is TargetAnalysisUiAction.SelectGroup -> {
                val maxIdx = domainStateHolder.domainState.value.groups.size - 1
                if (action.index in 0..maxIdx) {
                    transientStateManager.setActiveGroupIndex(action.index)
                }
            }
            is TargetAnalysisUiAction.SetZoomScale -> {
                transientStateManager.setZoomScale(action.scale.coerceIn(0.5f, 5.0f))
            }
            is TargetAnalysisUiAction.StartScannerEdit -> {
                scannerManager.startScannerEdit(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight,
                    domainStateHolder.domainState.value.targetImageUri
                )
                resetCalibration()
                transientStateManager.setZoomScale(1.0f)
            }
            is TargetAnalysisUiAction.UpdateScannerCorner -> {
                scannerManager.updateCorner(action.cornerIndex, action.point)
            }
            is TargetAnalysisUiAction.ToggleMagicColor -> {
                scannerManager.toggleMagicColor()
            }
            is TargetAnalysisUiAction.ApproveScanner -> {
                val quad = scannerManager.toDomainPerspectiveQuad()
                val sourceUri = scannerManager.scannerState.value.originalTargetImageUri
                    ?: domainStateHolder.domainState.value.targetImageUri
                val magicColor = scannerManager.scannerState.value.isMagicColorEnabled

                if (quad != null && sourceUri != null) {
                    scannerManager.setProcessing(true)
                    viewModelScope.launch {
                        val result = useCases.cropTargetDocument(
                            sourceImageUri = sourceUri,
                            quad = quad,
                            canvasWidth = action.canvasWidth,
                            canvasHeight = action.canvasHeight,
                            applyMagicColor = magicColor
                        )
                        when (result) {
                            is Result.Success -> {
                                transientStateManager.setTargetImageUri(result.data)
                                domainStateHolder.setTargetImageUri(result.data)
                                scannerManager.onScanSuccess(result.data)
                                messageManager.showMessage(R.string.msg_scanned_cropped)
                            }
                            is Result.Error -> {
                                scannerManager.setProcessing(false)
                                messageManager.showMessage(R.string.err_scanner_crop_failed)
                            }
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.DiscardScanner -> {
                scannerManager.discardScannerState()
            }
            is TargetAnalysisUiAction.SaveSession -> {
                viewModelScope.launch {
                    val currentState = uiState.value as? TargetAnalysisUiState.Success ?: return@launch
                    val result = useCases.saveTargetSession(
                        calibration = currentState.calibration,
                        activeResult = currentState.result,
                        groups = currentState.groups
                    )
                    when (result) {
                        is Result.Success -> {
                            messageManager.showMessage(R.string.msg_session_saved)
                        }
                        is Result.Error -> {
                            messageManager.showMessage(R.string.err_saving_session)
                        }
                    }
                }
            }
        }
    }

    private fun isValidPoint(point: PointF?): Boolean {
        if (point == null) return true
        return !point.x.isNaN() && !point.y.isNaN() && !point.x.isInfinite() && !point.y.isInfinite()
    }
}
