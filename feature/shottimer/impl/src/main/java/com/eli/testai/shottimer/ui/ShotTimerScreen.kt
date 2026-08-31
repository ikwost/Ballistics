package com.eli.testai.shottimer.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.shottimer.service.ShotTimerService
import com.eli.testai.shottimer.ui.components.ShotSplitTable
import com.eli.testai.shottimer.ui.components.ShotTimerControlsBar
import com.eli.testai.shottimer.ui.components.ShotTimerDialogs
import com.eli.testai.shottimer.ui.components.ShotTimerLiveDisplay
import com.eli.testai.shottimer.ui.components.ShotTimerRifleCard
import com.eli.testai.shottimer.ui.components.ShotTimerSetupBar
import org.koin.androidx.compose.koinViewModel

@Composable
fun ShotTimerRoute(
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToFavorites: (() -> Unit)? = null,
    viewModel: ShotTimerViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(context) {
        val serviceIntent = Intent(context, ShotTimerService::class.java)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as? ShotTimerService.LocalBinder
                binder?.getService()?.let { s ->
                    viewModel.bindService(s)
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                viewModel.unbindService()
            }
        }

        context.bindService(serviceIntent, connection, Context.BIND_AUTO_CREATE)

        onDispose {
            context.unbindService(connection)
            viewModel.unbindService()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val recordAudioGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        if (recordAudioGranted) {
            val serviceIntent = Intent(context, ShotTimerService::class.java)
            ContextCompat.startForegroundService(context, serviceIntent)
            viewModel.onAction(ShotTimerUiAction.StartTimer)
        }
    }

    val onStartClick: () -> Unit = {
        val hasAudioPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val permissionsToRequest = mutableListOf<String>()
        if (!hasAudioPermission) {
            permissionsToRequest.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotificationPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotificationPermission) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        if (permissionsToRequest.isEmpty()) {
            val serviceIntent = Intent(context, ShotTimerService::class.java)
            ContextCompat.startForegroundService(context, serviceIntent)
            viewModel.onAction(ShotTimerUiAction.StartTimer)
        } else {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    when (val state = uiState) {
        is ShotTimerUiState.Ready -> {
            ShotTimerScreen(
                state = state,
                onAction = viewModel::onAction,
                onStartClick = onStartClick,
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
                modifier = modifier
            )
        }
    }
}

@Composable
fun ShotTimerScreen(
    state: ShotTimerUiState.Ready,
    onAction: (ShotTimerUiAction) -> Unit,
    onStartClick: () -> Unit,
    onShareClick: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToFavorites: (() -> Unit)? = null
) {
    var showProfileDialog by remember { mutableStateOf(false) }
    var showDrillDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDelayDialog by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showEnvDialog by remember { mutableStateOf(false) }
    var showSensDialog by remember { mutableStateOf(false) }
    var showLockoutDialog by remember { mutableStateOf(false) }
    var showParDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BallisticSpecTopAppBar(
                title = stringResource(R.string.shot_timer_title),
                onBackClick = onNavigateBack,
                actions = {
                    if (state.splits.isNotEmpty()) {
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.semantics { contentDescription = "Share" }
                        ) {
                            Icon(
                                imageVector = BallisticIcons.Share,
                                contentDescription = "Share",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(
                        onClick = onNavigateToHistory,
                        modifier = Modifier.semantics { contentDescription = "Drill History" }
                    ) {
                        Icon(
                            imageVector = BallisticIcons.Analytics,
                            contentDescription = "Drill History",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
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
                onOpenSensitivityDialog = { showSensDialog = true },
                onOpenLockoutDialog = { showLockoutDialog = true },
                onOpenParTimeDialog = { showParDialog = true }
            )

            Spacer(modifier = Modifier.height(8.dp))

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
                onSaveClick = { showSaveDialog = true }
            )
        }
    }

    ShotTimerDialogs(
        state = state,
        showProfileDialog = showProfileDialog,
        showDrillDialog = showDrillDialog,
        showSaveDialog = showSaveDialog,
        showDelayDialog = showDelayDialog,
        showModeDialog = showModeDialog,
        showEnvDialog = showEnvDialog,
        showSensDialog = showSensDialog,
        showLockoutDialog = showLockoutDialog,
        showParDialog = showParDialog,
        onDismissProfileDialog = { showProfileDialog = false },
        onDismissDrillDialog = { showDrillDialog = false },
        onDismissSaveDialog = { showSaveDialog = false },
        onDismissDelayDialog = { showDelayDialog = false },
        onDismissModeDialog = { showModeDialog = false },
        onDismissEnvDialog = { showEnvDialog = false },
        onDismissSensDialog = { showSensDialog = false },
        onDismissLockoutDialog = { showLockoutDialog = false },
        onDismissParDialog = { showParDialog = false },
        onAction = onAction,
        onNavigateToFavorites = onNavigateToFavorites
    )
}
