package com.eli.ballisticspec.feature.sniper.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import android.app.Activity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.ui.LocalKeepScreenOnEnabled
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.feature.sniper.ui.components.AtmosphericSensorSheet
import com.eli.ballisticspec.feature.sniper.ui.components.UnifiedPrsStageStrip
import com.eli.ballisticspec.feature.sniper.ui.components.DensityAltitudeDialog
import com.eli.ballisticspec.feature.sniper.ui.components.MirageWindGuideDialog
import com.eli.ballisticspec.feature.sniper.ui.components.MovingTargetSpeedDialogContent
import com.eli.ballisticspec.feature.sniper.ui.components.RangeInputBottomSheet
import com.eli.ballisticspec.feature.sniper.ui.components.ReticleChooserDialog
import com.eli.ballisticspec.feature.sniper.ui.components.SniperHudLandscapeLayout
import com.eli.ballisticspec.feature.sniper.ui.components.SniperHudPortraitLayout
import com.eli.ballisticspec.feature.sniper.ui.components.SniperHudTopAppBar
import com.eli.ballisticspec.feature.sniper.ui.components.SniperNightVisionColorScheme
import com.eli.ballisticspec.feature.sniper.ui.components.TacticalToolsBottomSheet
import com.eli.ballisticspec.feature.sniper.ui.components.TargetMillingDialog
import com.eli.ballisticspec.feature.sniper.ui.components.TrajectoryTruingDialog
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import com.eli.ballisticspec.feature.sniper.ui.components.WindSetupBottomSheet
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@Composable
fun SniperHudRoute(
    onNavigateBack: (() -> Unit)?,
    onOpenDrawer: (() -> Unit)? = null,
    isDrawerOpen: Boolean = false,
    onNightVisionChanged: (Boolean) -> Unit = {},
    pendingStageTargets: List<com.eli.ballisticspec.core.model.TargetEntry>? = null,
    pendingStageRequestId: Long = 0L,
    onPendingStageTargetsConsumed: (Long) -> Unit = {},
    viewModel: SniperViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(pendingStageRequestId) {
        if (pendingStageRequestId > 0L && pendingStageTargets != null) {
            viewModel.onAction(SniperUiAction.LoadMatchStageTargets(pendingStageTargets))
            onPendingStageTargetsConsumed(pendingStageRequestId)
        }
    }

    val view = LocalView.current

    LaunchedEffect(uiState.isNightVisionMode) {
        onNightVisionChanged(uiState.isNightVisionMode)
    }
    DisposableEffect(Unit) {
        onDispose { onNightVisionChanged(false) }
    }

    // Field Wakelock: Keep screen awake while sniper HUD is active; preserve flag when global keepScreenOn is active
    val globalKeepScreenOn = LocalKeepScreenOnEnabled.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, globalKeepScreenOn) {
        val window = context.findSniperHostActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (!globalKeepScreenOn) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    // Preserve light status & navigation bar icons over Night Vision dark backdrop
    DisposableEffect(uiState.isNightVisionMode) {
        if (!view.isInEditMode) {
            var unwrappedContext = view.context
            while (unwrappedContext is android.content.ContextWrapper) {
                if (unwrappedContext is Activity) break
                unwrappedContext = unwrappedContext.baseContext
            }
            val window = (unwrappedContext as? Activity)?.window
            if (window != null) {
                val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                val prevLightStatus = insetsController.isAppearanceLightStatusBars
                val prevLightNav = insetsController.isAppearanceLightNavigationBars
                if (uiState.isNightVisionMode) {
                    insetsController.isAppearanceLightStatusBars = false
                    insetsController.isAppearanceLightNavigationBars = false
                }
                onDispose {
                    insetsController.isAppearanceLightStatusBars = prevLightStatus
                    insetsController.isAppearanceLightNavigationBars = prevLightNav
                }
            } else {
                onDispose {}
            }
        } else {
            onDispose {}
        }
    }

    // Shot simulation TOF haptic cues
    LaunchedEffect(uiState.isSimulatingShotTof) {
        if (uiState.isSimulatingShotTof) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    // Stage timer zero warning haptic
    val isTimerAtZero = uiState.stageTimerSecondsRemaining == 0
    LaunchedEffect(isTimerAtZero) {
        if (isTimerAtZero) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    SniperHudScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        onOpenDrawer = onOpenDrawer,
        validateTrajectoryTruingUseCase = viewModel.validateTrajectoryTruingUseCase,
        isDrawerOpen = isDrawerOpen
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SniperHudScreen(
    uiState: SniperUiState,
    onAction: (SniperUiAction) -> Unit,
    onNavigateBack: (() -> Unit)?,
    onOpenDrawer: (() -> Unit)? = null,
    validateTrajectoryTruingUseCase: ValidateTrajectoryTruingUseCase? = null,
    modifier: Modifier = Modifier,
    isDrawerOpen: Boolean = false
) {
    var showAtmosphericSheet by rememberSaveable { mutableStateOf(false) }
    var showWezSheet by rememberSaveable { mutableStateOf(false) }
    var showTacticalToolsSheet by rememberSaveable { mutableStateOf(false) }
    var showReticleDialog by rememberSaveable { mutableStateOf(false) }
    var showRangeInputSheet by rememberSaveable { mutableStateOf(false) }
    var showWindSetupSheet by rememberSaveable { mutableStateOf(false) }
    val rangeCardDraft = com.eli.ballisticspec.feature.sniper.ui.components.rememberRangeCardDraft()

    val isMetric = uiState.isMetric
    val targetDistM = uiState.targetInput.distanceMeters
    val targetDistYardsValue = UnitConverterUtil.convertMetersToYards(targetDistM)
    // Existing Int props are transit values only; the card formats unsafe values from canonical metres.
    val targetDistYards = if (targetDistYardsValue.isFinite() &&
        targetDistYardsValue.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()
    ) targetDistYardsValue.roundToInt() else 0
    val targetDistDisplay = if (isMetric) {
        if (targetDistM.isFinite() && targetDistM.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
            targetDistM.roundToInt()
        } else 0
    } else targetDistYards
    val unitSymbol = if (isMetric) "m" else "yd"

    val anyModalOpen = isDrawerOpen ||
        showAtmosphericSheet ||
        showWezSheet ||
        showTacticalToolsSheet ||
        showReticleDialog ||
        showRangeInputSheet ||
        showWindSetupSheet ||
        uiState.showDensityAltitudeDialog ||
        uiState.showMovingTargetDialog ||
        uiState.showMillingDialog ||
        uiState.showMirageDialog ||
        uiState.showTruingDialog

    BackHandler(enabled = uiState.isViewerExpanded && !anyModalOpen) {
        onAction(SniperUiAction.ToggleViewerExpanded)
    }

    MaterialTheme(
        colorScheme = if (uiState.isNightVisionMode) SniperNightVisionColorScheme else MaterialTheme.colorScheme
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                SniperHudTopAppBar(
                    activeProfileTitle = uiState.activeProfile?.title ?: stringResource(R.string.sniper_default_profile),
                    isNightVisionMode = uiState.isNightVisionMode,
                    isSensorLocked = uiState.isSensorLocked,
                    onNavigateBack = onNavigateBack,
                    onOpenDrawer = onOpenDrawer,
                    onToggleNightVision = { onAction(SniperUiAction.ToggleNightVision) },
                    onOpenAtmosphereSheet = { showAtmosphericSheet = true },
                    onOpenTacticalToolsSheet = { showTacticalToolsSheet = true }
                )
            }
        ) { innerPadding ->
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
                val isLandscape = maxWidth > maxHeight && maxWidth >= 560.dp && fontScale < 1.5f
                val isConstrained = !isLandscape && (maxHeight < 840.dp || maxWidth < 420.dp)
                Column(modifier = Modifier.fillMaxSize()) {
                    if (uiState.isFetchingOnlineWeather || uiState.isCalculatingSolution) {
                        androidx.compose.material3.LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    when {
                        uiState.isFetchingOnlineWeather -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = stringResource(R.string.sniper_weather_querying),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        uiState.weatherErrorMessage != null -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CloudOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = uiState.weatherErrorMessage.asString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        TextButton(
                                            onClick = { onAction(SniperUiAction.FetchOnlineWeather) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_retry),
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        TextButton(
                                            onClick = { onAction(SniperUiAction.DismissWeatherError) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_dismiss),
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        uiState.isCalculatingSolution && uiState.staleSolution != null -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Text(
                                    text = stringResource(R.string.sniper_calculating_solution),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        uiState.displaySolution == null && !uiState.isViewerExpanded && uiState.selectedReticle != null -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.sniper_empty_solution_hint),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    // Unified Stage Strip: shows range card targets when present, otherwise PRS stage targets
                    if (!uiState.isViewerExpanded && !isLandscape) {
                        UnifiedPrsStageStrip(
                            uiState = uiState,
                            isMetric = isMetric,
                            onAction = onAction
                        )
                    }

                    if (isLandscape) {
                        SniperHudLandscapeLayout(
                            uiState = uiState,
                            isMetric = isMetric,
                            targetDistM = targetDistM,
                            targetDistDisplay = targetDistDisplay,
                            targetDistYards = targetDistYards,
                            unitSymbol = unitSymbol,
                            onAction = onAction,
                            onOpenRangeInputSheet = { showRangeInputSheet = true },
                            onOpenReticlePicker = { showReticleDialog = true },
                            onOpenWindSetupSheet = { showWindSetupSheet = true },
                            rangeCardDraft = rangeCardDraft
                        )
                    } else {
                        SniperHudPortraitLayout(
                            uiState = uiState,
                            isMetric = isMetric,
                            targetDistM = targetDistM,
                            targetDistDisplay = targetDistDisplay,
                            targetDistYards = targetDistYards,
                            unitSymbol = unitSymbol,
                            onAction = onAction,
                            onOpenRangeInputSheet = { showRangeInputSheet = true },
                            onOpenReticlePicker = { showReticleDialog = true },
                            onOpenWindSetupSheet = { showWindSetupSheet = true },
                            rangeCardDraft = rangeCardDraft,
                            isConstrained = isConstrained
                        )
                    }
                }
            }

            // Direct Keypad Range Input Bottom Sheet
            if (showRangeInputSheet) {
                RangeInputBottomSheet(
                    initialDistance = targetDistM,
                    isMetric = isMetric,
                    onDismiss = { showRangeInputSheet = false },
                    onConfirmDistance = { m ->
                        onAction(SniperUiAction.UpdateDistance(m))
                    }
                )
            }

            // Tactical Tools Bottom Sheet
            if (showTacticalToolsSheet) {
                TacticalToolsBottomSheet(
                    onDismiss = { showTacticalToolsSheet = false },
                    onOpenWez = {
                        showTacticalToolsSheet = false
                        showWezSheet = true
                    },
                    onOpenMilling = {
                        showTacticalToolsSheet = false
                        onAction(SniperUiAction.SetMillingDialogVisible(true))
                    },
                    onOpenTruing = {
                        showTacticalToolsSheet = false
                        onAction(SniperUiAction.SetTruingDialogVisible(true))
                    },
                    onOpenMirage = {
                        showTacticalToolsSheet = false
                        onAction(SniperUiAction.SetMirageDialogVisible(true))
                    },
                    onOpenReticlePicker = {
                        showTacticalToolsSheet = false
                        showReticleDialog = true
                    },
                    onOpenDaTool = {
                        showTacticalToolsSheet = false
                        onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
                    },
                    onOpenMovingTargetTool = {
                        showTacticalToolsSheet = false
                        onAction(SniperUiAction.SetMovingTargetDialogVisible(true))
                    },
                    reticleIlluminationMode = uiState.reticleIlluminationMode,
                    onCycleIllumination = {
                        val nextMode = when (uiState.reticleIlluminationMode) {
                            ReticleIlluminationMode.OFF -> ReticleIlluminationMode.RED
                            ReticleIlluminationMode.RED -> ReticleIlluminationMode.GREEN
                            ReticleIlluminationMode.GREEN -> ReticleIlluminationMode.OFF
                        }
                        onAction(SniperUiAction.CycleReticleIllumination(nextMode))
                    }
                )
            }

            // Scope Reticle Chooser Dialog
            if (showReticleDialog) {
                ReticleChooserDialog(
                    reticles = uiState.reticleDefinitions,
                    selectedReticleId = uiState.selectedReticle?.id,
                    onSelectReticle = { onAction(SniperUiAction.SelectReticle(it)) },
                    onDismissRequest = { showReticleDialog = false }
                )
            }

            // Density Altitude Tool Dialog
            if (uiState.showDensityAltitudeDialog) {
                DensityAltitudeDialog(
                    initialDaFeet = uiState.atmosphere.densityAltitudeFeet,
                    rejection = uiState.densityAltitudeRejection,
                    onDraftEdit = { onAction(SniperUiAction.EditDensityAltitudeDraft) },
                    initialTempCelsius = uiState.atmosphere.temperatureCelsius,
                    temperatureUnit = uiState.temperatureUnit,
                    altitudeUnit = uiState.altitudeUnit,
                    onDismiss = { onAction(SniperUiAction.SetDensityAltitudeDialogVisible(false)) },
                    onApply = { daMeters, tempCelsius ->
                        onAction(SniperUiAction.ApplyDensityAltitude(daMeters, tempCelsius))
                    }
                )
            }

            // Moving Target Speed Estimator Dialog
            if (uiState.showMovingTargetDialog) {
                MovingTargetSpeedDialogContent(
                    targetDistanceMeters = uiState.targetInput.distanceMeters,
                    isStopwatchRunning = uiState.isStopwatchRunning,
                    elapsedSeconds = uiState.stopwatchElapsedSeconds,
                    subtensionValue = uiState.stopwatchSubtensionValue,
                    estimatedSpeedMps = uiState.estimatedTargetSpeedMps,
                    angularUnit = uiState.selectedReticle?.unit,
                    isMetric = isMetric,
                    onToggleStopwatch = { onAction(SniperUiAction.ToggleStopwatch) },
                    onResetStopwatch = { onAction(SniperUiAction.ResetStopwatch) },
                    onSubtensionChanged = { onAction(SniperUiAction.UpdateStopwatchSubtension(it)) },
                    onApplySpeed = { onAction(SniperUiAction.ApplyEstimatedSpeedToTarget) },
                    onDismiss = { onAction(SniperUiAction.SetMovingTargetDialogVisible(false)) }
                )
            }

            // Atmospheric Bottom Sheet
            if (showAtmosphericSheet) {
                AtmosphericSensorSheet(
                    atmosphere = uiState.atmosphere,
                    temperatureUnit = uiState.temperatureUnit,
                    pressureUnit = uiState.pressureUnit,
                    altitudeUnit = uiState.altitudeUnit,
                    targetInput = uiState.targetInput,
                    isSensorLocked = uiState.isSensorLocked,
                    isBarometerAvailable = uiState.isBarometerAvailable,
                    isFetchingOnlineWeather = uiState.isFetchingOnlineWeather,
                    weatherErrorMessage = uiState.weatherErrorMessage,
                    scopeMagnification = uiState.scopeMagnification,
                    onDismiss = { showAtmosphericSheet = false },
                    onToggleSensorLock = { onAction(SniperUiAction.ToggleSensorLock(it)) },
                    onFetchOnlineWeather = { onAction(SniperUiAction.FetchOnlineWeather) },
                    onPressureChanged = { onAction(SniperUiAction.UpdateManualPressure(it)) },
                    onTemperatureChanged = { onAction(SniperUiAction.UpdateManualTemperature(it)) },
                    onHumidityChanged = { onAction(SniperUiAction.UpdateManualHumidity(it)) },
                    onInclineChanged = { onAction(SniperUiAction.UpdateLookAngle(it)) },
                    onCantChanged = { onAction(SniperUiAction.UpdateCantAngle(it)) },
                    onAzimuthChanged = { onAction(SniperUiAction.UpdateAzimuthHeading(it)) },
                    onMovingTargetSpeedChanged = {
                        onAction(SniperUiAction.UpdateMovingTarget(speedMps = it, headingDegrees = uiState.targetInput.targetHeadingDegrees))
                    },
                    onMagnificationChanged = { onAction(SniperUiAction.UpdateScopeMagnification(it)) },
                    pressureProvenance = uiState.pressureProvenance,
                    temperatureProvenance = uiState.temperatureProvenance,
                    humidityProvenance = uiState.humidityProvenance,
                    onOpenDaTool = {
                        showAtmosphericSheet = false
                        onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
                    }
                )
            }

            // WEZ Monte Carlo Simulation Sheet
            if (showWezSheet) {
                WezSimulationSheet(
                    simulationResult = uiState.wezSimulationResult,
                    onRunSimulation = { dims, uncertainties ->
                        onAction(SniperUiAction.RunWezSimulation(dims, uncertainties))
                    },
                    onDismiss = { showWezSheet = false }
                )
            }

            // Optical Reticle Milling Calculator Dialog
            if (uiState.showMillingDialog) {
                TargetMillingDialog(
                    onDismissRequest = { onAction(SniperUiAction.SetMillingDialogVisible(false)) },
                    onApplyRange = { onAction(SniperUiAction.UpdateDistance(it)) },
                    isMetricPreferred = isMetric
                )
            }

            // Mirage Wind Assistant Guide Dialog
            if (uiState.showMirageDialog) {
                MirageWindGuideDialog(
                    onDismissRequest = { onAction(SniperUiAction.SetMirageDialogVisible(false)) },
                    onSelectWindSpeedMps = { onAction(SniperUiAction.UpdateWindSpeed(averageMps = it, gustMps = it * 1.4f)) }
                )
            }

            // Trajectory Truing Dialog
            if (uiState.showTruingDialog && uiState.activeProfile != null && validateTrajectoryTruingUseCase != null) {
                TrajectoryTruingDialog(
                    profile = uiState.activeProfile,
                    currentDistanceMeters = uiState.targetInput.distanceMeters,
                    turretIncrement = (uiState.displaySolution ?: uiState.solution)?.turretIncrement ?: TurretIncrement.MIL_TENTH,
                    validateTruingUseCase = validateTrajectoryTruingUseCase,
                    onDismissRequest = { onAction(SniperUiAction.SetTruingDialogVisible(false)) },
                    onApplyTruedVelocity = { fps, save -> onAction(SniperUiAction.ApplyTruedVelocity(fps, save)) },
                    onApplyTruedBc = { bc, save -> onAction(SniperUiAction.ApplyTruedBc(bc, save)) }
                )
            }

            // Tactical Wind Setup Bottom Sheet
            if (showWindSetupSheet) {
                WindSetupBottomSheet(
                    windBracket = uiState.windBracket,
                    windSpeedUnit = uiState.windSpeedUnit,
                    windReferenceMode = uiState.windReferenceMode,
                    isWindDirectionLocked = uiState.isWindDirectionLocked,
                    aerodynamicJumpMil = uiState.aerodynamicJumpMil,
                    onWindDirectionChanged = { onAction(SniperUiAction.UpdateWindDirection(it)) },
                    onWindSpeedChanged = { avg, gust ->
                        onAction(SniperUiAction.UpdateWindSpeed(averageMps = avg, gustMps = gust))
                    },
                    onToggleReferenceMode = {
                        val next = if (uiState.windReferenceMode == WindReferenceMode.DIRECTION_OF_FIRE) {
                            WindReferenceMode.COMPASS_NORTH
                        } else {
                            WindReferenceMode.DIRECTION_OF_FIRE
                        }
                        onAction(SniperUiAction.SetWindReferenceMode(next))
                    },
                    onToggleWindLock = { onAction(SniperUiAction.SetWindDirectionLocked(it)) },
                    onOpenMirageGuide = { onAction(SniperUiAction.SetMirageDialogVisible(true)) },
                    onDismiss = { showWindSetupSheet = false }
                )
            }
        }
    }
}

private tailrec fun android.content.Context.findSniperHostActivity(): Activity? = when (this) {
    is Activity -> this
    is android.content.ContextWrapper -> baseContext.findSniperHostActivity()
    else -> null
}
