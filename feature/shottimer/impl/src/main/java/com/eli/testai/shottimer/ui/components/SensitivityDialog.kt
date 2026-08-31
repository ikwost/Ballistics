package com.eli.testai.shottimer.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import java.util.Locale

@Composable
fun SensitivityDialog(
    currentThreshold: Float,
    liveRms: Float,
    onSelectThreshold: (Float) -> Unit,
    onStartTest: () -> Unit,
    onStopTest: () -> Unit,
    onDismiss: () -> Unit
) {
    var threshold by remember { mutableFloatStateOf(currentThreshold) }

    DisposableEffect(Unit) {
        onStartTest()
        onDispose {
            onStopTest()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = BallisticIcons.Adjust,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.shot_timer_dialog_mic_title), fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = String.format(Locale.US, "Trigger Threshold: %.2f", threshold),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.shot_timer_dialog_mic_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Live VU Meter Bar
                val isTriggered = liveRms >= threshold
                val meterColor = if (isTriggered) Color(0xFF00E676) else MaterialTheme.colorScheme.primary

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Ambient / live level fill
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = liveRms.coerceIn(0.01f, 1.0f))
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(meterColor.copy(alpha = if (isTriggered) 0.85f else 0.4f))
                        )

                        // Threshold Indicator Line
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = threshold.coerceIn(0.01f, 0.99f))
                                .height(36.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(3.dp)
                                    .height(36.dp)
                                    .background(Color.Red)
                            )
                        }

                        // Text overlay
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LIVE: " + String.format(Locale.US, "%.2f", liveRms),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isTriggered) Color.Black else MaterialTheme.colorScheme.onSurface
                            )
                            if (isTriggered) {
                                Text(
                                    text = stringResource(R.string.shot_timer_trigger_indicator),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF007E33)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Slider(
                    value = threshold,
                    onValueChange = {
                        threshold = it
                        onSelectThreshold(it)
                    },
                    valueRange = 0.20f..0.99f,
                    steps = 15
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSelectThreshold(threshold)
                onDismiss()
            }) {
                Text(stringResource(R.string.shot_timer_done))
            }
        }
    )
}

