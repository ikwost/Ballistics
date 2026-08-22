package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.core.common.R
import com.eli.testai.core.model.BulletImpact
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.ShootingProfile
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.model.defaultDistanceUnit
import com.eli.testai.core.model.defaultScaleUnit
import com.eli.testai.core.model.unitSystem
import com.eli.testai.core.ui.UiMessageManager
import com.eli.testai.core.ui.toPointF
import kotlinx.collections.immutable.toImmutableList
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

class TargetAnalysisViewModel(
    private val useCases: TargetUseCases,
    private val scannerManager: TargetScannerManager,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val transientStateManager = TargetTransientStateManager(savedStateHandle)

    private val initialMode = transientStateManager.uiToggles.value.mode

    private val domainStateHolder = TargetDomainStateHolder(
        initialTargetImageUri = transientStateManager.currentState.targetImageUri,
        calculateShotGroupUseCase = useCases.calculateShotGroup,
        rotateTargetImageUseCase = useCases.rotateTargetImage
    )

    val messageManager = UiMessageManager()

    val hasSavedProfiles: StateFlow<Boolean> = useCases.getShootingProfiles()
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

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

    private val activeProfileFlow = useCases.observeActiveProfile()
        .onEach { profile ->
            if (profile != null) {
                domainStateHolder.applyProfile(profile)
                useCases.updateActiveCalibration { current ->
                    val matchedGunType = GunTypePreset.fromValue(profile.gunTypeName)
                    val matchedCaliber = CaliberPreset.fromValue(profile.caliberName)
                    val matchedTurret = TurretIncrement.fromString(profile.turretIncrementName)
                    val matchedUnit = MeasurementUnit.fromValue(profile.unitSymbol)
                    val matchedDistanceUnit = DistanceUnit.fromValue(profile.distanceUnitName)
                    current.copy(
                        gunType = matchedGunType,
                        caliber = matchedCaliber,
                        turretIncrement = matchedTurret,
                        unit = matchedUnit,
                        distanceUnit = matchedDistanceUnit,
                        distanceValue = profile.distanceYards,
                        zeroDistanceValue = profile.zeroDistanceYards,
                        riserHeightInches = profile.riserHeightInches,
                        metadata = current.metadata.copy(
                            rifleName = profile.title,
                            bulletGrain = profile.bulletGrain,
                            velocityFps = profile.velocityFps,
                            ballisticCoefficient = profile.ballisticCoefficient,
                            weatherNotes = profile.notes
                        )
                    )
                }
            } else {
                val profiles = useCases.getShootingProfiles().firstOrNull()
                val firstProfile = profiles?.firstOrNull()
                if (firstProfile != null) {
                    useCases.selectActiveProfile(firstProfile)
                }
            }
        }

    private val userSettingsFlow = useCases.observeUserSettings()
        .onEach { settings ->
            domainStateHolder.applyUserSettings(settings)
            useCases.updateActiveCalibration { current ->
                current.copy(
                    unit = settings.scaleUnit,
                    distanceUnit = settings.distanceUnit,
                    turretIncrement = settings.turretIncrement
                )
            }
        }

    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        combine(activeProfileFlow, userSettingsFlow, domainStateHolder.domainCalculationsFlow) { _, _, calc -> calc },
        useCases.observeUserSettings(),
        transientStateManager.uiToggles,
        combine(scannerManager.scannerState, messageManager.messages) { s, m -> s to m }
    ) { domainMath, userSettings, toggles, (scannerState, messages) ->
        val calculatedGroups = domainMath.groups
        val validGroupIndex = toggles.activeGroupIndex.coerceIn(
            0, (calculatedGroups.size - 1).coerceAtLeast(0)
        )

        TargetAnalysisUiState.Success(
            mode = toggles.mode,
            targetImageUri = transientStateManager.currentState.targetImageUri,
            imageRotationDegrees = domainMath.imageRotationDegrees,
            calibration = domainMath.calibration,
            groups = calculatedGroups.toImmutableList(),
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
            userMessages = messages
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
        useCases.saveTargetSession(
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
                useCases.updateActiveCalibration(domainStateHolder.domainState.value.calibration)
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    updateCalibration { it.copy(referenceP1 = action.offset.toPointF()) }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    updateCalibration { it.copy(referenceP2 = action.offset.toPointF()) }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val newLength = action.length.coerceIn(0.01f, 500f)
                updateCalibration { it.copy(referenceLength = newLength) }
            }
            is TargetAnalysisUiAction.SelectGunType -> {
                updateCalibration { 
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
                updateCalibration { it.copy(riserHeightInches = validHeight) }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                val nextSystem = action.unit.unitSystem
                val nextDistanceUnit = nextSystem.defaultDistanceUnit
                updateCalibration { current ->
                    current.copy(unit = action.unit, distanceUnit = nextDistanceUnit)
                }
                viewModelScope.launch {
                    val activeProfile = useCases.observeActiveProfile().firstOrNull()
                    if (activeProfile != null) {
                        val updatedProfile = activeProfile.copy(
                            unitSymbol = action.unit.symbol,
                            distanceUnitName = nextDistanceUnit.name
                        )
                        useCases.selectActiveProfile(updatedProfile)
                    }
                    useCases.updateUserSettings { current ->
                        current.copy(
                            unitSystem = nextSystem,
                            scaleUnit = action.unit,
                            distanceUnit = nextDistanceUnit
                        )
                    }
                }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                updateCalibration { it.copy(turretIncrement = action.increment) }
                viewModelScope.launch {
                    useCases.updateUserSettings { it.copy(turretIncrement = action.increment) }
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
                val newHeight = action.heightInches.coerceAtLeast(0.1f)
                updateCalibration { current ->
                    current.copy(
                        riserHeightInches = (newHeight - current.gunType.baseSightHeightInches).coerceAtLeast(0.0f)
                    )
                }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                val nextSystem = action.unit.unitSystem
                val nextScaleUnit = nextSystem.defaultScaleUnit
                updateCalibration { current ->
                    current.copy(distanceUnit = action.unit, unit = nextScaleUnit)
                }
                viewModelScope.launch {
                    val activeProfile = useCases.observeActiveProfile().firstOrNull()
                    if (activeProfile != null) {
                        val updatedProfile = activeProfile.copy(
                            unitSymbol = nextScaleUnit.symbol,
                            distanceUnitName = action.unit.name
                        )
                        useCases.selectActiveProfile(updatedProfile)
                    }
                    useCases.updateUserSettings { current ->
                        current.copy(
                            unitSystem = nextSystem,
                            distanceUnit = action.unit,
                            scaleUnit = nextScaleUnit
                        )
                    }
                }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                updateCalibration { it.copy(caliber = action.caliber) }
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
                        group.copy(impacts = (group.impacts + newImpact).toImmutableList())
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
                            group.copy(impacts = updatedImpacts.toImmutableList())
                        } else group
                    }
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                when (transientStateManager.uiToggles.value.mode) {
                    AnalysisMode.SET_AIM_POINT -> {
                        domainStateHolder.updateActiveGroup(activeIdx) { it.copy(aimPoint = null) }
                        updateCalibration { it.copy(aimPoint = null) }
                    }
                    AnalysisMode.MARK_IMPACTS -> {
                        domainStateHolder.updateActiveGroup(activeIdx) { group ->
                            if (group.impacts.isNotEmpty()) {
                                group.copy(impacts = group.impacts.dropLast(1).toImmutableList())
                            } else group
                        }
                    }
                    else -> {}
                }
            }

            is TargetAnalysisUiAction.ClearAllImpacts -> {
                val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                domainStateHolder.updateActiveGroup(activeIdx) { it.copy(impacts = kotlinx.collections.immutable.persistentListOf()) }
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
                            messageManager.showMessage(R.string.msg_scanned_cropped)
                        },
                        onFailure = {
                            messageManager.showMessage(R.string.err_scanner_crop_failed)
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
