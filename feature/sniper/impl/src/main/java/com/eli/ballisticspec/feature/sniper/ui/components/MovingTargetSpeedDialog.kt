package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import java.util.Locale

/**
 * Moving Target Speed Estimator widget using reticle subtension crossing time.
 *
 * Formula:
 * v_target = (R * (Δθ / 1000)) / (Δt * sin(θ_heading))
 */
@Composable
fun MovingTargetSpeedDialog(
    targetDistanceMeters: Float,
    isStopwatchRunning: Boolean,
    elapsedSeconds: Float,
    subtensionValue: Float,
    estimatedSpeedMps: Float,
    isMetric: Boolean,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onSubtensionChanged: (Float) -> Unit,
    onApplySpeed: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    MovingTargetSpeedDialogContent(targetDistanceMeters, isStopwatchRunning, elapsedSeconds,
        subtensionValue, estimatedSpeedMps, isMetric, onToggleStopwatch, onResetStopwatch,
        onSubtensionChanged, onApplySpeed, onDismiss, AngularCorrectionUnit.MIL, modifier)
}

@Composable
internal fun MovingTargetSpeedDialogContent(
    targetDistanceMeters: Float,
    isStopwatchRunning: Boolean,
    elapsedSeconds: Float,
    subtensionValue: Float,
    estimatedSpeedMps: Float,
    isMetric: Boolean,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onSubtensionChanged: (Float) -> Unit,
    onApplySpeed: () -> Unit,
    onDismiss: () -> Unit,
    angularUnit: AngularCorrectionUnit?,
    modifier: Modifier = Modifier
) {
    val estimateAvailable = targetDistanceMeters.isFinite() && targetDistanceMeters > 0f &&
        subtensionValue.isFinite() && subtensionValue > 0f && elapsedSeconds.isFinite() &&
        elapsedSeconds > 0.05f && estimatedSpeedMps.isFinite() && estimatedSpeedMps > 0f &&
        (angularUnit == AngularCorrectionUnit.MIL || angularUnit == AngularCorrectionUnit.MOA)
    // Preserve ordinary Float conversion/rounding; promote only overflowed display products.
    val mphFloat = estimatedSpeedMps * 2.23694f
    val kphFloat = estimatedSpeedMps * 3.6f
    val speedMph = if (mphFloat.isFinite()) mphFloat.toDouble() else estimatedSpeedMps.toDouble() * 2.23694f.toDouble()
    val speedKph = if (kphFloat.isFinite()) kphFloat.toDouble() else estimatedSpeedMps.toDouble() * 3.6f.toDouble()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.tools_moving_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.moving_target_instructions),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Subtension Marks Slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.moving_target_observed_subtension),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (subtensionValue.isFinite() &&
                                (angularUnit == AngularCorrectionUnit.MIL || angularUnit == AngularCorrectionUnit.MOA)) String.format(Locale.US,
                                stringResource(if (angularUnit == AngularCorrectionUnit.MOA) R.string.format_moa_val else R.string.format_mil_val),
                                subtensionValue) else "—",
                            style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = if (subtensionValue.isFinite()) subtensionValue.coerceIn(0.5f, 10.0f) else 0.5f,
                        onValueChange = onSubtensionChanged,
                        valueRange = 0.5f..10.0f,
                        steps = 18,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Stopwatch Display and Controls
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (elapsedSeconds.isFinite()) String.format(Locale.US, "%.2f s", elapsedSeconds) else "—",
                        style = MaterialTheme.typography.displaySmall.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = if (isStopwatchRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onToggleStopwatch
                        ) {
                            Icon(
                                imageVector = if (isStopwatchRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = if (isStopwatchRunning) stringResource(R.string.tools_stop) else stringResource(R.string.shot_timer_start)
                            )
                            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                            Text(if (isStopwatchRunning) stringResource(R.string.tools_stop) else stringResource(R.string.shot_timer_start))
                        }

                        OutlinedButton(
                            onClick = onResetStopwatch,
                            enabled = elapsedSeconds > 0f && !isStopwatchRunning
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = stringResource(R.string.shot_timer_reset))
                            Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                            Text(stringResource(R.string.shot_timer_reset))
                        }
                    }
                }

                // Estimated Speed Output
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.moving_target_estimated_speed),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (!estimateAvailable) "—" else if (isMetric) {
                            String.format(Locale.US, "%.1f m/s (%.1f km/h)", estimatedSpeedMps, speedKph)
                        } else {
                            String.format(Locale.US, "%.1f mph (%.1f m/s)", speedMph, estimatedSpeedMps)
                        },
                        style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onApplySpeed,
                enabled = estimateAvailable && !isStopwatchRunning && estimatedSpeedMps > 0.1f
            ) {
                Text(stringResource(R.string.moving_target_apply_lead), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.shot_timer_close))
            }
        },
        modifier = modifier
    )
}
