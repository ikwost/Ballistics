package com.eli.testai.shottimer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.model.StartDelayMode

@Composable
fun DelayModeDialog(
    currentMode: StartDelayMode,
    onSelectMode: (StartDelayMode) -> Unit,
    onDismiss: () -> Unit
) {
    val modes = listOf(
        StartDelayMode.RANDOM_1_3S to stringResource(R.string.shot_timer_delay_random),
        StartDelayMode.FIXED_2S to stringResource(R.string.shot_timer_delay_2s),
        StartDelayMode.FIXED_3S to stringResource(R.string.shot_timer_delay_3s),
        StartDelayMode.INSTANT_0S to stringResource(R.string.shot_timer_delay_instant)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.shot_timer_start_delay_title), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                modes.forEach { (mode, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = mode == currentMode,
                                onClick = {
                                    onSelectMode(mode)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = mode == currentMode,
                            onClick = {
                                onSelectMode(mode)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

