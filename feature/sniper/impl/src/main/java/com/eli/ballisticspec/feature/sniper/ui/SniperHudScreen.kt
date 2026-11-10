package com.eli.ballisticspec.feature.sniper.ui

import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import android.app.Activity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.model.ReticleIlluminationMode
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.feature.sniper.ui.components.AtmosphericSensorSheet
import com.eli.ballisticspec.feature.sniper.ui.components.CompactPrsStageStrip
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
    onNavigateBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    viewModel: SniperViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val view = LocalView.current

    // Field Wakelock: Keep screen awake while sniper HUD is active
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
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
        validateTrajectoryTruingUseCase = viewModel.validateTrajectoryTruingUseCase
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SniperHudScreen(
    uiState: SniperUiState,
    onAction: (SniperUiAction) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    validateTrajectoryTruingUseCase: ValidateTrajectoryTruingUseCase? = null,
    modifier: Modifier = Modifier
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

    val view = LocalView.current
    DisposableEffect(uiState.isNightVisionMode) {
        if (!view.isInEditMode) {
            var context = view.context
            while (context is android.content.ContextWrapper) {
                if (context is Activity) break
                context = context.baseContext
            }
            val window = (context as? Activity)?.window
            if (window != null) {
                val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                val prevLightStatus = insetsController.isAppearanceLightStatusBars
                if (uiState.isNightVisionMode) {
                    insetsController.isAppearanceLightStatusBars = true
                }
                onDispose {
                    insetsController.isAppearanceLightStatusBars = prevLightStatus
                }
            } else {
                onDispose {}
            }
        } else {
            onDispose {}
        }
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                    ) {
                        if (uiState.isCalculatingSolution && uiState.staleSolution == null && uiState.solution == null) {
                            androidx.compose.material3.LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    // Compact PRS Stage Strip: uncomposes when stageTargets.isEmpty() or in landscape to maximize vertical reticle space
                    if (!uiState.isViewerExpanded && !isLandscape) CompactPrsStageStrip(
                        stageTargets = uiState.stageTargets,
                        activeStageTargetId = uiState.activeStageTargetId,
                        stageTimerSecondsRemaining = uiState.stageTimerSecondsRemaining,
                        isStageTimerRunning = uiState.isStageTimerRunning,
                        onSelectStageTarget = { onAction(SniperUiAction.SelectStageTarget(it)) },
                        onToggleStageTimer = { onAction(SniperUiAction.ToggleStageTimer) },
                        onResetStageTimer = { onAction(SniperUiAction.ResetStageTimer) }
                    )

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
                    onSimulateShot = {
                        onAction(SniperUiAction.TriggerShotSimulation)
                    },
                    onOpenDaTool = {
                        showTacticalToolsSheet = false
                        onAction(SniperUiAction.SetDensityAltitudeDialogVisible(true))
                    },
                    onOpenMovingTargetTool = {
                        showTacticalToolsSheet = false
                        onAction(SniperUiAction.SetMovingTargetDialogVisible(true))
                    },
                    isSimulatingShot = uiState.isSimulatingShotTof,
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
