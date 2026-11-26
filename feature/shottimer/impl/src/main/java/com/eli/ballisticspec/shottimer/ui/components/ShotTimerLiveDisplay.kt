package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.domain.usecase.CalculateShotSplitsUseCase
import java.util.Locale

@Composable
fun ShotTimerLiveDisplay(
    timerState: TimerState,
    metrics: CalculateShotSplitsUseCase.SplitMetrics,
    shotCount: Int,
    parTimeMillis: Long?,
    highVisHud: Boolean,
    modifier: Modifier = Modifier,
    elapsedMillisFlow: StateFlow<Long>? = null
) {
    val primaryTextColor = MaterialTheme.colorScheme.onSurface
    val liveElapsedMillis = if (elapsedMillisFlow != null && timerState is TimerState.Recording) {
        elapsedMillisFlow.collectAsStateWithLifecycle().value
    } else {
        0L
    }
    val effectiveElapsedMillis = when (timerState) {
        is TimerState.Recording -> maxOf(timerState.elapsedMillis, liveElapsedMillis)
        else -> 0L
    }

    BallisticSpecCard(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Status Header Badge
            TimerStatusBadge(
                timerState = timerState,
                parTimeMillis = parTimeMillis,
                effectiveElapsedMillis = effectiveElapsedMillis
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Giant Timer Value Display
            val displayTimeText = when (timerState) {
                is TimerState.Idle -> "0.00"
                is TimerState.Delay -> String.format(Locale.US, "%.1f", timerState.remainingMs / 1000.0)
                is TimerState.Beep -> "BEEP!"
                is TimerState.Recording -> String.format(Locale.US, "%.2f", effectiveElapsedMillis / 1000.0)
                is TimerState.Stopped -> String.format(Locale.US, "%.2f", timerState.totalTimeMillis / 1000.0)
            }

            val timerColor = when (timerState) {
                is TimerState.Delay -> MaterialTheme.colorScheme.tertiary
                is TimerState.Beep -> MaterialTheme.colorScheme.error
                is TimerState.Recording -> {
                    if (parTimeMillis != null && effectiveElapsedMillis > parTimeMillis) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                }
                is TimerState.Stopped -> if (timerState.isParExceeded || (parTimeMillis != null && timerState.totalTimeMillis > parTimeMillis)) {
                    MaterialTheme.colorScheme.error
                } else {
                    primaryTextColor
                }
                else -> primaryTextColor
            }

            val a11yTimerDescription = when (timerState) {
                is TimerState.Idle -> stringResource(R.string.shot_timer_ready)
                is TimerState.Delay -> "${String.format(Locale.US, "%.1f", timerState.remainingMs / 1000.0)} seconds until start"
                is TimerState.Beep -> "Start buzzer sounding"
                is TimerState.Recording -> "$displayTimeText seconds, $shotCount shots"
                is TimerState.Stopped -> "Finished: $displayTimeText seconds, $shotCount shots"
            }

            Text(
                text = displayTimeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (highVisHud) 76.sp else 64.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace
                ),
                color = timerColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.semantics { contentDescription = a11yTimerDescription }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Metric Summary Row: Shots, 1st Shot, Best Split, Avg Split
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetricItem(
                    label = stringResource(R.string.shot_timer_shots),
                    value = "$shotCount",
                    textColor = primaryTextColor
                )

                MetricItem(
                    label = stringResource(R.string.shot_timer_first_shot),
                    value = if (metrics.firstShotMs > 0) String.format(Locale.US, "%.2fs", metrics.firstShotMs / 1000.0) else "--",
                    textColor = primaryTextColor
                )

                MetricItem(
                    label = stringResource(R.string.shot_timer_best_split),
                    value = if (metrics.bestSplitMs > 0) String.format(Locale.US, "%.2fs", metrics.bestSplitMs / 1000.0) else "--",
                    textColor = MaterialTheme.colorScheme.primary
                )

                MetricItem(
                    label = stringResource(R.string.shot_timer_avg_split),
                    value = if (metrics.avgSplitMs > 0) String.format(Locale.US, "%.2fs", metrics.avgSplitMs / 1000.0) else "--",
                    textColor = primaryTextColor
                )
            }
        }
    }
}

@Composable
private fun TimerStatusBadge(
    timerState: TimerState,
    parTimeMillis: Long? = null,
    effectiveElapsedMillis: Long = 0L
) {
    val readyLabel = stringResource(R.string.shot_timer_ready)
    val standbyLabel = stringResource(R.string.shot_timer_standby)
    val beepLabel = stringResource(R.string.shot_timer_beep)
    val recordingLabel = stringResource(R.string.shot_timer_recording)
    val parExceededLabel = stringResource(R.string.shot_timer_par_exceeded)
    val overParLabel = stringResource(R.string.shot_timer_over_par)
    val finishedLabel = stringResource(R.string.shot_timer_finished)

    val (label, bgTint, textTint) = when (timerState) {
        is TimerState.Idle -> Triple(readyLabel, MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
        is TimerState.Delay -> Triple(standbyLabel, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        is TimerState.Beep -> Triple(beepLabel, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
        is TimerState.Recording -> {
            if (parTimeMillis != null && effectiveElapsedMillis > parTimeMillis) {
                Triple(parExceededLabel, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
            } else {
                Triple(recordingLabel, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
            }
        }
        is TimerState.Stopped -> {
            if (timerState.isParExceeded || (parTimeMillis != null && timerState.totalTimeMillis > parTimeMillis)) {
                Triple(overParLabel, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
            } else {
                Triple(finishedLabel, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }

    Surface(
        shape = CircleShape,
        color = bgTint
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(textTint)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = textTint,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun MetricItem(
    label: String,
    value: String,
    textColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            color = textColor
        )
    }
}

@Preview(name = "Light Mode - Idle", showBackground = true)
@Composable
private fun ShotTimerLiveDisplayIdleLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        ShotTimerLiveDisplay(
            timerState = TimerState.Idle,
            metrics = CalculateShotSplitsUseCase.SplitMetrics(0L, 0L, 0L, 0L, 0L),
            shotCount = 0,
            parTimeMillis = null,
            highVisHud = false
        )
    }
}

@Preview(name = "Dark Mode - Recording", showBackground = true)
@Composable
private fun ShotTimerLiveDisplayRecordingDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerLiveDisplay(
            timerState = TimerState.Recording(elapsedMillis = 2450L, shotCount = 3),
            metrics = CalculateShotSplitsUseCase.SplitMetrics(2450L, 1200L, 625L, 550L, 700L),
            shotCount = 3,
            parTimeMillis = 3000L,
            highVisHud = false
        )
    }
}

@Preview(name = "Dark Mode - Stopped Over Par", showBackground = true)
@Composable
private fun ShotTimerLiveDisplayStoppedOverParDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        ShotTimerLiveDisplay(
            timerState = TimerState.Stopped(totalTimeMillis = 3450L, shotCount = 5, splits = emptyList(), isParExceeded = true),
            metrics = CalculateShotSplitsUseCase.SplitMetrics(3450L, 1100L, 580L, 450L, 750L),
            shotCount = 5,
            parTimeMillis = 3000L,
            highVisHud = false
        )
    }
}

