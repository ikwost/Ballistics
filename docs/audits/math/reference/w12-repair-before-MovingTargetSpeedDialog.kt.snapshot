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
    val speedMph = estimatedSpeedMps * 2.23694f
    val speedKph = estimatedSpeedMps * 3.6f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Moving Target Speed Estimator",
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
                    text = "Track a target moving across reticle subtension marks. Start when the target touches the first mark, stop when it reaches the second mark.",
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
                            text = "Observed Subtension",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f MIL / MOA", subtensionValue),
                            style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = subtensionValue,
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
                        text = String.format(Locale.US, "%.2f s", elapsedSeconds),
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
                                contentDescription = if (isStopwatchRunning) "Stop" else "Start"
                            )
                            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                            Text(if (isStopwatchRunning) "STOP" else "START")
                        }

                        OutlinedButton(
                            onClick = onResetStopwatch,
                            enabled = elapsedSeconds > 0f && !isStopwatchRunning
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reset")
                            Spacer(modifier = Modifier.padding(horizontal = 2.dp))
                            Text("RESET")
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
                        text = "ESTIMATED TARGET SPEED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isMetric) {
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
                enabled = estimatedSpeedMps > 0.1f
            ) {
                Text("Apply to Target Lead", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        modifier = modifier
    )
}
