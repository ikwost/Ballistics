package com.eli.testai.shottimer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.model.TimerState
import com.eli.testai.domain.usecase.CalculateShotSplitsUseCase
import java.util.Locale

@Composable
fun ShotTimerLiveDisplay(
    timerState: TimerState,
    metrics: CalculateShotSplitsUseCase.SplitMetrics,
    shotCount: Int,
    parTimeMillis: Long?,
    highVisHud: Boolean,
    modifier: Modifier = Modifier
) {
    val containerBg = if (highVisHud) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    val primaryTextColor = if (highVisHud) {
        Color.Yellow
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)),
        color = containerBg,
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Status Header Badge
            TimerStatusBadge(timerState = timerState, parTimeMillis = parTimeMillis)

            Spacer(modifier = Modifier.height(12.dp))

            // Giant Timer Value Display
            val displayTimeText = when (timerState) {
                is TimerState.Idle -> "0.00"
                is TimerState.Delay -> String.format(Locale.US, "%.1f", timerState.remainingMs / 1000.0)
                is TimerState.Beep -> "BEEP!"
                is TimerState.Recording -> String.format(Locale.US, "%.2f", timerState.elapsedMillis / 1000.0)
                is TimerState.Stopped -> String.format(Locale.US, "%.2f", timerState.totalTimeMillis / 1000.0)
                is TimerState.Interrupted -> "ERR"
            }

            AnimatedContent(
                targetState = displayTimeText,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "TimerMainValue"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (highVisHud) 76.sp else 64.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = when (timerState) {
                        is TimerState.Delay -> MaterialTheme.colorScheme.tertiary
                        is TimerState.Beep -> Color(0xFFFF5722)
                        is TimerState.Recording -> {
                            if (parTimeMillis != null && timerState.elapsedMillis > parTimeMillis) {
                                MaterialTheme.colorScheme.error
                            } else if (highVisHud) {
                                Color(0xFF00E676)
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        }
                        is TimerState.Stopped -> if (parTimeMillis != null && metrics.totalTimeMs > parTimeMillis) {
                            MaterialTheme.colorScheme.error
                        } else {
                            primaryTextColor
                        }
                        else -> primaryTextColor
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Metric Summary Row: Shots, 1st Shot, Best Split, Avg Split
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetricItem(
                    label = "SHOTS",
                    value = "$shotCount",
                    textColor = primaryTextColor
                )

                MetricItem(
                    label = "1ST SHOT",
                    value = if (metrics.firstShotMs > 0) String.format(Locale.US, "%.2fs", metrics.firstShotMs / 1000.0) else "--",
                    textColor = primaryTextColor
                )

                MetricItem(
                    label = "BEST SPLIT",
                    value = if (metrics.bestSplitMs > 0) String.format(Locale.US, "%.2fs", metrics.bestSplitMs / 1000.0) else "--",
                    textColor = Color(0xFF00C853)
                )

                MetricItem(
                    label = "AVG SPLIT",
                    value = if (metrics.avgSplitMs > 0) String.format(Locale.US, "%.2fs", metrics.avgSplitMs / 1000.0) else "--",
                    textColor = primaryTextColor
                )
            }
        }
    }
}

@Composable
private fun TimerStatusBadge(timerState: TimerState, parTimeMillis: Long? = null) {
    val (label, bgTint, textTint) = when (timerState) {
        is TimerState.Idle -> Triple("READY", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurfaceVariant)
        is TimerState.Delay -> Triple("STANDBY", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        is TimerState.Beep -> Triple("BEEP", Color(0xFFFF5722).copy(alpha = 0.2f), Color(0xFFFF5722))
        is TimerState.Recording -> {
            if (parTimeMillis != null && timerState.elapsedMillis > parTimeMillis) {
                Triple("PAR EXCEEDED", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
            } else {
                Triple("RECORDING", Color(0xFF00E676).copy(alpha = 0.2f), Color(0xFF00E676))
            }
        }
        is TimerState.Stopped -> {
            if (timerState.isParExceeded || (parTimeMillis != null && timerState.totalTimeMillis > parTimeMillis)) {
                Triple("OVER PAR", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error)
            } else {
                Triple("FINISHED", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        is TimerState.Interrupted -> Triple("STOPPED", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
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
