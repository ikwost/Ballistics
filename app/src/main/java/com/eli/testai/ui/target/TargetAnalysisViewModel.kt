package com.eli.testai.ui.target

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.BulletImpact
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TargetMetadata
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.getOrNull
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.scanner.TargetScannerState
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

private data class CalculationInput(
    val groups: List<ShotGroup>,
    val calibration: TargetCalibration
)

internal data class TargetAnalysisDataState(
    val mode: AnalysisMode = AnalysisMode.CALIBRATE_SCALE,
    val targetImageUri: String? = null,
    val imageRotationDegrees: Float = 0f,
    val activeGroupIndex: Int = 0,
    val showStatsCard: Boolean = true,
    val showTargetGrid: Boolean = false,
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
    private val rotateTargetImageUseCase: RotateTargetImageUseCase,
    private val repository: TargetRepository,
    private val scannerManager: TargetScannerManager,
    private val userSettingsRepository: com.eli.testai.data.repository.UserSettingsRepository
) : ViewModel() {

    val hasSavedProfiles: StateFlow<Boolean> = repository.getShootingProfiles()
        .map { it.isNotEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val activeProfile: StateFlow<ShootingProfile?> = repository.activeProfile

    private val _dataState = MutableStateFlow(TargetAnalysisDataState())

    init {
        viewModelScope.launch {
            repository.activeProfile.collect { profile ->
                if (profile != null) {
                    applyProfileToState(profile)
                }
            }
        }
        viewModelScope.launch {
            if (repository.activeProfile.value == null) {
                val profiles = repository.getShootingProfiles().firstOrNull()
                val firstProfile = profiles?.firstOrNull()
                if (firstProfile != null && repository.activeProfile.value == null) {
                    repository.setActiveShootingProfile(firstProfile)
                }
            }
        }
    }

    private fun applyProfileToState(profile: ShootingProfile) {
        val matchedCaliber = CaliberPreset.entries.find { it.displayName == profile.caliberName }
            ?: CaliberPreset.default()
        val matchedTurret = TurretIncrement.entries.find { it.name == profile.turretIncrementName }
            ?: TurretIncrement.MOA_QUARTER
        val matchedUnit = MeasurementUnit.entries.find { it.name == profile.unitSymbol }
            ?: MeasurementUnit.INCHES

        _dataState.update { current ->
            val updatedCalibration = current.calibration.copy(
                distanceValue = profile.distanceYards,
                caliber = matchedCaliber,
                turretIncrement = matchedTurret,
                unit = matchedUnit,
                metadata = TargetMetadata(
                    rifleName = profile.title,
                    bulletGrain = profile.bulletGrain,
                    velocityFps = profile.velocityFps
                )
            )
            current.copy(calibration = updatedCalibration)
        }
    }

    private val calculationInputsFlow = _dataState
        .map { CalculationInput(it.groups, it.calibration) }
        .distinctUntilChanged()

    private val calculatedGroupsFlow = calculationInputsFlow.map { input ->
        input.groups.map { group ->
            val res = calculateShotGroupUseCase(
                impacts = group.impacts,
                calibration = input.calibration,
                aimPoint = group.aimPoint
            )
            group.copy(result = res.getOrNull())
        }
    }

    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        _dataState,
        calculatedGroupsFlow,
        scannerManager.scannerState,
        userSettingsRepository.userSettings
    ) { state: TargetAnalysisDataState, calculatedGroups: List<ShotGroup>, scannerState: TargetScannerState, userSettings: com.eli.testai.domain.model.UserSettings ->
        val validGroupIndex = state.activeGroupIndex.coerceIn(
            0,
            (calculatedGroups.size - 1).coerceAtLeast(0)
        )

        TargetAnalysisUiState.Success(
            mode = state.mode,
            targetImageUri = state.targetImageUri,
            imageRotationDegrees = state.imageRotationDegrees,
            calibration = state.calibration,
            groups = calculatedGroups,
            activeGroupIndex = validGroupIndex,
            showStatsCard = state.showStatsCard,
            showTargetGrid = state.showTargetGrid,
            zoomScale = state.zoomScale,
            showGroupRow = state.showGroupRow,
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
                _dataState.update { current ->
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
                if (!scannerManager.scannerState.value.isScannerMode) {
                    _dataState.update { current ->
                        val newCal = current.calibration.copy(referenceP1 = action.offset)
                        current.copy(calibration = newCal)
                    }
                }
            }
            is TargetAnalysisUiAction.SetReferenceP2 -> {
                if (!scannerManager.scannerState.value.isScannerMode) {
                    _dataState.update { current ->
                        val newCal = current.calibration.copy(referenceP2 = action.offset)
                        current.copy(calibration = newCal)
                    }
                }
            }
            is TargetAnalysisUiAction.UpdateReferenceLength -> {
                val newLength = action.length.coerceIn(0.01f, 500f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(referenceLength = newLength)
                    current.copy(calibration = newCal)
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
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateRiserHeight -> {
                val validHeight = action.heightInches.coerceAtLeast(0.0f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(riserHeightInches = validHeight)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectUnit -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(unit = action.unit)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(turretIncrement = action.increment)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateDistance -> {
                val newDist = action.yards.coerceAtLeast(1.0f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(distanceValue = newDist)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateZeroDistance -> {
                val newZeroDist = action.yards.coerceAtLeast(1.0f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(zeroDistanceValue = newZeroDist)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.UpdateSightHeight -> {
                val newHeight = action.heightInches.coerceAtLeast(0.1f)
                _dataState.update { current ->
                    val newCal = current.calibration.copy(
                        riserHeightInches = (newHeight - current.calibration.gunType.baseSightHeightInches).coerceAtLeast(0.0f)
                    )
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectDistanceUnit -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(distanceUnit = action.unit)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                _dataState.update { current ->
                    val newCal = current.calibration.copy(caliber = action.caliber)
                    current.copy(calibration = newCal)
                }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                if (!scannerManager.scannerState.value.isScannerMode) {
                    _dataState.update { current ->
                        val updatedGroups = current.groups.mapIndexed { idx, group ->
                            if (idx == current.activeGroupIndex) group.copy(aimPoint = action.offset) else group
                        }
                        current.copy(groups = updatedGroups)
                    }
                }
            }
            is TargetAnalysisUiAction.AddImpact -> {
                if (!scannerManager.scannerState.value.isScannerMode) {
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
                        current.copy(groups = updatedGroups)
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
                    current.copy(groups = updatedGroups)
                }
            }
            is TargetAnalysisUiAction.UndoImpact -> {
                _dataState.update { current ->
                    when (current.mode) {
                        AnalysisMode.SET_AIM_POINT -> {
                            val updatedGroups = current.groups.mapIndexed { idx, group ->
                                if (idx == current.activeGroupIndex) group.copy(aimPoint = null) else group
                            }
                            val updatedCal = current.calibration.copy(aimPoint = null)
                            current.copy(
                                calibration = updatedCal,
                                groups = updatedGroups
                            )
                        }
                        AnalysisMode.MARK_IMPACTS -> {
                            val updatedGroups = current.groups.mapIndexed { idx, group ->
                                if (idx == current.activeGroupIndex && group.impacts.isNotEmpty()) {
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
                _dataState.update { current ->
                    val updatedGroups = current.groups.mapIndexed { idx, group ->
                        if (idx == current.activeGroupIndex) group.copy(impacts = emptyList()) else group
                    }
                    current.copy(groups = updatedGroups)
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
