package com.eli.testai.shottimer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.testai.shottimer.ui.ShotTimerUiAction
import com.eli.testai.shottimer.ui.ShotTimerUiState
import kotlinx.coroutines.flow.StateFlow

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ShotTimerDialogs(
    state: ShotTimerUiState.Ready,
    liveRmsFlow: StateFlow<Float>,
    showProfileDialog: Boolean,
    showDrillDialog: Boolean,
    showSaveDialog: Boolean,
    showDelayDialog: Boolean,
    showModeDialog: Boolean,
    showEnvDialog: Boolean,
    showSensDialog: Boolean,
    showLockoutDialog: Boolean,
    showParDialog: Boolean,
    showHitFactorDialog: Boolean = false,
    onDismissProfileDialog: () -> Unit,
    onDismissDrillDialog: () -> Unit,
    onDismissSaveDialog: () -> Unit,
    onDismissDelayDialog: () -> Unit,
    onDismissModeDialog: () -> Unit,
    onDismissEnvDialog: () -> Unit,
    onDismissSensDialog: () -> Unit,
    onDismissLockoutDialog: () -> Unit,
    onDismissParDialog: () -> Unit,
    onDismissHitFactorDialog: () -> Unit = {},
    onAction: (ShotTimerUiAction) -> Unit,
    onNavigateToFavorites: (() -> Unit)? = null
) {
    if (showSaveDialog) {
        SaveSessionDialog(
            shotCount = state.splits.size,
            onSave = { title, notes ->
                onAction(ShotTimerUiAction.SaveSession(title, notes, null))
            },
            onDismiss = onDismissSaveDialog
        )
    }

    if (showHitFactorDialog) {
        val totalTimeSec = state.metrics.totalTimeMs / 1000.0
        HitFactorDialog(
            initialTimeSeconds = totalTimeSec,
            initialShotsCount = state.splits.size,
            onDismiss = onDismissHitFactorDialog
        )
    }

    if (showDrillDialog) {
        DrillPresetsDialog(
            currentPreset = state.drillPreset,
            onSelectPreset = { onAction(ShotTimerUiAction.SelectDrillPreset(it)) },
            onDismiss = onDismissDrillDialog
        )
    }

    if (showDelayDialog) {
        DelayModeDialog(
            currentMode = state.delayMode,
            onSelectMode = { onAction(ShotTimerUiAction.SelectDelayMode(it)) },
            onDismiss = onDismissDelayDialog
        )
    }

    if (showModeDialog) {
        OperatingModeDialog(
            currentMode = state.operatingMode,
            onSelectMode = { onAction(ShotTimerUiAction.SelectOperatingMode(it)) },
            onDismiss = onDismissModeDialog
        )
    }

    if (showEnvDialog) {
        RangeEnvDialog(
            currentEnv = state.rangeEnvironment,
            onSelectEnv = { onAction(ShotTimerUiAction.SelectRangeEnvironment(it)) },
            onDismiss = onDismissEnvDialog
        )
    }

    if (showSensDialog) {
        val liveRms by liveRmsFlow.collectAsStateWithLifecycle()
        SensitivityDialog(
            currentThreshold = state.sensitivityThreshold,
            liveRms = liveRms,
            onSelectThreshold = { onAction(ShotTimerUiAction.SelectSensitivity(it)) },
            onStartTest = { onAction(ShotTimerUiAction.StartSensitivityTest) },
            onStopTest = { onAction(ShotTimerUiAction.StopSensitivityTest) },
            onDismiss = onDismissSensDialog
        )
    }

    if (showLockoutDialog) {
        LockoutDialog(
            currentLockoutMs = state.echoLockoutMs,
            onSelectLockout = { onAction(ShotTimerUiAction.SelectLockout(it)) },
            onDismiss = onDismissLockoutDialog
        )
    }

    if (showParDialog) {
        ParTimeDialog(
            currentParTimeMillis = state.parTimeMillis,
            onSelectParTime = { onAction(ShotTimerUiAction.SelectParTime(it)) },
            onDismiss = onDismissParDialog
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
            onDismiss = onDismissProfileDialog
        )
    }
}
