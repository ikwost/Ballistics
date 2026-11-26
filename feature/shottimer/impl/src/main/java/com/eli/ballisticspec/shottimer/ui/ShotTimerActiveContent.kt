package com.eli.ballisticspec.shottimer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.shottimer.ui.components.ShotSplitTable
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerControlsBar
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerLiveDisplay
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerRifleCard
import com.eli.ballisticspec.shottimer.ui.components.ShotTimerSetupBar
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun ShotTimerActiveContent(
    state: ShotTimerUiState.Ready,
    isLandscape: Boolean,
    innerPadding: PaddingValues,
    onStartClick: () -> Unit,
    onOpenSensClick: () -> Unit,
    onAction: (ShotTimerUiAction) -> Unit,
    onNavigateToHitFactor: ((Double, Int, String?) -> Unit)?,
    onOpenProfileDialog: () -> Unit,
    onOpenDrillDialog: () -> Unit,
    onOpenModeDialog: () -> Unit,
    onOpenDelayDialog: () -> Unit,
    onOpenEnvDialog: () -> Unit,
    onOpenLockoutDialog: () -> Unit,
    onOpenParDialog: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    liveRmsFlow: StateFlow<Float>? = null,
    elapsedMillisFlow: StateFlow<Long>? = null
) {
    if (state.timerState is TimerState.Stopped) {
        ShotTimerStoppedReview(
            state = state,
            isLandscape = isLandscape,
            modifier = Modifier.fillMaxSize().padding(innerPadding)
                .consumeWindowInsets(innerPadding).imePadding().padding(horizontal = 16.dp),
            profileContent = {
                ShotTimerRifleCard(
                    displayRifleName = state.displayRifleName,
                    displayCaliberName = state.displayCaliberName,
                    activeProfile = state.activeProfile,
                    onClick = onOpenProfileDialog
                )
            },
            setupContent = {
                ShotTimerSetupBar(
                    drillPreset = state.drillPreset,
                    operatingMode = state.operatingMode,
                    delayMode = state.delayMode,
                    rangeEnvironment = state.rangeEnvironment,
                    sensitivityThreshold = state.sensitivityThreshold,
                    echoLockoutMs = state.echoLockoutMs,
                    parTimeMillis = state.parTimeMillis,
                    stageTimeLimitMillis = state.stageTimeLimitMillis,
                    onOpenDrillDialog = onOpenDrillDialog,
                    onOpenModeDialog = onOpenModeDialog,
                    onOpenDelayDialog = onOpenDelayDialog,
                    onOpenEnvDialog = onOpenEnvDialog,
                    onOpenSensitivityDialog = onOpenSensClick,
                    onOpenLockoutDialog = onOpenLockoutDialog,
                    onOpenParTimeDialog = onOpenParDialog
                )
            },
            controls = {
                ShotTimerControlsBar(
                    timerState = state.timerState,
                    hasRecordedSplits = state.splits.isNotEmpty(),
                    onStartClick = onStartClick,
                    onStopClick = { onAction(ShotTimerUiAction.StopTimer) },
                    onResetClick = { onAction(ShotTimerUiAction.ResetTimer) },
                    onSaveClick = onOpenSaveDialog,
                    onHitFactorClick = {
                        val totalTimeSec = if (state.splits.isNotEmpty()) state.metrics.totalTimeMs / 1000.0 else 0.0
                        onNavigateToHitFactor?.invoke(totalTimeSec, state.splits.size, null)
                    }
                )
            }
        )
        return
    }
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
                    highVisHud = state.highVisHud,
                    elapsedMillisFlow = elapsedMillisFlow
                )

                Spacer(modifier = Modifier.weight(1f))

                ShotTimerControlsBar(
                    timerState = state.timerState,
                    hasRecordedSplits = state.splits.isNotEmpty(),
                    onStartClick = onStartClick,
                    onStopClick = { onAction(ShotTimerUiAction.StopTimer) },
                    onResetClick = { onAction(ShotTimerUiAction.ResetTimer) },
                    onSaveClick = onOpenSaveDialog,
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
                        stageTimeLimitMillis = state.stageTimeLimitMillis,
                        onOpenDrillDialog = onOpenDrillDialog,
                        onOpenModeDialog = onOpenModeDialog,
                        onOpenDelayDialog = onOpenDelayDialog,
                        onOpenEnvDialog = onOpenEnvDialog,
                        onOpenSensitivityDialog = onOpenSensClick,
                        onOpenLockoutDialog = onOpenLockoutDialog,
                        onOpenParTimeDialog = onOpenParDialog
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                ShotSplitTable(
                    splits = state.splits,
                    emptyMessage = stringResource(when (state.timerState) {
                        is TimerState.Delay, TimerState.Beep -> R.string.shot_timer_no_shots_countdown
                        is TimerState.Recording -> R.string.shot_timer_no_shots_recording
                        else -> R.string.shot_timer_no_shots
                    }),
                    liveRmsFlow = liveRmsFlow,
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
                        onClick = onOpenProfileDialog
                    )

                    ShotTimerSetupBar(
                        drillPreset = state.drillPreset,
                        operatingMode = state.operatingMode,
                        delayMode = state.delayMode,
                        rangeEnvironment = state.rangeEnvironment,
                        sensitivityThreshold = state.sensitivityThreshold,
                        echoLockoutMs = state.echoLockoutMs,
                        parTimeMillis = state.parTimeMillis,
                        stageTimeLimitMillis = state.stageTimeLimitMillis,
                        onOpenDrillDialog = onOpenDrillDialog,
                        onOpenModeDialog = onOpenModeDialog,
                        onOpenDelayDialog = onOpenDelayDialog,
                        onOpenEnvDialog = onOpenEnvDialog,
                        onOpenSensitivityDialog = onOpenSensClick,
                        onOpenLockoutDialog = onOpenLockoutDialog,
                        onOpenParTimeDialog = onOpenParDialog
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            ShotTimerLiveDisplay(
                timerState = state.timerState,
                metrics = state.metrics,
                shotCount = state.splits.size,
                parTimeMillis = state.parTimeMillis,
                highVisHud = state.highVisHud,
                elapsedMillisFlow = elapsedMillisFlow
            )

            Spacer(modifier = Modifier.height(12.dp))

            ShotSplitTable(
                splits = state.splits,
                emptyMessage = stringResource(when (state.timerState) {
                    is TimerState.Delay, TimerState.Beep -> R.string.shot_timer_no_shots_countdown
                    is TimerState.Recording -> R.string.shot_timer_no_shots_recording
                    else -> R.string.shot_timer_no_shots
                }),
                liveRmsFlow = liveRmsFlow,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            ShotTimerControlsBar(
                timerState = state.timerState,
                hasRecordedSplits = state.splits.isNotEmpty(),
                onStartClick = onStartClick,
                onStopClick = { onAction(ShotTimerUiAction.StopTimer) },
                onResetClick = { onAction(ShotTimerUiAction.ResetTimer) },
                onSaveClick = onOpenSaveDialog,
                onHitFactorClick = {
                    val totalTimeSec = if (state.splits.isNotEmpty()) state.metrics.totalTimeMs / 1000.0 else 0.0
                    onNavigateToHitFactor?.invoke(totalTimeSec, state.splits.size, null)
                }
            )
        }
    }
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
