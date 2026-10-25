package com.eli.ballisticspec.shottimer.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticBackground
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.shottimer.service.ShotTimerService
import com.eli.ballisticspec.shottimer.ui.components.ShotSplitTable
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerControlsBar
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerDialogs
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerLiveDisplay
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerRifleCard
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerSetupBar
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableStateFlow
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun ShotTimerRoute(
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToHitFactor: ((initialTimeSeconds: Double, initialShotsCount: Int, sessionId: String?) -> Unit)? = null,
    viewModel: ShotTimerViewModel = koinViewModel(),
    appSnackbarManager: AppSnackbarManager = koinInject()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingStartAction by remember { mutableStateOf(false) }
    var bindingFailed by remember { mutableStateOf(false) }
    var showSensDialogState by remember { mutableStateOf(false) }
    val permission = rememberSaveable(saver = ShotTimerPermissionCoordinator.Saver) {
        ShotTimerPermissionCoordinator()
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var routeActive by remember { mutableStateOf(true) }
    var returningFromSettings by remember { mutableStateOf(false) }
    fun hasMicrophone() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    fun notificationsNeeded() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    fun rationale() = context.findPermissionActivity()?.let {
        androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.RECORD_AUDIO)
    } == true
    fun foreground() = routeActive && lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
    fun denied() { appSnackbarManager.showMessage(AppSnackbar.ShotTimer.MicPermissionRequired) }
    fun failed() { appSnackbarManager.showMessage(AppSnackbar.ShotTimer.RecordingStartFailed) }
    fun dispatchStart() {
        pendingStartAction = false
        if (!foreground()) return
        if (!hasMicrophone()) { denied(); return }
        try {
            val serviceIntent = Intent(context, ShotTimerService::class.java).apply {
                action = ShotTimerService.ACTION_START_FOREGROUND
            }
            ContextCompat.startForegroundService(context, serviceIntent)
            viewModel.onAction(ShotTimerUiAction.StartTimer)
        } catch (_: SecurityException) {
            if (!hasMicrophone()) denied() else failed()
        } catch (_: IllegalStateException) { failed() }
    }
    fun startServiceAndDrill() {
        if (!foreground()) return
        if (!hasMicrophone()) { denied(); return }
        if (bindingFailed) { failed(); return }
        if (viewModel.serviceCoordinator.timerController != null) dispatchStart()
        else pendingStartAction = true
    }
    DisposableEffect(context, lifecycleOwner) {
        routeActive = true
        permission.activate()
        val serviceIntent = Intent(context, ShotTimerService::class.java)
        var connectionActive = true
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                if (!connectionActive || !routeActive) return
                val controller = service as? com.eli.ballisticspec.shottimer.service.ShotTimerController
                if (controller != null) {
                    viewModel.bindController(controller)
                    if (pendingStartAction) dispatchStart()
                }
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                if (connectionActive) viewModel.unbindController()
            }
        }
        val bound = try {
            context.bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE)
        } catch (_: SecurityException) { false }
        catch (_: IllegalStateException) { false }
        bindingFailed = !bound
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) pendingStartAction = false
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && returningFromSettings) {
                returningFromSettings = false
                pendingStartAction = false
                permission.refresh(hasMicrophone())
                showSensDialogState = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            connectionActive = false
            routeActive = false
            pendingStartAction = false
            permission.dispose()
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (bound) context.unbindService(connection)
            viewModel.unbindController()
        }
    }

    fun proceed(effect: ShotTimerPermissionCoordinator.Effect) {
        when (effect) {
            is ShotTimerPermissionCoordinator.Effect.Proceed -> when (effect.purpose) {
                ShotTimerPermissionCoordinator.Purpose.Start -> startServiceAndDrill()
                ShotTimerPermissionCoordinator.Purpose.Sensitivity -> if (foreground() && hasMicrophone()) showSensDialogState = true
            }
            ShotTimerPermissionCoordinator.Effect.Denied -> denied()
            else -> Unit
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        proceed(permission.result(hasMicrophone(), rationale(), result[Manifest.permission.RECORD_AUDIO]))
    }
    fun handle(effect: ShotTimerPermissionCoordinator.Effect) {
        if (effect is ShotTimerPermissionCoordinator.Effect.Request) {
            val permissions = buildList {
                if (effect.microphone) add(Manifest.permission.RECORD_AUDIO)
                if (effect.notifications) add(Manifest.permission.POST_NOTIFICATIONS)
            }
            try { permissionLauncher.launch(permissions.toTypedArray()) }
            catch (_: IllegalStateException) { permission.cancel(); failed() }
            catch (_: SecurityException) { permission.cancel(); if (!hasMicrophone()) denied() else failed() }
        } else proceed(effect)
    }
    fun begin(purpose: ShotTimerPermissionCoordinator.Purpose) {
        if (!foreground() || pendingStartAction) return
        handle(permission.begin(purpose, hasMicrophone(), rationale(), notificationsNeeded()))
    }
    val onStartClick: () -> Unit = { begin(ShotTimerPermissionCoordinator.Purpose.Start) }
    val onOpenSensClick: () -> Unit = { begin(ShotTimerPermissionCoordinator.Purpose.Sensitivity) }

    permission.dialog?.let { dialog ->
        val settings = dialog == ShotTimerPermissionCoordinator.Dialog.Settings
        com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog(
            onDismissRequest = permission::cancel,
            title = stringResource(R.string.shot_timer_permission_title),
            message = stringResource(if (settings) R.string.shot_timer_permission_settings else R.string.shot_timer_permission_rationale),
            confirmText = stringResource(if (settings) R.string.shot_timer_permission_open_settings else R.string.btn_continue),
            onConfirm = {
                if (settings) {
                    permission.cancel()
                    pendingStartAction = false
                    try {
                        context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.parse("package:${context.packageName}")))
                        returningFromSettings = true
                    } catch (_: android.content.ActivityNotFoundException) { denied() }
                    catch (_: SecurityException) { denied() }
                } else handle(permission.continueRationale(hasMicrophone(), notificationsNeeded()))
            },
            dismissText = stringResource(R.string.btn_cancel),
            onDismiss = permission::cancel
        )
    }
    when (val state = uiState) {
        is ShotTimerUiState.Ready -> {
            ShotTimerScreen(
                state = state,
                liveRmsFlow = viewModel.liveRmsFlow,
                onAction = { action ->
                    if (action == ShotTimerUiAction.StartSensitivityTest) {
                        if (foreground() && hasMicrophone()) {
                            try { viewModel.onAction(action) }
                            catch (_: SecurityException) { showSensDialogState = false; if (!hasMicrophone()) denied() else failed() }
                            catch (_: IllegalStateException) { showSensDialogState = false; failed() }
                        } else { showSensDialogState = false; if (!hasMicrophone()) denied() }
                    } else viewModel.onAction(action)
                },
                onStartClick = onStartClick,
                onOpenSensClick = onOpenSensClick,
                showSensDialog = showSensDialogState,
                onDismissSensDialog = { showSensDialogState = false },
                onShareClick = {
                    val shareText = viewModel.generateFormattedShareText(state)
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Share Shot Timer Drill")
                    context.startActivity(shareIntent)
                },
                onNavigateBack = onNavigateBack,
                onNavigateToHistory = onNavigateToHistory,
                onNavigateToFavorites = onNavigateToFavorites,
                onNavigateToHitFactor = onNavigateToHitFactor,
                modifier = modifier
            )
        }
    }
}

