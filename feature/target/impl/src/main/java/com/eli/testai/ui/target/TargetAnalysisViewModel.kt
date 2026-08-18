package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.ui.toPointF
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.repository.UserSettingsRepository
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.scanner.TargetScannerState
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class TargetAnalysisViewModel (
    private val savedStateHandle: SavedStateHandle,
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase,
    private val rotateTargetImageUseCase: RotateTargetImageUseCase,
    private val repository: TargetRepository,
    private val scannerManager: TargetScannerManager,
    private val userSettingsRepository: UserSettingsRepository
) : ViewModel() {

    private val transientStateManager = TargetTransientStateManager(savedStateHandle)

    private val initialMode = transientStateManager.uiToggles.value.mode

    private val domainStateHolder = TargetDomainStateHolder(
        initialTargetImageUri = transientStateManager.currentState.targetImageUri,
        calculateShotGroupUseCase = calculateShotGroupUseCase,
        rotateTargetImageUseCase = rotateTargetImageUseCase
    )

    val messageManager = com.eli.testai.core.ui.UiMessageManager()

    val hasSavedProfiles: StateFlow<Boolean> = repository.getShootingProfiles()
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val activeProfile: StateFlow<ShootingProfile?> = repository.activeProfile

    private val activeProfileFlow = repository.activeProfile
        .onEach { profile ->
            if (profile != null) {
                domainStateHolder.applyProfile(profile)
            } else {
                val profiles = repository.getShootingProfiles().firstOrNull()
                val firstProfile = profiles?.firstOrNull()
                if (firstProfile != null) {
                    repository.setActiveShootingProfile(firstProfile)
                }
            }
        }

    private val uiControlsFlow = combine(transientStateManager.transientStateFlow, transientStateManager.uiToggles, messageManager.messages) { trans, toggles, msgs ->
        TargetUiControlsState(trans, toggles, msgs)
    }

    private val domainMathFlow = combine(activeProfileFlow, domainStateHolder.domainState, domainStateHolder.calculatedGroupsFlow) { _, domain, groups ->
        TargetDomainMathState(domain.calibration, groups, domain.imageRotationDegrees)
    }

    private val externalStateFlow = combine(scannerManager.scannerState, userSettingsRepository.userSettings) { scanner, settings ->
        TargetExternalState(scanner, settings)
    }

    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        uiControlsFlow,
        domainMathFlow,
        externalStateFlow
    ) { uiControls, domainMath, external ->
        val calculatedGroups = domainMath.groups
        val validGroupIndex = uiControls.uiToggles.activeGroupIndex.coerceIn(
            0, (calculatedGroups.size - 1).coerceAtLeast(0)
        )
        val scannerState = external.scannerState as TargetScannerState
        val userSettings = external.userSettings as UserSettings

        TargetAnalysisUiState.Success(
            mode = uiControls.uiToggles.mode,
            targetImageUri = uiControls.transientState.targetImageUri,
            imageRotationDegrees = domainMath.imageRotationDegrees,
            calibration = domainMath.baseCalibration ?: TargetCalibration(
                referenceP1 = null,
                referenceP2 = null,
                referenceLength = 1.0f,
                unit = MeasurementUnit.INCHES,
                distanceValue = 100.0f,
                caliber = CaliberPreset.CAL_223_REM,
                turretIncrement = TurretIncrement.MOA_QUARTER,
                metadata = TargetMetadata()
            ),
            groups = calculatedGroups,
            activeGroupIndex = validGroupIndex,
            showStatsCard = uiControls.uiToggles.showStatsCard,
            showTargetGrid = uiControls.uiToggles.showTargetGrid,
            zoomScale = uiControls.uiToggles.zoomScale,
            showGroupRow = uiControls.uiToggles.showGroupRow,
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
            userMessages = uiControls.userMessages
        ) as TargetAnalysisUiState
    }
    .onStart { emit(TargetAnalysisUiState.Loading) }
    .catch { emit(TargetAnalysisUiState.Error(it.message ?: "Target Analysis Pipeline Error")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TargetAnalysisUiState.Loading
    )





    suspend fun saveCurrentSession() {
        val currentState = uiState.value as? TargetAnalysisUiState.Success ?: return
        repository.saveTargetSession(
            calibration = currentState.calibration,
            activeResult = currentState.result,
            groups = currentState.groups
        )
        messageManager.showMessage(com.eli.testai.core.common.R.string.msg_session_saved)
    }

    fun onAction(action: TargetAnalysisUiAction) {
        when (action) {
            is TargetAnalysisUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
            is TargetAnalysisUiAction.SetMode -> {
                val currentDomain = domainStateHolder.domainState.value
                val currentToggles = transientStateManager.uiToggles.value
                val isCalibrated = currentDomain.targetImageUri != null &&
                        currentDomain.calibration.referenceP1 != null &&
                        currentDomain.calibration.referenceP2 != null

                val activeGroup = currentDomain.groups.getOrNull(currentToggles.activeGroupIndex)
                val hasAimPoint = activeGroup?.aimPoint != null || currentDomain.calibration.aimPoint != null

                if (action.mode != AnalysisMode.CALIBRATE_SCALE && !isCalibrated) {
                    messageManager.showMessage(com.eli.testai.core.common.R.string.msg_calibrate_scale_first)
                    return
                }
                if (action.mode == AnalysisMode.MARK_IMPACTS && !hasAimPoint) {
                    messageManager.showMessage(com.eli.testai.core.common.R.string.msg_set_aim_point_first)
                    return
                }
                transientStateManager.setMode(action.mode)
            }

            is TargetAnalysisUiAction.SetTargetImageUri -> {
                transientStateManager.setTargetImageUri(action.uriString)
                scannerManager.discardScannerState()
                domainStateHolder.setTargetImageUri(action.uriString)
            }
            is TargetAnalysisUiAction.ClearTargetImage -> {
                transientStateManager.clearTargetImageUri()
                scannerManager.discardScannerState()
                domainStateHolder.clearTargetImageUri()
            }
            is TargetAnalysisUiAction.RotateTargetImage -> {
                domainStateHolder.rotateTargetImage(action.canvasWidth, action.canvasHeight)
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    domainStateHolder.updateCalibration { it.copy(referenceP1 = action.offset.toPointF()) }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    domainStateHolder.updateCalibration { it.copy(referenceP2 = action.offset.toPointF()) }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val newLength = action.length.coerceIn(0.01f, 500f)
                domainStateHolder.updateCalibration { it.copy(referenceLength = newLength) }
            }
            is TargetAnalysisUiAction.SelectGunType -> {
                domainStateHolder.updateCalibration { 
                    it.copy(
                        gunType = action.gunType,
                        caliber = action.gunType.defaultCaliber,
                        turretIncrement = action.gunType.defaultTurret,
                        riserHeightInches = 0.0f
                    )
                }
            }
            is TargetAnalysisUiAction.UpdateRiserHeight -> {
                val validHeight = action.heightInches.coerceAtLeast(0.0f)
                domainStateHolder.updateCalibration { it.copy(riserHeightInches = validHeight) }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                domainStateHolder.updateCalibration { it.copy(unit = action.unit) }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                domainStateHolder.updateCalibration { it.copy(turretIncrement = action.increment) }
            }
            is TargetAnalysisUiAction.UpdateDistance -> {
                val newDist = action.yards.coerceAtLeast(1.0f)
                domainStateHolder.updateCalibration { it.copy(distanceValue = newDist) }
            }
            is TargetAnalysisUiAction.UpdateZeroDistance -> {
                val newZeroDist = action.yards.coerceAtLeast(1.0f)
                domainStateHolder.updateCalibration { it.copy(zeroDistanceValue = newZeroDist) }
            }
            is TargetAnalysisUiAction.UpdateSightHeight -> {
                val newHeight = action.heightInches.coerceAtLeast(0.1f)
                domainStateHolder.updateCalibration { current ->
                    current.copy(
                        riserHeightInches = (newHeight - current.gunType.baseSightHeightInches).coerceAtLeast(0.0f)
                    )
                }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                domainStateHolder.updateCalibration { it.copy(distanceUnit = action.unit) }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                domainStateHolder.updateCalibration { it.copy(caliber = action.caliber) }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                    domainStateHolder.updateActiveGroup(activeIdx) { it.copy(aimPoint = action.offset?.toPointF()) }
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                    domainStateHolder.updateActiveGroup(activeIdx) { group ->
                        val newImpact = BulletImpact(
                            id = UUID.randomUUID().toString(),
                            offset = action.offset.toPointF()
                        )
                        group.copy(impacts = group.impacts + newImpact)
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateImpactOffset -> {
                if (isValidOffset(action.offset)) {
                    val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                    domainStateHolder.updateActiveGroup(activeIdx) { group ->
                        if (action.index in group.impacts.indices) {
                            val updatedImpacts = group.impacts.toMutableList().apply {
                                this[action.index] = this[action.index].copy(offset = action.offset.toPointF())
                            }
                            group.copy(impacts = updatedImpacts)
                        } else group
                    }
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                when (transientStateManager.uiToggles.value.mode) {
                    AnalysisMode.SET_AIM_POINT -> {
                        domainStateHolder.updateActiveGroup(activeIdx) { it.copy(aimPoint = null) }
                        domainStateHolder.updateCalibration { it.copy(aimPoint = null) }
                    }
                    AnalysisMode.MARK_IMPACTS -> {
                        domainStateHolder.updateActiveGroup(activeIdx) { group ->
                            if (group.impacts.isNotEmpty()) {
                                group.copy(impacts = group.impacts.dropLast(1))
                            } else group
                        }
                    }
                    else -> {}
                }
            }

            is TargetAnalysisUiAction.ClearAllImpacts -> {
                val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                domainStateHolder.updateActiveGroup(activeIdx) { it.copy(impacts = emptyList()) }
            }
            is TargetAnalysisUiAction.ResetCalibration -> {
                domainStateHolder.resetCalibration()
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
                domainStateHolder.resetCalibration()
                transientStateManager.setZoomScale(1.0f)
            }
            is TargetAnalysisUiAction.UpdateScannerCorner -> {
                scannerManager.updateCorner(action.cornerIndex, action.offset)
            }
            is TargetAnalysisUiAction.ToggleMagicColor -> {
                scannerManager.toggleMagicColor()
            }
            is TargetAnalysisUiAction.ApproveScanner -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val result = scannerManager.applyScannerCrop(
                        action.canvasWidth,
                        action.canvasHeight,
                        domainStateHolder.domainState.value.targetImageUri
                    )
                    result.fold(
                        onSuccess = { newUri ->
                            transientStateManager.setTargetImageUri(newUri)
                            domainStateHolder.setTargetImageUri(newUri)
                            messageManager.showMessage(com.eli.testai.core.common.R.string.msg_scanned_cropped)
                        },
                        onFailure = {
                            messageManager.showMessage(com.eli.testai.core.common.R.string.err_scanner_crop_failed)
                        }
                    )
                }
            }
            is TargetAnalysisUiAction.DiscardScanner -> {
                scannerManager.discardScannerState()
            }
        }
    }

    private fun isValidOffset(offset: Offset?): Boolean {
        if (offset == null) return true
        return !offset.x.isNaN() && !offset.y.isNaN() && !offset.x.isInfinite() && !offset.y.isInfinite()
    }
}


