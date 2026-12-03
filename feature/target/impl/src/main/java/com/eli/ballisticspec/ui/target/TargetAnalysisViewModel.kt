package com.eli.ballisticspec.ui.target

import android.os.Looper
import kotlin.coroutines.EmptyCoroutineContext
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.UiMessageManager
import com.eli.ballisticspec.core.ui.UserMessage
import com.eli.ballisticspec.domain.di.DefaultDispatcher
import com.eli.ballisticspec.domain.usecase.ModeTransitionValidationResult
import com.eli.ballisticspec.domain.mapper.withDisplayUnits
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasStyling
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactoryKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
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

private data class ScannerMessagesSnapshot(
    val scannerState: TargetScannerState,
    val messages: ImmutableList<UserMessage>,
    val hasSavedProfiles: Boolean
)

@AssistedInject
class TargetAnalysisViewModel(
    private val useCases: TargetUseCases,
    private val scannerManager: TargetScannerManager,
    @Assisted private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(TargetAnalysisViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): TargetAnalysisViewModel =
            create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): TargetAnalysisViewModel
    }

    private val transientStateManager = TargetTransientStateManager(savedStateHandle)
    private val imageOwnership = TargetImageOperationOwnership()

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

private val messageManager = UiMessageManager()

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

    private val scannerMessagesAndProfilesFlow: Flow<ScannerMessagesSnapshot> = combine(
        scannerManager.scannerState,
        messageManager.messages,
        hasSavedProfilesFlow
    ) { scanner, messages, hasProfiles ->
        ScannerMessagesSnapshot(
            scannerState = scanner,
            messages = messages,
            hasSavedProfiles = hasProfiles
        )
    }

    val uiState: StateFlow<TargetAnalysisUiState> = combine(
        domainStateHolder.domainCalculationsFlow,
        useCases.observeUserSettings(),
        transientStateManager.uiToggles,
        scannerMessagesAndProfilesFlow
    ) { domainMath, userSettings, toggles, snapshot ->
        val calculatedGroups = domainMath.groups
        val validGroupIndex = toggles.activeGroupIndex.coerceIn(
            0, (calculatedGroups.size - 1).coerceAtLeast(0)
        )

        val styling = TargetCanvasStyling(
            calibrationDotStyle = userSettings.calibrationDotStyle,
            calibrationDotColorHex = userSettings.calibrationDotColor.hex,
            aimDotStyle = userSettings.aimDotStyle,
            aimDotColorHex = userSettings.aimDotColor.hex,
            shotDotStyle = userSettings.shotDotStyle,
            shotDotColorHex = userSettings.shotDotColor.hex,
            moaDotStyle = userSettings.moaDotStyle,
            moaDotColorHex = userSettings.moaDotColor.hex,
            showImpactNumbersOnCanvas = userSettings.showImpactNumbersOnCanvas,
            hapticFeedbackEnabled = userSettings.hapticFeedbackEnabled,
            autoMagnifierEnabled = userSettings.autoMagnifierEnabled
        )

        TargetAnalysisUiState.Success(
            mode = toggles.mode,
            targetImageUri = domainMath.targetImageUri,
            imageRotationDegrees = domainMath.imageRotationDegrees,
            aspectRatio = domainMath.aspectRatio,
            calibration = domainMath.calibration,
            groups = calculatedGroups,
            activeGroupIndex = validGroupIndex,
            showStatsCard = toggles.showStatsCard,
            showTargetGrid = toggles.showTargetGrid,
            showGroupRow = toggles.showGroupRow,
            isScannerMode = snapshot.scannerState.isScannerMode,
            scannerQuad = snapshot.scannerState.scannerQuad,
            isMagicColorEnabled = snapshot.scannerState.isMagicColorEnabled,
            originalTargetImageUri = snapshot.scannerState.originalTargetImageUri,
            isScannerProcessing = snapshot.scannerState.isScannerProcessing,
            styling = styling,
            hasSavedProfiles = snapshot.hasSavedProfiles,
            activeProfile = domainMath.activeProfile,
            userMessages = snapshot.messages,
            visibleTopBarActions = userSettings.visibleTopBarActions.toImmutableList(),
            hideInlineMetricButtons = userSettings.hideInlineMetricButtons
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
            try {
                val active = useCases.observeActiveProfile().firstOrNull()
                if (active == null) {
                    val firstProfile = useCases.getShootingProfiles().firstOrNull()?.firstOrNull()
                    if (firstProfile != null) {
                        if (useCases.selectActiveProfile(firstProfile) is Result.Error) {
                            messageManager.showMessage(AppSnackbar.Favorites.FailedToLoadProfiles)
                        }
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messageManager.showMessage(AppSnackbar.Favorites.FailedToLoadProfiles)
            }
        }
    }

    private fun synchronizeUnits(
        operation: suspend () -> Result<Unit, com.eli.ballisticspec.core.model.UnitSynchronizationError>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                when (operation()) {
                    is Result.Success -> onSuccess()
                    is Result.Error -> messageManager.showMessage(AppSnackbar.Settings.SaveFailed)
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messageManager.showMessage(AppSnackbar.Settings.SaveFailed)
            }
        }
    }

    private fun handleCanvasTap(point: PointF) {
        if (scannerManager.scannerState.value.isScannerMode) return

        val currentDomain = domainStateHolder.domainState.value
        if (currentDomain.targetImageUri == null) {
            messageManager.showMessage(AppSnackbar.Target.SelectPhotoFirst)
            return
        }

        val currentToggles = transientStateManager.uiToggles.value
        val activeIdx = currentToggles.activeGroupIndex

        when (currentToggles.mode) {
            AnalysisMode.CALIBRATE_SCALE -> {
                updateCalibration { current ->
                    useCases.placeCalibrationPoint(current, point, currentDomain.aspectRatio)
                }
            }
            AnalysisMode.SET_AIM_POINT -> {
                domainStateHolder.setAimPoint(activeIdx, point)
                useCases.updateActiveCalibration { it.copy(aimPoint = point) }
            }
            AnalysisMode.MARK_IMPACTS -> {
                domainStateHolder.addImpact(activeIdx, point)
            }
        }
    }

    fun onAction(action: TargetAnalysisUiAction) {
        // A real Android MainLooper takes precedence over injected coroutine dispatchers.
        val mainLooper = try { Looper.getMainLooper() } catch (_: RuntimeException) { null }
        val onMain = if (mainLooper != null) Looper.myLooper() === mainLooper
            else !Dispatchers.Main.immediate.isDispatchNeeded(EmptyCoroutineContext)
        if (onMain) handleAction(action)
        else viewModelScope.launch(Dispatchers.Main.immediate) { handleAction(action) }
    }

    private fun handleAction(action: TargetAnalysisUiAction) {
        when (action) {
            is RegisterTargetImageLease -> imageOwnership.register(action.lease)
            is ReleaseTargetImageLease -> imageOwnership.release(action.lease, action.changingConfigurations)
            is ReadyTargetImageBinding -> imageOwnership.ready(action.lease)
            is SetTargetImagePending -> imageOwnership.pending(action.lease, action.contract, action.request)
            is SubmitTargetImageResult -> imageOwnership.result(action.lease, action.contract, action.payload)
            is SubmitTargetImageSdk -> imageOwnership.submit(action.registrationId, action.authorization, action.payload)
            is BeginTargetImageAcquisition -> imageOwnership.begin(action.lease)?.let(action.receive)
            is RunAuthorizedTargetImageEffect -> imageOwnership.accept(action.authorization, action.effect)
            is SelectAuthorizedTargetImage -> imageOwnership.accept(action.authorization) {
                domainStateHolder.setTargetImageUri(action.uri)
                transientStateManager.setTargetImageUri(action.uri)
                scannerManager.discardScannerState()
                if (action.resetCalibration) resetCalibration()
            }
            is PromoteAuthorizedTargetImageCopy -> imageOwnership.promote(action.authorization, action.binding) {
                domainStateHolder.promoteTargetImageCopy(action.uri)
                transientStateManager.setTargetImageUri(action.uri)
            }
            is TargetAnalysisUiAction.CanvasTap -> handleCanvasTap(action.point)
            is TargetAnalysisUiAction.ImageLoadFailed -> messageManager.showMessage(AppSnackbar.Target.DynamicImageLoadFailed(action.message))
            is TargetAnalysisUiAction.MessageConsumed -> {
                messageManager.onMessageConsumed(action.messageId)
            }
            is TargetAnalysisUiAction.SetMode -> {
                val currentDomain = domainStateHolder.domainState.value
                val currentToggles = transientStateManager.uiToggles.value
                val activeGroup = currentDomain.groups.getOrNull(currentToggles.activeGroupIndex)
                val validation = useCases.validateAnalysisModeTransition(
                    targetMode = action.mode,
                    targetImageUri = currentDomain.targetImageUri,
                    calibration = currentDomain.calibration,
                    activeGroup = activeGroup
                )
                when (validation) {
                    is ModeTransitionValidationResult.Valid -> {
                        transientStateManager.setMode(action.mode)
                    }
                    is ModeTransitionValidationResult.RequiresScaleCalibration -> {
                        messageManager.showMessage(AppSnackbar.Target.CalibrateScaleFirst)
                    }
                    is ModeTransitionValidationResult.RequiresAimPoint -> {
                        messageManager.showMessage(AppSnackbar.Target.SetAimPointFirst)
                    }
                }
            }

            is TargetAnalysisUiAction.SetTargetImageUri -> {
                imageOwnership.revoke()
                domainStateHolder.setTargetImageUri(action.uriString)
                transientStateManager.setTargetImageUri(action.uriString)
                scannerManager.discardScannerState()
            }
            is TargetAnalysisUiAction.SetImageAspectRatio -> {
                domainStateHolder.setImageAspectRatio(action.aspectRatio)
            }
            is TargetAnalysisUiAction.ImportImage -> {
                val authorization = imageOwnership.begin()!!
                viewModelScope.launch {
                    val result = useCases.importTargetImage(action.uriString)
                    imageOwnership.accept(authorization) {
                    when (result) {
                        is Result.Success -> {
                            domainStateHolder.setTargetImageUri(result.data)
                            transientStateManager.setTargetImageUri(result.data)
                            scannerManager.discardScannerState()
                        }
                        is Result.Error -> {
                            messageManager.showMessage(AppSnackbar.Target.ImageLoadFailed)
                        }
                    }
                    }
                }
            }
            is TargetAnalysisUiAction.ClearTargetImage -> {
                imageOwnership.revoke()
                domainStateHolder.clearTargetImageUri()
                transientStateManager.clearTargetImageUri()
                scannerManager.discardScannerState()
            }
            is TargetAnalysisUiAction.RotateTargetImage -> {
                val updatedCal = domainStateHolder.rotateTargetImage(action.canvasWidth, action.canvasHeight)
                useCases.updateActiveCalibration(updatedCal)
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
                synchronizeUnits({ useCases.changeTargetMeasurementUnit(action.unit) }) {
                    domainStateHolder.updateCalibration { current ->
                        current.withDisplayUnits(
                            action.unit, current.distanceUnit, current.velocityUnit
                        )
                    }
                }
            }
            is TargetAnalysisUiAction.SelectTurretIncrement -> {
                synchronizeUnits({ useCases.changeTargetTurretIncrement(action.increment) }) {
                    updateCalibration { current ->
                        current.copy(turretIncrement = action.increment)
                    }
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
                synchronizeUnits({ useCases.changeTargetDistanceUnit(action.unit) }) {
                    domainStateHolder.updateCalibration { current ->
                        current.withDisplayUnits(
                            current.unit, action.unit, current.velocityUnit
                        )
                    }
                }
            }
            is TargetAnalysisUiAction.SelectCaliber -> {
                updateCalibration { it.copy(caliber = action.caliber) }
            }
            is TargetAnalysisUiAction.SetAimPoint -> {
                if (isValidPoint(action.point) && !scannerManager.scannerState.value.isScannerMode) {
                    val activeIdx = transientStateManager.uiToggles.value.activeGroupIndex
                    domainStateHolder.setAimPoint(activeIdx, action.point)
                    useCases.updateActiveCalibration { it.copy(aimPoint = action.point) }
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
                val mode = transientStateManager.uiToggles.value.mode
                domainStateHolder.undoLastImpact(activeIdx, mode)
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
            is TargetAnalysisUiAction.StartScannerEdit -> {
                imageOwnership.revoke()
                scannerManager.startScannerEdit(
                    action.canvasWidth,
                    action.canvasHeight,
                    action.bitmapWidth,
                    action.bitmapHeight,
                    domainStateHolder.domainState.value.targetImageUri
                )
                resetCalibration()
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
                val currentRotation = domainStateHolder.domainState.value.imageRotationDegrees

                if (quad != null && sourceUri != null) {
                    val authorization = imageOwnership.begin()!!
                    scannerManager.setProcessing(true)
                    viewModelScope.launch {
                        val result = useCases.cropTargetDocument(
                            sourceImageUri = sourceUri,
                            quad = quad,
                            canvasWidth = action.canvasWidth,
                            canvasHeight = action.canvasHeight,
                            imageRotationDegrees = currentRotation,
                            applyMagicColor = magicColor
                        )
                        imageOwnership.accept(authorization) {
                        when (result) {
                            is Result.Success -> {
                                transientStateManager.setTargetImageUri(result.data)
                                domainStateHolder.setTargetImageUri(result.data)
                                scannerManager.onScanSuccess(result.data)
                                messageManager.showMessage(AppSnackbar.Target.ScannedSuccessfully)
                            }
                            is Result.Error -> {
                                scannerManager.setProcessing(false)
                                messageManager.showMessage(AppSnackbar.Target.ScannerCropFailed)
                            }
                        }
                        }
                    }
                }
            }
            is TargetAnalysisUiAction.DiscardScanner -> {
                imageOwnership.revoke()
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
                            messageManager.showMessage(AppSnackbar.Target.SessionSaved)
                        }
                        is Result.Error -> {
                            messageManager.showMessage(AppSnackbar.Target.SessionSaveFailed)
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
