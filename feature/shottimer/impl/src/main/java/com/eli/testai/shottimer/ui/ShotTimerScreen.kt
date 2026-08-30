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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTopAppBar
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.model.TimerState
import com.eli.testai.shottimer.service.ShotTimerService
import com.eli.testai.shottimer.ui.components.DelayModeDialog
import com.eli.testai.shottimer.ui.components.DrillPresetsDialog
import com.eli.testai.shottimer.ui.components.LockoutDialog
import com.eli.testai.shottimer.ui.components.OperatingModeDialog
import com.eli.testai.shottimer.ui.components.ParTimeDialog
import com.eli.testai.shottimer.ui.components.ProfileSelectionDialog
import com.eli.testai.shottimer.ui.components.RangeEnvDialog
import com.eli.testai.shottimer.ui.components.SaveSessionDialog
import com.eli.testai.shottimer.ui.components.SensitivityDialog
import com.eli.testai.shottimer.ui.components.ShotSplitTable
import com.eli.testai.shottimer.ui.components.ShotTimerLiveDisplay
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

    when (val state = uiState) {
        is ShotTimerUiState.Ready -> {
            ShotTimerScreen(
                state = state,
                onAction = viewModel::onAction,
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
    onShareClick: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToFavorites: (() -> Unit)? = null
) {
    val context = LocalContext.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var showDrillDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDelayDialog by remember { mutableStateOf(false) }
    var showModeDialog by remember { mutableStateOf(false) }
    var showEnvDialog by remember { mutableStateOf(false) }
    var showSensDialog by remember { mutableStateOf(false) }
    var showLockoutDialog by remember { mutableStateOf(false) }
    var showParDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val recordAudioGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        if (recordAudioGranted) {
            onAction(ShotTimerUiAction.StartTimer)
        }
    }

    fun handleStartClick() {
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
            onAction(ShotTimerUiAction.StartTimer)
        } else {
            permissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            BallisticSpecTopAppBar(
                title = "Shot Timer",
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
            // Interactive Active / Custom Rifle Pill
            val hasSelectedRifle = state.displayRifleName != null
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (hasSelectedRifle) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (hasSelectedRifle) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { showProfileDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (state.activeProfile != null) BallisticIcons.Star else BallisticIcons.Adjust,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        if (state.displayRifleName != null) {
                            Text(
                                text = "Rifle: ${state.displayRifleName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = if (!state.displayCaliberName.isNullOrBlank()) {
                                "${state.displayCaliberName} • Tap to change"
                            } else {
                                "Tap to change rifle"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        } else {
                            Text(
                                text = "Tap to choose Rifle (Preset, Custom or Profile)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Icon(
                        imageVector = BallisticIcons.ArrowDropDown,
                        contentDescription = "Switch Profile",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Quick Setup Bar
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

            // Main Live Timer HUD Display
            ShotTimerLiveDisplay(
                timerState = state.timerState,
                metrics = state.metrics,
                shotCount = state.splits.size,
                parTimeMillis = state.parTimeMillis,
                highVisHud = state.highVisHud
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Splits Table
            ShotSplitTable(
                splits = state.splits,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Controls Bar
            val isRunning = state.timerState is TimerState.Recording || state.timerState is TimerState.Delay || state.timerState is TimerState.Beep
            val hasRecordedSplits = state.splits.isNotEmpty() && !isRunning

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isRunning) {
                    Button(
                        onClick = { onAction(ShotTimerUiAction.StopTimer) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .semantics { contentDescription = "STOP DRILL" }
                    ) {
                        Icon(imageVector = BallisticIcons.RemoveCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "STOP DRILL", fontWeight = FontWeight.Black)
                    }
                } else if (hasRecordedSplits) {
                    Button(
                        onClick = { handleStartClick() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .semantics { contentDescription = "START" }
                    ) {
                        Icon(imageVector = BallisticIcons.CheckCircle, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "START", fontWeight = FontWeight.Black, color = Color.White)
                    }

                    Button(
                        onClick = { showSaveDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .semantics { contentDescription = "Save" }
                    ) {
                        Icon(imageVector = BallisticIcons.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Save", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { handleStartClick() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .semantics { contentDescription = "START" }
                    ) {
                        Icon(imageVector = BallisticIcons.CheckCircle, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "START", fontWeight = FontWeight.Black, color = Color.White)
                    }
                }
            }
        }
    }

    // Dialogs
    if (showSaveDialog) {
        SaveSessionDialog(
            shotCount = state.splits.size,
            onSave = { title, notes ->
                onAction(ShotTimerUiAction.SaveSession(title, notes, null))
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    if (showDrillDialog) {
        DrillPresetsDialog(
            currentPreset = state.drillPreset,
            onSelectPreset = { onAction(ShotTimerUiAction.SelectDrillPreset(it)) },
            onDismiss = { showDrillDialog = false }
        )
    }

    if (showDelayDialog) {
        DelayModeDialog(
            currentMode = state.delayMode,
            onSelectMode = { onAction(ShotTimerUiAction.SelectDelayMode(it)) },
            onDismiss = { showDelayDialog = false }
        )
    }

    if (showModeDialog) {
        OperatingModeDialog(
            currentMode = state.operatingMode,
            onSelectMode = { onAction(ShotTimerUiAction.SelectOperatingMode(it)) },
            onDismiss = { showModeDialog = false }
        )
    }

    if (showEnvDialog) {
        RangeEnvDialog(
            currentEnv = state.rangeEnvironment,
            onSelectEnv = { onAction(ShotTimerUiAction.SelectRangeEnvironment(it)) },
            onDismiss = { showEnvDialog = false }
        )
    }

    if (showSensDialog) {
        SensitivityDialog(
            currentThreshold = state.sensitivityThreshold,
            liveRms = state.liveRms,
            onSelectThreshold = { onAction(ShotTimerUiAction.SelectSensitivity(it)) },
            onStartTest = { onAction(ShotTimerUiAction.StartSensitivityTest) },
            onStopTest = { onAction(ShotTimerUiAction.StopSensitivityTest) },
            onDismiss = { showSensDialog = false }
        )
    }

    if (showLockoutDialog) {
        LockoutDialog(
            currentLockoutMs = state.echoLockoutMs,
            onSelectLockout = { onAction(ShotTimerUiAction.SelectLockout(it)) },
            onDismiss = { showLockoutDialog = false }
        )
    }

    if (showParDialog) {
        ParTimeDialog(
            currentParTimeMillis = state.parTimeMillis,
            onSelectParTime = { onAction(ShotTimerUiAction.SelectParTime(it)) },
            onDismiss = { showParDialog = false }
        )
    }

    if (showProfileDialog) {
        ProfileSelectionDialog(
            availableProfiles = state.availableProfiles,
            currentRifleName = state.displayRifleName,
            onSelectGunTypePreset = { onAction(ShotTimerUiAction.SelectGunTypePreset(it)) },
            onSetCustomRifle = { name, caliber -> onAction(ShotTimerUiAction.SetCustomRifle(name, caliber)) },
            onSelectProfile = { onAction(ShotTimerUiAction.SelectProfile(it)) },
            onClearSelection = { onAction(ShotTimerUiAction.ClearRifleSelection) },
            onNavigateToFavorites = onNavigateToFavorites,
            onDismiss = { showProfileDialog = false }
        )
    }
}
