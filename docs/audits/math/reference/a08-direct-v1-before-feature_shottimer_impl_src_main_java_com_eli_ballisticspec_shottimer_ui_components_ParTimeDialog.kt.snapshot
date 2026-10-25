package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecChip
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme
import java.util.Locale

@Composable
fun ParTimeDialog(
    currentParTimeMillis: Long?,
    onSelectParTime: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var textValue by rememberSaveable {
        mutableStateOf(if (currentParTimeMillis != null) String.format(Locale.US, "%.2f", currentParTimeMillis / 1000.0) else "")
    }

    val presets = listOf(1.5, 2.0, 2.5, 3.0, 4.0, 5.0)

    BallisticSpecDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.shot_timer_par_title),
        icon = BallisticIcons.Tune,
        message = stringResource(R.string.shot_timer_par_desc),
        confirmText = stringResource(R.string.shot_timer_apply),
        onConfirm = {
            val cleaned = textValue.replace(',', '.').trim()
            val parsed = cleaned.toDoubleOrNull()
            val parMs = if (parsed != null && parsed > 0.0) (parsed * 1000).toLong() else null
            onSelectParTime(parMs)
            onDismiss()
        },
        dismissText = stringResource(R.string.shot_timer_disable_par),
        onDismiss = {
            onSelectParTime(null)
            onDismiss()
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            BallisticSpecTextField(
                value = textValue,
                onValueChange = { textValue = it },
                label = stringResource(R.string.shot_timer_par_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.shot_timer_par_presets),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    BallisticSpecChip(
                        label = "${preset}s",
                        onClick = { textValue = String.format(Locale.US, "%.1f", preset) },
                        isSelected = textValue == String.format(Locale.US, "%.1f", preset)
                    )
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun ParTimeDialogLightPreview() {
    TestAiTheme(darkTheme = false) {
        ParTimeDialog(
            currentParTimeMillis = 2500L,
            onSelectParTime = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun ParTimeDialogDarkPreview() {
    TestAiTheme(darkTheme = true) {
        ParTimeDialog(
            currentParTimeMillis = null,
            onSelectParTime = {},
            onDismiss = {}
        )
    }
}

