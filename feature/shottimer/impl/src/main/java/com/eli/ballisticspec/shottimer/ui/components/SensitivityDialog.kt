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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSlider
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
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
    var threshold by rememberSaveable { mutableFloatStateOf(currentThreshold) }

    DisposableEffect(Unit) {
        onStartTest()
        onDispose {
            onStopTest()
        }
    }

    BallisticSpecDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.shot_timer_dialog_mic_title),
        icon = BallisticIcons.Adjust,
        message = stringResource(R.string.shot_timer_dialog_mic_desc),
        confirmText = stringResource(R.string.shot_timer_done),
        onConfirm = {
            onSelectThreshold(threshold)
            onDismiss()
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.shot_timer_trigger_threshold, threshold),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Live VU Meter Bar
            val isTriggered = liveRms >= threshold
            val meterColor = if (isTriggered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary

            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = liveRms.coerceIn(0.01f, 1.0f))
                            .height(36.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(meterColor.copy(alpha = if (isTriggered) 0.85f else 0.4f))
                    )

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
                                .background(MaterialTheme.colorScheme.error)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.shot_timer_live_rms, liveRms),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isTriggered) {
                            Text(
                                text = stringResource(R.string.shot_timer_trigger_indicator),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            BallisticSpecSlider(
                value = threshold,
                onValueChange = {
                    threshold = it
                    onSelectThreshold(it)
                },
                valueRange = 0.20f..0.99f,
                label = stringResource(R.string.shot_timer_sensitivity_label),
                valueFormatter = { String.format(Locale.US, "%.2f", it) }
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun SensitivityDialogLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        SensitivityDialog(
            currentThreshold = 0.80f,
            liveRms = 0.35f,
            onSelectThreshold = {},
            onStartTest = {},
            onStopTest = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode - Triggered", showBackground = true)
@Composable
private fun SensitivityDialogTriggeredDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        SensitivityDialog(
            currentThreshold = 0.65f,
            liveRms = 0.85f,
            onSelectThreshold = {},
            onStartTest = {},
            onStopTest = {},
            onDismiss = {}
        )
    }
}

