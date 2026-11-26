package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.ui.mapper.displayNameRes
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiAction
import com.eli.ballisticspec.shottimer.ui.ShotTimerUiState
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onDismissProfileDialog: () -> Unit,
    onDismissDrillDialog: () -> Unit,
    onDismissSaveDialog: () -> Unit,
    onDismissDelayDialog: () -> Unit,
    onDismissModeDialog: () -> Unit,
    onDismissEnvDialog: () -> Unit,
    onDismissSensDialog: () -> Unit,
    onDismissLockoutDialog: () -> Unit,
    onDismissParDialog: () -> Unit,
    onAction: (ShotTimerUiAction) -> Unit,
    onNavigateToFavorites: (() -> Unit)? = null
) {
    if (showSaveDialog) {
        val locales = LocalConfiguration.current.locales
        val activeLocale = if (locales.isEmpty) Locale.US else locales[0]
        val timestamp = SimpleDateFormat("MMM dd HH:mm", activeLocale).format(Date())
        val localizedDefaultTitle = stringResource(
            R.string.shot_timer_default_session_title_format,
            stringResource(state.drillPreset.displayNameRes),
            timestamp
        )
        SaveSessionDialog(
            shotCount = state.splits.size,
            drillPreset = state.drillPreset,
            onSave = { title, notes ->
                onAction(
                    ShotTimerUiAction.SaveSession(
                        title = title,
                        notes = notes,
                        linkTargetAnalysisId = null,
                        defaultTitle = localizedDefaultTitle
                    )
                )
            },
            onDismiss = onDismissSaveDialog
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
        DrillTimingDialog(
            drillPreset = state.drillPreset,
            currentTimingMode = state.timingMode,
            currentParTimeMillis = state.parTimeMillis,
            currentStageTimeLimitMillis = state.stageTimeLimitMillis,
            onSelectTiming = { mode, parTimeMs, stageTimeLimitMs ->
                onAction(ShotTimerUiAction.SelectDrillTiming(mode, parTimeMs, stageTimeLimitMs))
            },
            onDismiss = onDismissParDialog
        )
    }

    if (showProfileDialog) {
        ProfileSelectionDialog(
            availableProfiles = state.availableProfiles,
            bulletWeightUnit = state.bulletWeightUnit,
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
