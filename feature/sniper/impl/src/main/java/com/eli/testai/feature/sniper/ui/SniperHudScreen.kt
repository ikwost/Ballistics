package com.eli.testai.feature.sniper.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.core.model.ReticleDefinition
import com.eli.testai.core.model.ReticleIlluminationMode
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.domain.usecase.ValidateTrajectoryTruingUseCase
import com.eli.testai.domain.util.UnitConverterUtil
import com.eli.testai.feature.sniper.ui.components.AtmosphericSensorSheet
import com.eli.testai.feature.sniper.ui.components.MirageWindGuideDialog
import com.eli.testai.feature.sniper.ui.components.MultiTargetRangeCardView
import com.eli.testai.feature.sniper.ui.components.ReticleCanvasView
import com.eli.testai.feature.sniper.ui.components.SniperElevationWindCard
import com.eli.testai.feature.sniper.ui.components.SniperLargeTurretDialView
import com.eli.testai.feature.sniper.ui.components.TargetMillingDialog
import com.eli.testai.feature.sniper.ui.components.TrajectoryTruingDialog
import com.eli.testai.feature.sniper.ui.components.TransonicWarningBanner
import com.eli.testai.feature.sniper.ui.components.WezSimulationSheet
import com.eli.testai.feature.sniper.ui.components.WindRoseDial
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@Composable
fun SniperHudRoute(
    onNavigateBack: () -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
    viewModel: SniperViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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
    var showAtmosphericSheet by remember { mutableStateOf(false) }
    var showWezSheet by remember { mutableStateOf(false) }
    var showTacticalToolsSheet by remember { mutableStateOf(false) }
    var showReticleDialog by remember { mutableStateOf(false) }
    var showDistanceDialog by remember { mutableStateOf(false) }

    val isMetric = uiState.isMetric
    val targetDistM = uiState.targetInput.distanceMeters
    val targetDistYards = UnitConverterUtil.convertMetersToYards(targetDistM).roundToInt()
    val targetDistDisplay = if (isMetric) targetDistM.roundToInt() else targetDistYards
    val unitSymbol = if (isMetric) "m" else "yd"

    val view = LocalView.current

    // Field Wakelock: Keep screen awake while sniper HUD is active
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Shot simulation TOF haptic cues
    LaunchedEffect(uiState.isSimulatingShotTof) {
        if (uiState.isSimulatingShotTof) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    // Stage timer zero warning haptic
    LaunchedEffect(uiState.stageTimerSecondsRemaining) {
        if (uiState.stageTimerSecondsRemaining == 0) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
    }

    // High-Contrast Monochromatic Night Vision Color Scheme (Zero blue/green bleed)
    val nightVisionColorScheme = darkColorScheme(
        primary = Color(0xFFFF1744),
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF3E000C),
        onPrimaryContainer = Color(0xFFFFCDD2),
        secondary = Color(0xFFFF5252),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF4A000F),
        onSecondaryContainer = Color(0xFFFFCDD2),
        tertiary = Color(0xFFFF1744),
        onTertiary = Color.Black,
        tertiaryContainer = Color(0xFF3E000C),
        onTertiaryContainer = Color(0xFFFFCDD2),
        surface = Color(0xFF0A0002),
        onSurface = Color(0xFFFF8A80),
        surfaceVariant = Color(0xFF1F0008),
        onSurfaceVariant = Color(0xFFFFB4AB),
        surfaceContainer = Color(0xFF140005),
        surfaceContainerHigh = Color(0xFF200008),
        surfaceContainerHighest = Color(0xFF2B000C),
        surfaceContainerLow = Color(0xFF0F0004),
        surfaceContainerLowest = Color.Black,
        outline = Color(0xFFB71C1C),
        outlineVariant = Color(0xFF5C000B),
        error = Color(0xFFFF1744),
        onError = Color.Black,
        background = Color.Black,
        onBackground = Color(0xFFFF8A80)
    )

    MaterialTheme(
        colorScheme = if (uiState.isNightVisionMode) nightVisionColorScheme else MaterialTheme.colorScheme
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Sniper Tactical HUD",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val profileTitle = uiState.activeProfile?.title ?: "Default .308 Win"
                            Text(
                                text = profileTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    navigationIcon = {
                        if (onOpenDrawer != null) {
                            IconButton(onClick = onOpenDrawer) {
                                Icon(imageVector = Icons.Default.Menu, contentDescription = "Navigation Menu")
                            }
                        } else {
                            IconButton(onClick = onNavigateBack) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        // 1. Night Vision Mode 1-Tap Toggle
                        IconButton(onClick = { onAction(SniperUiAction.ToggleNightVision) }) {
                            Icon(
                                imageVector = if (uiState.isNightVisionMode) Icons.Default.NightsStay else Icons.Default.LightMode,
                                contentDescription = "Toggle Night Vision Mode",
                                tint = if (uiState.isNightVisionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        // 2. Atmosphere & Sensor Controls Button with Live/Locked Dot
                        IconButton(onClick = { showAtmosphericSheet = true }) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(imageVector = Icons.Default.Sensors, contentDescription = "Sensors & Weather")
                                val dotColor = if (uiState.isSensorLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }

                        // 3. Consolidated Tactical Mission Tools Action Sheet
                        IconButton(onClick = { showTacticalToolsSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.Widgets,
                                contentDescription = "Tactical Mission Tools"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isLandscape = maxWidth > 600.dp

                Column(modifier = Modifier.fillMaxSize()) {
                    // Sticky Tactical HUD Header: PRS Stage Timer & Stage Target Switcher
                    StickyTacticalHudHeader(
                        stageTargets = uiState.stageTargets,
                        activeStageTargetId = uiState.activeStageTargetId,
                        stageTimerSecondsRemaining = uiState.stageTimerSecondsRemaining,
                        isStageTimerRunning = uiState.isStageTimerRunning,
                        onSelectStageTarget = { onAction(SniperUiAction.SelectStageTarget(it)) },
                        onToggleStageTimer = { onAction(SniperUiAction.ToggleStageTimer) },
                        onResetStageTimer = { onAction(SniperUiAction.ResetStageTimer) }
                    )

                    if (isLandscape) {
                        // Landscape Rifle Chassis Mount Dual-Pane Cockpit HUD
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            // Left Pane: Controls and DOPE Readout
                            Column(
                                modifier = Modifier
                                    .weight(1.1f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(end = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                SniperElevationWindCard(
                                    solution = uiState.solution,
                                    isMetric = isMetric,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                EngagementRangeCard(
                                    targetDistM = targetDistM,
                                    targetDistDisplay = targetDistDisplay,
                                    targetDistYards = targetDistYards,
                                    unitSymbol = unitSymbol,
                                    isMetric = isMetric,
                                    onUpdateDistance = { onAction(SniperUiAction.UpdateDistance(it)) },
                                    onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                                    onOpenDirectInput = { showDistanceDialog = true },
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )

                                WindRoseDial(
                                    windBracket = uiState.windBracket,
                                    isMetric = isMetric,
                                    onWindDirectionChanged = { onAction(SniperUiAction.UpdateWindDirection(it)) },
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            // Right Pane: Active Mode Content
                            Column(
                                modifier = Modifier
                                    .weight(1.0f)
                                    .verticalScroll(rememberScrollState())
                                    .padding(start = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                uiState.solution?.let { sol ->
                                    TransonicWarningBanner(
                                        transonicState = sol.transonicState,
                                        mach = sol.remainingVelocityMach,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }

                                ModeSegmentedSelector(
                                    currentMode = uiState.displayMode,
                                    onSelectMode = { onAction(SniperUiAction.SetDisplayMode(it)) }
                                )

                                ReticleScopeOrCardContent(
                                    uiState = uiState,
                                    isMetric = isMetric,
                                    onAction = onAction,
                                    onOpenReticlePicker = { showReticleDialog = true }
                                )
                            }
                        }
                    } else {
                        // Portrait Layout
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            uiState.solution?.let { sol ->
                                TransonicWarningBanner(
                                    transonicState = sol.transonicState,
                                    mach = sol.remainingVelocityMach,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            // Massive Elevation & Wind Card
                            SniperElevationWindCard(
                                solution = uiState.solution,
                                isMetric = isMetric,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            // Unified Engagement Range Card
                            EngagementRangeCard(
                                targetDistM = targetDistM,
                                targetDistDisplay = targetDistDisplay,
                                targetDistYards = targetDistYards,
                                unitSymbol = unitSymbol,
                                isMetric = isMetric,
                                onUpdateDistance = { onAction(SniperUiAction.UpdateDistance(it)) },
                                onAdjustDistanceStep = { onAction(SniperUiAction.AdjustDistanceStep(it)) },
                                onOpenDirectInput = { showDistanceDialog = true },
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            // Material 3 Segmented Button Mode Switcher
                            ModeSegmentedSelector(
                                currentMode = uiState.displayMode,
                                onSelectMode = { onAction(SniperUiAction.SetDisplayMode(it)) }
                            )

                            // Active Content: Reticle View / Large Turret Dials / Range Card
                            ReticleScopeOrCardContent(
                                uiState = uiState,
                                isMetric = isMetric,
                                onAction = onAction,
                                onOpenReticlePicker = { showReticleDialog = true }
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Interactive 360° Wind Rose Dial & Wind Controls
                            WindRoseDial(
                                windBracket = uiState.windBracket,
                                isMetric = isMetric,
                                onWindDirectionChanged = { onAction(SniperUiAction.UpdateWindDirection(it)) },
                                modifier = Modifier.padding(vertical = 4.dp)
                            )

                            // Wind Speed Slider
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Wind Speed (Average / Gust)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val avgSpeedMps = uiState.windBracket.speedAverageMps
                            Slider(
                                value = avgSpeedMps,
                                onValueChange = {
                                    onAction(SniperUiAction.UpdateWindSpeed(averageMps = it, gustMps = it * 1.5f))
                                },
                                valueRange = 0f..20f,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
            }

            // Direct Keypad Distance Input Dialog
            if (showDistanceDialog) {
                var tempInput by remember { mutableStateOf(targetDistDisplay.toString()) }
                AlertDialog(
                    onDismissRequest = { showDistanceDialog = false },
                    title = { Text("Enter Target Distance ($unitSymbol)") },
                    text = {
                        OutlinedTextField(
                            value = tempInput,
                            onValueChange = { tempInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Distance ($unitSymbol)") },
                            singleLine = true
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val num = tempInput.toFloatOrNull()
                            if (num != null && num in 10f..3000f) {
                                val m = if (isMetric) num else UnitConverterUtil.convertYardsToMeters(num)
                                onAction(SniperUiAction.UpdateDistance(m))
                            }
                            showDistanceDialog = false
                        }) {
                            Text("Set")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDistanceDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Tactical Tools Bottom Sheet (Replaces crowded TopAppBar icons)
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
                AlertDialog(
                    onDismissRequest = { showReticleDialog = false },
                    title = { Text("Select Scope Reticle") },
                    text = {
                        Column {
                            uiState.reticleDefinitions.forEach { reticle ->
                                val isSelected = uiState.selectedReticle?.id == reticle.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onAction(SniperUiAction.SelectReticle(reticle.id))
                                            showReticleDialog = false
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = {
                                            onAction(SniperUiAction.SelectReticle(reticle.id))
                                            showReticleDialog = false
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = reticle.name,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "${reticle.unit} · ${reticle.elements.size} elements",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showReticleDialog = false }) {
                            Text("Done")
                        }
                    }
                )
            }

            // Atmospheric Bottom Sheet
            if (showAtmosphericSheet) {
                AtmosphericSensorSheet(
                    atmosphere = uiState.atmosphere,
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
                    onMagnificationChanged = { onAction(SniperUiAction.UpdateScopeMagnification(it)) }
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
                    turretIncrement = uiState.solution?.turretIncrement ?: TurretIncrement.MIL_TENTH,
                    validateTruingUseCase = validateTrajectoryTruingUseCase,
                    onDismissRequest = { onAction(SniperUiAction.SetTruingDialogVisible(false)) },
                    onApplyTruedVelocity = { fps, save -> onAction(SniperUiAction.ApplyTruedVelocity(fps, save)) },
                    onApplyTruedBc = { bc, save -> onAction(SniperUiAction.ApplyTruedBc(bc, save)) }
                )
            }
        }
    }
}

/**
 * Sticky Tactical HUD Header pinned right below TopAppBar.
 * Holds PRS match countdown timer and rapid stage target selector chips.
 */
@Composable
private fun StickyTacticalHudHeader(
    stageTargets: List<com.eli.testai.core.model.StageTarget>,
    activeStageTargetId: String?,
    stageTimerSecondsRemaining: Int?,
    isStageTimerRunning: Boolean,
    onSelectStageTarget: (String) -> Unit,
    onToggleStageTimer: () -> Unit,
    onResetStageTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Stage Timer Strip
            val remainingSec = stageTimerSecondsRemaining ?: 90
            val isUrgent = remainingSec <= 15 && isStageTimerRunning
            val timerColor = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(
                    onClick = onToggleStageTimer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isStageTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isStageTimerRunning) "Pause Stage Timer" else "Start Stage Timer",
                        modifier = Modifier.size(18.dp),
                        tint = timerColor
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                val mins = remainingSec / 60
                val secs = remainingSec % 60
                Text(
                    text = "%02d:%02d".format(mins, secs),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp,
                    color = timerColor
                )

                IconButton(
                    onClick = onResetStageTimer,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset Stage Timer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // PRS Stage Targets Chips
            if (stageTargets.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(stageTargets) { stageTarget ->
                        val isSelected = activeStageTargetId == stageTarget.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectStageTarget(stageTarget.id) },
                            label = {
                                Text(
                                    text = stageTarget.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 SingleChoiceSegmentedButtonRow for Mode Selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeSegmentedSelector(
    currentMode: ReticleDisplayMode,
    onSelectMode: (ReticleDisplayMode) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        SegmentedButton(
            selected = currentMode == ReticleDisplayMode.RETICLE_VIEW,
            onClick = { onSelectMode(ReticleDisplayMode.RETICLE_VIEW) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
            icon = { SegmentedButtonDefaults.Icon(active = currentMode == ReticleDisplayMode.RETICLE_VIEW) }
        ) {
            Text("Reticle")
        }
        SegmentedButton(
            selected = currentMode == ReticleDisplayMode.LARGE_DIAL_VIEW,
            onClick = { onSelectMode(ReticleDisplayMode.LARGE_DIAL_VIEW) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
            icon = { SegmentedButtonDefaults.Icon(active = currentMode == ReticleDisplayMode.LARGE_DIAL_VIEW) }
        ) {
            Text("Turret Dials")
        }
        SegmentedButton(
            selected = currentMode == ReticleDisplayMode.RANGE_CARD_VIEW,
            onClick = { onSelectMode(ReticleDisplayMode.RANGE_CARD_VIEW) },
            shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
            icon = { SegmentedButtonDefaults.Icon(active = currentMode == ReticleDisplayMode.RANGE_CARD_VIEW) }
        ) {
            Text("Range Card")
        }
    }
}

/**
 * Unified Engagement Range Card consolidating quick chips, continuous slider, and micro-steppers.
 */
@Composable
private fun EngagementRangeCard(
    targetDistM: Float,
    targetDistDisplay: Int,
    targetDistYards: Int,
    unitSymbol: String,
    isMetric: Boolean,
    onUpdateDistance: (Float) -> Unit,
    onAdjustDistanceStep: (Float) -> Unit,
    onOpenDirectInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Distance Header + Direct Input Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDirectInput() }
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val primaryLabel = if (isMetric) "${targetDistM.toInt()} m (${targetDistYards} yd)" else "${targetDistYards} yd (${targetDistM.toInt()} m)"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "RANGE: ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = primaryLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                FilledTonalIconButton(
                    onClick = onOpenDirectInput,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Direct Keypad Input",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Continuous Distance Slider
            Slider(
                value = targetDistM,
                onValueChange = onUpdateDistance,
                valueRange = 50f..1500f,
                modifier = Modifier.fillMaxWidth()
            )

            // 48dp Accessible Micro Steppers
            DistanceMicroSteppers(
                isMetric = isMetric,
                unitSymbol = unitSymbol,
                onAdjustDistance = onAdjustDistanceStep
            )
        }
    }
}

@Composable
private fun DistanceMicroSteppers(
    isMetric: Boolean,
    unitSymbol: String,
    onAdjustDistance: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val step10 = if (isMetric) 10.0f else UnitConverterUtil.convertYardsToMeters(10f)
    val step1 = if (isMetric) 1.0f else UnitConverterUtil.convertYardsToMeters(1f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(
            onClick = { onAdjustDistance(-step10) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text("-10$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(-step1) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text("-1$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(step1) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text("+1$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
        OutlinedButton(
            onClick = { onAdjustDistance(step10) },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Text("+10$unitSymbol", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/**
 * Content Router for active mode (Reticle View / Turret Dials / Range Card).
 */
@Composable
private fun ReticleScopeOrCardContent(
    uiState: SniperUiState,
    isMetric: Boolean,
    onAction: (SniperUiAction) -> Unit,
    onOpenReticlePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (uiState.displayMode) {
        ReticleDisplayMode.RETICLE_VIEW -> {
            if (uiState.selectedReticle != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onOpenReticlePicker() }
                        ) {
                            Text(
                                text = "Reticle: ${uiState.selectedReticle.name}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Change Reticle",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "${"%.1f".format(uiState.scopeMagnification)}x zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = uiState.showImpactMarker,
                            onClick = { onAction(SniperUiAction.ToggleImpactMarker) },
                            label = { Text("Impact Point", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = uiState.showTargetSilhouette,
                            onClick = { onAction(SniperUiAction.ToggleTargetSilhouette) },
                            label = { Text("Target Silhouette", fontSize = 11.sp) }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    ReticleCanvasView(
                        reticle = uiState.selectedReticle,
                        solution = uiState.solution,
                        illuminationMode = uiState.reticleIlluminationMode,
                        showImpactMarker = uiState.showImpactMarker,
                        showTargetSilhouette = uiState.showTargetSilhouette,
                        targetDistanceMeters = uiState.targetInput.distanceMeters,
                        modifier = Modifier.size(240.dp)
                    )
                }
            }
        }
        ReticleDisplayMode.LARGE_DIAL_VIEW -> {
            SniperLargeTurretDialView(
                solution = uiState.solution,
                isMetric = isMetric,
                modifier = modifier.padding(vertical = 4.dp)
            )
        }
        ReticleDisplayMode.RANGE_CARD_VIEW -> {
            MultiTargetRangeCardView(
                targets = uiState.rangeCardTargets,
                activeTargetId = uiState.activeTargetId,
                isMetric = isMetric,
                onSelectTarget = { targetId: String -> onAction(SniperUiAction.SelectRangeCardTarget(targetId)) },
                onDeleteTarget = { targetId: String -> onAction(SniperUiAction.DeleteRangeCardTarget(targetId)) },
                onAddTarget = { name: String, dist: Float, angle: Float ->
                    onAction(SniperUiAction.AddRangeCardTarget(name, dist, angle))
                },
                modifier = modifier.padding(vertical = 4.dp)
            )
        }
    }
}

/**
 * Tactical Mission Tools ModalBottomSheet consolidating advanced calculators and utilities.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TacticalToolsBottomSheet(
    onDismiss: () -> Unit,
    onOpenWez: () -> Unit,
    onOpenMilling: () -> Unit,
    onOpenTruing: () -> Unit,
    onOpenMirage: () -> Unit,
    onOpenReticlePicker: () -> Unit,
    onSimulateShot: () -> Unit,
    isSimulatingShot: Boolean,
    reticleIlluminationMode: ReticleIlluminationMode,
    onCycleIllumination: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = "Tactical Mission Tools",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Advanced ballistic analytics, rangefinding, and optic calibration",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Tool Items
            ListItem(
                headlineContent = { Text("Monte Carlo WEZ Simulation", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("1,000-pass Weapon Employment Zone statistical hit probability") },
                leadingContent = { Icon(Icons.Default.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenWez() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            ListItem(
                headlineContent = { Text("Optical Reticle Milling Ranging", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Stadia mil-relation range estimation for known targets") },
                leadingContent = { Icon(Icons.Default.Straighten, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMilling() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            ListItem(
                headlineContent = { Text("Trajectory Validation (Truing)", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Calibrate actual velocity or BC against observed drops") },
                leadingContent = { Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenTruing() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            ListItem(
                headlineContent = { Text("Mirage & Foliage Wind Guide", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Estimate crosswind speed from heat waves and vegetation") },
                leadingContent = { Icon(Icons.Default.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenMirage() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            ListItem(
                headlineContent = { Text("Select Scope Reticle Pattern", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Switch between Mil-Dot, Christmas Tree, MOA Hash, BDC") },
                leadingContent = { Icon(Icons.Default.Adjust, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenReticlePicker() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            ListItem(
                headlineContent = { Text("Simulate Shot Flight Time (TOF)", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(if (isSimulatingShot) "Round in flight..." else "Trigger countdown with impact haptic pulse") },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isSimulatingShot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSimulateShot() }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            ListItem(
                headlineContent = { Text("Cycle Reticle Illumination", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text("Mode: ${reticleIlluminationMode.name} (Off / Red / Green)") },
                leadingContent = { Icon(Icons.Default.Highlight, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onCycleIllumination() }
            )
        }
    }
}
