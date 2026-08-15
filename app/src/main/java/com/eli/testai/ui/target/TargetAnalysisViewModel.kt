package com.eli.testai.ui.target

import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.data.repository.UserSettingsRepository
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.model.getOrNull
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.scanner.TargetScannerState
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class TargetAnalysisViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val calculateShotGroupUseCase: CalculateShotGroupUseCase,
    private val rotateTargetImageUseCase: RotateTargetImageUseCase,
    private val repository: TargetRepository,
    private val scannerManager: TargetScannerManager,
    private val userSettingsRepository: UserSettingsRepository
) : ViewModel() {

    private companion object {
        const val KEY_TARGET_IMAGE_URI = "saved_target_image_uri"
        const val KEY_ANALYSIS_MODE = "saved_analysis_mode"
    }

    private val savedImageUri: String? = savedStateHandle[KEY_TARGET_IMAGE_URI]
    private val savedModeName: String? = savedStateHandle[KEY_ANALYSIS_MODE]

    private val initialMode = savedModeName?.let {
        try { AnalysisMode.valueOf(it) } catch (_: Exception) { null }
    } ?: AnalysisMode.CALIBRATE_SCALE

    private val _domainState = MutableStateFlow(TargetDomainState(targetImageUri = savedImageUri))
    private val _uiToggles = MutableStateFlow(TargetUiToggles(mode = initialMode))

    private val _uiEvent = Channel<TargetAnalysisUiEvent>(Channel.BUFFERED)
    val uiEvent: Flow<TargetAnalysisUiEvent> = _uiEvent.receiveAsFlow()

    val hasSavedProfiles: StateFlow<Boolean> = repository.getShootingProfiles()
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val activeProfile: StateFlow<ShootingProfile?> = repository.activeProfile

    // Tier 1 Stream: Heavy Business Math execution ONLY when domain state changes.
    // Offloaded to Dispatchers.Default to prevent UI thread stuttering during touch gestures.
    private val calculatedGroupsFlow = _domainState
        .map { domain ->
            domain.groups.map { group ->
                val res = calculateShotGroupUseCase(
                    impacts = group.impacts,
                    calibration = domain.calibration,
                    aimPoint = group.aimPoint
                )
                group.copy(result = res.getOrNull())
            }
        }
        .distinctUntilChanged()

    // Tier 2 Stream: Merge lightweight UI controls with Tier 1 math results
    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        _domainState,
        _uiToggles,
        calculatedGroupsFlow,
        scannerManager.scannerState,
        userSettingsRepository.userSettings
    ) { domain: TargetDomainState, toggles: TargetUiToggles, calculatedGroups: List<ShotGroup>, scannerState: TargetScannerState, userSettings: UserSettings ->
        val validGroupIndex = toggles.activeGroupIndex.coerceIn(
            0, (calculatedGroups.size - 1).coerceAtLeast(0)
        )

        TargetAnalysisUiState.Success(
            mode = toggles.mode,
            targetImageUri = domain.targetImageUri,
            imageRotationDegrees = domain.imageRotationDegrees,
            calibration = domain.calibration,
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
            showImpactNumbersOnCanvas = userSettings.showImpactNumbersOnCanvas
        ) as TargetAnalysisUiState
    }
    .onStart { emit(TargetAnalysisUiState.Loading) }
    .catch { emit(TargetAnalysisUiState.Error(it.message ?: "Target Analysis Pipeline Error")) }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TargetAnalysisUiState.Loading
    )

    init {
        observeActiveProfile()
    }

    private fun observeActiveProfile() {
        viewModelScope.launch {
            repository.activeProfile.collect { profile ->
                if (profile != null) {
                    applyProfileToDomainState(profile)
                } else {
                    val profiles = repository.getShootingProfiles().firstOrNull()
                    val firstProfile = profiles?.firstOrNull()
                    if (firstProfile != null) {
                        repository.setActiveShootingProfile(firstProfile)
                    }
                }
            }
        }
    }

    private fun applyProfileToDomainState(profile: ShootingProfile) {
        val matchedCaliber = CaliberPreset.entries.find { it.displayName == profile.caliberName }
            ?: CaliberPreset.default()
        val matchedTurret = TurretIncrement.entries.find { it.name == profile.turretIncrementName }
            ?: TurretIncrement.MOA_QUARTER
        val matchedUnit = MeasurementUnit.entries.find { it.name == profile.unitSymbol }
            ?: MeasurementUnit.INCHES

        _domainState.update { current ->
            val updatedCalibration = current.calibration.copy(
                distanceValue = profile.distanceYards,
                caliber = matchedCaliber,
                turretIncrement = matchedTurret,
                unit = matchedUnit,
                metadata = TargetMetadata(
                    rifleName = profile.title,
                    bulletGrain = profile.bulletGrain,
                    velocityFps = profile.velocityFps,
                    ballisticCoefficient = profile.ballisticCoefficient
                )
            )
            current.copy(calibration = updatedCalibration)
        }
    }

    private fun sendEvent(event: TargetAnalysisUiEvent) {
        viewModelScope.launch { _uiEvent.send(event) }
    }

    suspend fun saveCurrentSession() {
        val currentState = uiState.value as? TargetAnalysisUiState.Success ?: return
        repository.saveTargetSession(
            calibration = currentState.calibration,
            activeResult = currentState.result,
            groups = currentState.groups
        )
        sendEvent(TargetAnalysisUiEvent.SessionSavedSuccessfully)
    }

    fun onAction(action: TargetAnalysisUiAction) {
        when (action) {
            is TargetAnalysisUiAction.SetMode -> {
                val currentDomain = _domainState.value
                val currentToggles = _uiToggles.value
                val isCalibrated = currentDomain.targetImageUri != null &&
                        currentDomain.calibration.referenceP1 != null &&
                        currentDomain.calibration.referenceP2 != null

                val activeGroup = currentDomain.groups.getOrNull(currentToggles.activeGroupIndex)
                val hasAimPoint = activeGroup?.aimPoint != null || currentDomain.calibration.aimPoint != null

                if (action.mode != AnalysisMode.CALIBRATE_SCALE && !isCalibrated) {
                    sendEvent(TargetAnalysisUiEvent.ShowSnackbar(com.eli.testai.R.string.msg_calibrate_scale_first))
                    return
                }
                if (action.mode == AnalysisMode.MARK_IMPACTS && !hasAimPoint) {
                    sendEvent(TargetAnalysisUiEvent.ShowSnackbar(com.eli.testai.R.string.msg_set_aim_point_first))
                    return
                }
                savedStateHandle[KEY_ANALYSIS_MODE] = action.mode.name
                _uiToggles.update { it.copy(mode = action.mode) }
            }

            is TargetAnalysisUiAction.SetTargetImageUri -> {
                savedStateHandle[KEY_TARGET_IMAGE_URI] = action.uriString
                _domainState.update { current ->
                    val isNewImage = current.targetImageUri != action.uriString
                    scannerManager.discardScannerState()
                    if (isNewImage) {
                        createResetDomainState(current.calibration).copy(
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
                savedStateHandle[KEY_TARGET_IMAGE_URI] = null
                scannerManager.discardScannerState()
                _domainState.update { current ->
                    createResetDomainState(current.calibration).copy(
                        targetImageUri = null,
                        imageRotationDegrees = 0f
                    )
                }
                _uiToggles.update { current ->
                    current.copy(
                        showTargetGrid = false,
                        mode = AnalysisMode.CALIBRATE_SCALE
                    )
                }
            }
            is TargetAnalysisUiAction.RotateTargetImage -> {
                _domainState.update { current ->
                    val rotatedResult = rotateTargetImageUseCase(
                        currentRotationDegrees = current.imageRotationDegrees,
                        calibration = current.calibration,
                        groups = current.groups,
                        canvasWidth = action.canvasWidth,
                        canvasHeight = action.canvasHeight
                    )
                    current.copy(
                        imageRotationDegrees = rotatedResult.newRotationDegrees,
                        calibration = rotatedResult.calibration,
                        groups = rotatedResult.groups
                    )
                }
            }
            is TargetAnalysisUiAction.SetReferenceP1 -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    _domainState.update { current ->
                        val newCal = current.calibration.copy(referenceP1 = action.offset)
                        current.copy(calibration = newCal)
                    }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    _domainState.update { current ->
                        val newCal = current.calibration.copy(referenceP2 = action.offset)
                        current.copy(calibration = newCal)
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val newLength = action.length.coerceIn(0.01f, 500f)
                _domainState.update { current ->
                    val newCal = current.calibration.copy(referenceLength = newLength)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectGunType -> {
                _domainState.update { current ->
                    val newCal = current.calibration.copy(
                        gunType = action.gunType,
                        caliber = action.gunType.defaultCaliber,
                        turretIncrement = action.gunType.defaultTurret,
                        riserHeightInches = 0.0f
                    )
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateRiserHeight -> {
                val validHeight = action.heightInches.coerceAtLeast(0.0f)
                _domainState.update { current ->
                    val newCal = current.calibration.copy(riserHeightInches = validHeight)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                _domainState.update { current ->
                    val newCal = current.calibration.copy(unit = action.unit)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                _domainState.update { current ->
                    val newCal = current.calibration.copy(turretIncrement = action.increment)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateDistance -> {
                val newDist = action.yards.coerceAtLeast(1.0f)
                _domainState.update { current ->
                    val newCal = current.calibration.copy(distanceValue = newDist)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateZeroDistance -> {
                val newZeroDist = action.yards.coerceAtLeast(1.0f)
                _domainState.update { current ->
                    val newCal = current.calibration.copy(zeroDistanceValue = newZeroDist)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateSightHeight -> {
                val newHeight = action.heightInches.coerceAtLeast(0.1f)
                _domainState.update { current ->
                    val newCal = current.calibration.copy(
                        riserHeightInches = (newHeight - current.calibration.gunType.baseSightHeightInches).coerceAtLeast(0.0f)
                    )
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                _domainState.update { current ->
                    val newCal = current.calibration.copy(distanceUnit = action.unit)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                _domainState.update { current ->
                    val newCal = current.calibration.copy(caliber = action.caliber)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    _domainState.update { current ->
                        val activeIdx = _uiToggles.value.activeGroupIndex
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == activeIdx) group.copy(aimPoint = action.offset) else group
                        }
                        current.copy(groups = updatedGroups)
                    }
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                if (isValidOffset(action.offset) && !scannerManager.scannerState.value.isScannerMode) {
                    _domainState.update { current ->
                        val activeIdx = _uiToggles.value.activeGroupIndex
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == activeIdx) {
                                val newImpact = BulletImpact(
                                    id = UUID.randomUUID().toString(),
                                    offset = action.offset
                                )
                                group.copy(impacts = group.impacts + newImpact)
                            } else group
                        }
                        current.copy(groups = updatedGroups)
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateImpactOffset -> {
                if (isValidOffset(action.offset)) {
                    _domainState.update { current ->
                        val activeIdx = _uiToggles.value.activeGroupIndex
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == activeIdx && action.index in group.impacts.indices) {
                                val updatedImpacts = group.impacts.toMutableList().apply {
                                    this[action.index] = this[action.index].copy(offset = action.offset)
                                }
                                group.copy(impacts = updatedImpacts)
                            } else group
                        }
                        current.copy(groups = updatedGroups)
                    }
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                _domainState.update { current ->
                    val activeIdx = _uiToggles.value.activeGroupIndex
                    when (_uiToggles.value.mode) {
                        AnalysisMode.SET_AIM_POINT -> {
                            val updatedGroups = current.groups.mapIndexed { idx, group ->
                                if (idx == activeIdx) group.copy(aimPoint = null) else group
                            }
                            val updatedCal = current.calibration.copy(aimPoint = null)
                            current.copy(
                                calibration = updatedCal,
                                groups = updatedGroups
                            )
                        }
                        AnalysisMode.MARK_IMPACTS -> {
                            val updatedGroups = current.groups.mapIndexed { idx, group ->
                                if (idx == activeIdx && group.impacts.isNotEmpty()) {
                                    group.copy(impacts = group.impacts.dropLast(1))
                                } else group
                            }
                            current.copy(groups = updatedGroups)
                        }
                        else -> current
                    }
                }
            }
            is TargetAnalysisUiAction.ClearAllImpacts -> {
                _domainState.update { current ->
                    val activeIdx = _uiToggles.value.activeGroupIndex
                    val updatedGroups = current.groups.mapIndexed { idx, group ->
                        if (idx == activeIdx) group.copy(impacts = emptyList()) else group
                    }
                    current.copy(groups = updatedGroups)
                }
            }
            is TargetAnalysisUiAction.ResetCalibration -> {
                _domainState.update { current ->
                    createResetDomainState(current.calibration).copy(
                        targetImageUri = current.targetImageUri,
                        imageRotationDegrees = current.imageRotationDegrees
                    )
                }
            }
            is TargetAnalysisUiAction.ToggleStatsCard -> {
                _uiToggles.update { it.copy(showStatsCard = !it.showStatsCard) }
            }
            is TargetAnalysisUiAction.ToggleTargetGrid -> {
                _uiToggles.update { it.copy(showTargetGrid = !it.showTargetGrid) }
            }
            is TargetAnalysisUiAction.ToggleGroupRow -> {
                _uiToggles.update { it.copy(showGroupRow = !it.showGroupRow) }
            }
            is TargetAnalysisUiAction.AddGroup -> {
                _domainState.update { current ->
                    if (current.groups.size < 5) {
                        val newIndex = current.groups.size
                        val newGroup = ShotGroup(
                            id = UUID.randomUUID().toString(),
                            name = generateGroupLabel(newIndex),
                            colorHex = GROUP_COLORS[newIndex % GROUP_COLORS.size],
                            aimPoint = null,
                            impacts = emptyList()
                        )
                        current.copy(groups = current.groups + newGroup)
                    } else current
                }
                _uiToggles.update { current ->
                    if (_domainState.value.groups.size <= 5) {
                        current.copy(activeGroupIndex = _domainState.value.groups.size - 1)
                    } else current
                }
            }
            is TargetAnalysisUiAction.SelectGroup -> {
                _uiToggles.update { current ->
                    val maxIdx = _domainState.value.groups.size - 1
                    if (action.index in 0..maxIdx) {
                        current.copy(activeGroupIndex = action.index)
                    } else current
                }
            }
            is TargetAnalysisUiAction.SetZoomScale -> {
                _uiToggles.update { it.copy(zoomScale = action.scale.coerceIn(0.5f, 5.0f)) }
            }
            is TargetAnalysisUiAction.StartScannerEdit -> {
                scannerManager.startScannerEdit(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight,
                    _domainState.value.targetImageUri
                )
                _domainState.update { current ->
                    createResetDomainState(current.calibration).copy(
                        targetImageUri = current.targetImageUri
                    )
                }
                _uiToggles.update { it.copy(zoomScale = 1.0f) }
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
                        _domainState.value.targetImageUri
                    )
                    result.fold(
                        onSuccess = { newUri ->
                            savedStateHandle[KEY_TARGET_IMAGE_URI] = newUri
                            _domainState.update { current ->
                                createResetDomainState(current.calibration).copy(
                                    targetImageUri = newUri,
                                    imageRotationDegrees = 0f
                                )
                            }
                            sendEvent(TargetAnalysisUiEvent.ShowSnackbar(com.eli.testai.R.string.msg_scanned_cropped))
                        },
                        onFailure = {
                            sendEvent(TargetAnalysisUiEvent.ShowSnackbar(com.eli.testai.R.string.err_scanner_crop_failed))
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

    private fun createResetDomainState(existingCalibration: TargetCalibration): TargetDomainState {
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
        return TargetDomainState(
            calibration = resetCal,
            groups = listOf(initialGroup)
        )
    }
}