@Composable
fun ShotTimerScreen(
    state: ShotTimerUiState.Ready,
    liveRmsFlow: kotlinx.coroutines.flow.StateFlow<Float>,
    onAction: (ShotTimerUiAction) -> Unit,
    onStartClick: () -> Unit,
    onOpenSensClick: () -> Unit,
    showSensDialog: Boolean,
    onDismissSensDialog: () -> Unit,
    onShareClick: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToFavorites: (() -> Unit)? = null,
    onNavigateToHitFactor: ((initialTimeSeconds: Double, initialShotsCount: Int, sessionId: String?) -> Unit)? = null
) {
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showDrillDialog by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    var showDelayDialog by rememberSaveable { mutableStateOf(false) }
    var showModeDialog by rememberSaveable { mutableStateOf(false) }
    var showEnvDialog by rememberSaveable { mutableStateOf(false) }
    var showLockoutDialog by rememberSaveable { mutableStateOf(false) }
    var showParDialog by rememberSaveable { mutableStateOf(false) }

    val shareCd = stringResource(R.string.shot_timer_share_cd)
    val historyCd = stringResource(R.string.shot_timer_history_title)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    BallisticBackground(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                BallisticSpecTopAppBar(
                    title = stringResource(R.string.shot_timer_title),
                    onBackClick = onNavigateBack,
                    actions = {
                        BallisticSpecIconButton(
                            icon = BallisticIcons.Balance,
                            contentDescription = stringResource(R.string.shot_timer_hit_factor_btn),
                            onClick = {
                                val totalTimeSec = if (state.splits.isNotEmpty()) state.metrics.totalTimeMs / 1000.0 else 0.0
                                onNavigateToHitFactor?.invoke(totalTimeSec, state.splits.size, null)
                            }
                        )
                        if (state.splits.isNotEmpty()) {
                            BallisticSpecIconButton(
                                icon = BallisticIcons.Share,
                                contentDescription = shareCd,
                                onClick = onShareClick
                            )
                        }
                        BallisticSpecIconButton(
                            icon = BallisticIcons.Analytics,
                            contentDescription = historyCd,
                            onClick = onNavigateToHistory
                        )
                    }
                )
            }
        ) { innerPadding ->
            val isSetupVisible = state.timerState is TimerState.Idle || state.timerState is TimerState.Stopped

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.45f)
                            .fillMaxSize()
                    ) {
                        ShotTimerLiveDisplay(
                            timerState = state.timerState,
                            metrics = state.metrics,
                            shotCount = state.splits.size,
                            parTimeMillis = state.parTimeMillis,
                            highVisHud = state.highVisHud
                        )

                        Spacer(modifier = Modifier.weight(1f))

                        ShotTimerControlsBar(
                            timerState = state.timerState,
                            hasRecordedSplits = state.splits.isNotEmpty(),
                            onStartClick = onStartClick,
                            onStopClick = { onAction(ShotTimerUiAction.StopTimer) },
                            onResetClick = { onAction(ShotTimerUiAction.ResetTimer) },
                            onSaveClick = { showSaveDialog = true },
                            onHitFactorClick = {
                                val totalTimeSec = if (state.splits.isNotEmpty()) state.metrics.totalTimeMs / 1000.0 else 0.0
                                onNavigateToHitFactor?.invoke(totalTimeSec, state.splits.size, null)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier
                            .weight(0.55f)
                            .fillMaxSize()
                    ) {
                        AnimatedVisibility(
                            visible = isSetupVisible,
                            enter = fadeIn(animationSpec = tween(220)) + expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                            exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        ) {
                            ShotTimerSetupBar(
                                drillPreset = state.drillPreset,
                                operatingMode = state.operatingMode,
                                delayMode = state.delayMode,
                                rangeEnvironment = state.rangeEnvironment,
                                sensitivityThreshold = state.sensitivityThreshold,
                                echoLockoutMs = state.echoLockoutMs,
                                parTimeMillis = state.parTimeMillis,
                                onOpenDrillDialog = { showDrillDialog = true },
                                onOpenModeDialog = { showModeDialog = true },
                                onOpenDelayDialog = { showDelayDialog = true },
                                onOpenEnvDialog = { showEnvDialog = true },
                                onOpenSensitivityDialog = onOpenSensClick,
                                onOpenLockoutDialog = { showLockoutDialog = true },
                                onOpenParTimeDialog = { showParDialog = true }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        ShotSplitTable(
                            splits = state.splits,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .imePadding()
                        .padding(horizontal = 16.dp)
                ) {
                    AnimatedVisibility(
                        visible = isSetupVisible,
                        enter = fadeIn(animationSpec = tween(220)) + expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                        exit = fadeOut(animationSpec = tween(150)) + shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                    ) {
                        Column {
                            ShotTimerRifleCard(
                                displayRifleName = state.displayRifleName,
                                displayCaliberName = state.displayCaliberName,
                                activeProfile = state.activeProfile,
                                onClick = { showProfileDialog = true }
                            )

                            ShotTimerSetupBar(
                                drillPreset = state.drillPreset,
                                operatingMode = state.operatingMode,
                                delayMode = state.delayMode,
                                rangeEnvironment = state.rangeEnvironment,
                                sensitivityThreshold = state.sensitivityThreshold,
                                echoLockoutMs = state.echoLockoutMs,
                                parTimeMillis = state.parTimeMillis,
                                onOpenDrillDialog = { showDrillDialog = true },
                                onOpenModeDialog = { showModeDialog = true },
                                onOpenDelayDialog = { showDelayDialog = true },
                                onOpenEnvDialog = { showEnvDialog = true },
                                onOpenSensitivityDialog = onOpenSensClick,
                                onOpenLockoutDialog = { showLockoutDialog = true },
                                onOpenParTimeDialog = { showParDialog = true }
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }

                    ShotTimerLiveDisplay(
                        timerState = state.timerState,
                        metrics = state.metrics,
                        shotCount = state.splits.size,
                        parTimeMillis = state.parTimeMillis,
                        highVisHud = state.highVisHud
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ShotSplitTable(
                        splits = state.splits,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ShotTimerControlsBar(
                        timerState = state.timerState,
                        hasRecordedSplits = state.splits.isNotEmpty(),
                        onStartClick = onStartClick,
                        onStopClick = { onAction(ShotTimerUiAction.StopTimer) },
                        onResetClick = { onAction(ShotTimerUiAction.ResetTimer) },
                        onSaveClick = { showSaveDialog = true },
                        onHitFactorClick = {
                            val totalTimeSec = if (state.splits.isNotEmpty()) state.metrics.totalTimeMs / 1000.0 else 0.0
                            onNavigateToHitFactor?.invoke(totalTimeSec, state.splits.size, null)
                        }
                    )
                }
            }
        }
    }

    ShotTimerDialogs(
        state = state,
        liveRmsFlow = liveRmsFlow,
        showProfileDialog = showProfileDialog,
        showDrillDialog = showDrillDialog,
        showSaveDialog = showSaveDialog,
        showDelayDialog = showDelayDialog,
        showModeDialog = showModeDialog,
        showEnvDialog = showEnvDialog,
        showSensDialog = showSensDialog,
        showLockoutDialog = showLockoutDialog,
        showParDialog = showParDialog,
        onAction = onAction,
        onDismissProfileDialog = { showProfileDialog = false },
        onDismissDrillDialog = { showDrillDialog = false },
        onDismissSaveDialog = { showSaveDialog = false },
        onDismissDelayDialog = { showDelayDialog = false },
        onDismissModeDialog = { showModeDialog = false },
        onDismissEnvDialog = { showEnvDialog = false },
        onDismissSensDialog = onDismissSensDialog,
        onDismissLockoutDialog = { showLockoutDialog = false },
        onDismissParDialog = { showParDialog = false },
        onNavigateToFavorites = onNavigateToFavorites
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun ShotTimerScreenLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ShotTimerScreen(
            state = ShotTimerUiState.Ready(
                timerState = TimerState.Idle,
                splits = persistentListOf(),
                metrics = com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L),
                drillPreset = DrillPreset.FREE_PRACTICE,
                delayMode = StartDelayMode.RANDOM_1_3S,
                operatingMode = TimerOperatingMode.LIVE_FIRE,
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                sensitivityThreshold = 0.80f,
                echoLockoutMs = 100,
                parTimeMillis = null,
                activeProfile = null,
                displayRifleName = "AR-15 / M4",
                displayCaliberName = "5.56 NATO",
                isCustomRifle = false,
                highVisHud = false,
                availableProfiles = persistentListOf()
            ),
            liveRmsFlow = MutableStateFlow(0.1f),
            onAction = {},
            onStartClick = {},
            onOpenSensClick = {},
            showSensDialog = false,
            onDismissSensDialog = {},
            onShareClick = {},
            onNavigateBack = {},
            onNavigateToHistory = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun ShotTimerScreenDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerScreen(
            state = ShotTimerUiState.Ready(
                timerState = TimerState.Recording(elapsedMillis = 2450L, shotCount = 0),
                splits = persistentListOf(),
                metrics = com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L),
                drillPreset = DrillPreset.BILL_DRILL,
                delayMode = StartDelayMode.RANDOM_1_3S,
                operatingMode = TimerOperatingMode.LIVE_FIRE,
                rangeEnvironment = RangeEnvironment.OUTDOOR_FAST,
                sensitivityThreshold = 0.80f,
                echoLockoutMs = 100,
                parTimeMillis = 3000L,
                activeProfile = null,
                displayRifleName = "AR-15 / M4",
                displayCaliberName = "5.56 NATO",
                isCustomRifle = false,
                highVisHud = false,
                availableProfiles = persistentListOf()
            ),
            liveRmsFlow = MutableStateFlow(0.45f),
            onAction = {},
            onStartClick = {},
            onOpenSensClick = {},
            showSensDialog = false,
            onDismissSensDialog = {},
            onShareClick = {},
            onNavigateBack = {},
            onNavigateToHistory = {}
        )
    }
}

private tailrec fun Context.findPermissionActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findPermissionActivity()
    else -> null
}
