package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecIconButton
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.TimerState

@Composable
fun ShotTimerControlsBar(
    timerState: TimerState,
    hasRecordedSplits: Boolean,
    onStartClick: () -> Unit,
    onStopClick: () -> Unit,
    onResetClick: () -> Unit,
    onSaveClick: () -> Unit,
    onHitFactorClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isRunning = timerState is TimerState.Recording ||
            timerState is TimerState.Delay ||
            timerState is TimerState.Beep

    val canReset = hasRecordedSplits || timerState is TimerState.Stopped

    val cdStart = stringResource(R.string.shot_timer_start)
    val cdStop = stringResource(R.string.shot_timer_stop)
    val cdSave = stringResource(R.string.btn_save)
    val cdReset = stringResource(R.string.shot_timer_reset)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isRunning) {
            BallisticSpecButton(
                onClick = onStopClick,
                text = cdStop,
                icon = BallisticIcons.RemoveCircle,
                variant = BallisticSpecButtonVariant.ERROR,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .semantics { contentDescription = cdStop }
            )
        } else if (canReset) {
            BallisticSpecIconButton(
                onClick = onResetClick,
                icon = BallisticIcons.Refresh,
                contentDescription = cdReset,
                modifier = Modifier.size(56.dp)
            )

            BallisticSpecButton(
                onClick = onStartClick,
                text = cdStart,
                variant = BallisticSpecButtonVariant.PRIMARY,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .semantics { contentDescription = cdStart }
            )

            if (hasRecordedSplits) {
                BallisticSpecIconButton(
                    onClick = onSaveClick,
                    icon = BallisticIcons.Save,
                    contentDescription = cdSave,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
            }
        } else {
            BallisticSpecButton(
                onClick = onStartClick,
                text = cdStart,
                variant = BallisticSpecButtonVariant.PRIMARY,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .semantics { contentDescription = cdStart }
            )
        }
    }
}

@Preview(name = "Light Mode - Idle", showBackground = true)
@Composable
private fun ShotTimerControlsBarIdleLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ShotTimerControlsBar(
            timerState = TimerState.Idle,
            hasRecordedSplits = false,
            onStartClick = {},
            onStopClick = {},
            onResetClick = {},
            onSaveClick = {}
        )
    }
}

@Preview(name = "Dark Mode - Running", showBackground = true)
@Composable
private fun ShotTimerControlsBarRunningDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerControlsBar(
            timerState = TimerState.Recording(elapsedMillis = 1500L, shotCount = 2),
            hasRecordedSplits = true,
            onStartClick = {},
            onStopClick = {},
            onResetClick = {},
            onSaveClick = {}
        )
    }
}

@Preview(name = "Dark Mode - Stopped with Splits", showBackground = true)
@Composable
private fun ShotTimerControlsBarStoppedWithSplitsDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerControlsBar(
            timerState = TimerState.Stopped(totalTimeMillis = 3500L, shotCount = 5, splits = emptyList(), isParExceeded = false),
            hasRecordedSplits = true,
            onStartClick = {},
            onStopClick = {},
            onResetClick = {},
            onSaveClick = {}
        )
    }
}
