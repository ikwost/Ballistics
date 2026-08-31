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
import com.eli.testai.core.model.RangeEnvironment

@Composable
fun RangeEnvDialog(
    currentEnv: RangeEnvironment,
    onSelectEnv: (RangeEnvironment) -> Unit,
    onDismiss: () -> Unit
) {
    val environments = listOf(
        RangeEnvironment.OUTDOOR_FAST to stringResource(R.string.shot_timer_env_outdoor),
        RangeEnvironment.INDOOR_REVERB to stringResource(R.string.shot_timer_env_indoor),
        RangeEnvironment.SUPPRESSED_22LR to stringResource(R.string.shot_timer_env_suppressed)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.shot_timer_range_env_title), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                environments.forEach { (env, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = env == currentEnv,
                                onClick = {
                                    onSelectEnv(env)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = env == currentEnv,
                            onClick = {
                                onSelectEnv(env)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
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

