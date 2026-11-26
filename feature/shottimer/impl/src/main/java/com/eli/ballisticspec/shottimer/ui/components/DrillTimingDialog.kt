package com.eli.ballisticspec.shottimer.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecChip
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.ui.mapper.displayNameRes
import com.eli.ballisticspec.shottimer.ui.state.DrillTimingMode
import java.util.Locale

@Composable
fun DrillTimingDialog(
    drillPreset: DrillPreset,
    currentTimingMode: DrillTimingMode,
    currentParTimeMillis: Long?,
    currentStageTimeLimitMillis: Long?,
    onSelectTiming: (DrillTimingMode, Long?, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedMode by rememberSaveable { mutableStateOf(currentTimingMode) }
    var parText by rememberSaveable {
        mutableStateOf(currentParTimeMillis?.let(::formatParSeconds) ?: "")
    }
    var limitText by rememberSaveable {
        mutableStateOf(currentStageTimeLimitMillis?.let(::formatParSeconds) ?: "")
    }

    val parPresets = listOf(1.5, 2.0, 2.5, 3.0, 4.0, 5.0)
    val limitPresets = listOf(5.0, 10.0, 15.0, 30.0)
    val offLabel = stringResource(R.string.shot_timer_chip_off)

    val parsedPar = if (parText.isBlank()) null else parseParMillis(parText)
    val parsedLimit = if (limitText.isBlank()) null else parseParMillis(limitText)
    val parError = if (parText.isNotBlank() && parsedPar == null) stringResource(R.string.err_invalid_number) else null
    val limitError = if (limitText.isNotBlank() && parsedLimit == null) stringResource(R.string.err_invalid_number) else null
    val isCustomValid = (parText.isBlank() || parsedPar != null) && (limitText.isBlank() || parsedLimit != null)
    val hasConflict = selectedMode == DrillTimingMode.CUSTOM &&
        parsedPar != null &&
        parsedLimit != null &&
        (parsedLimit <= parsedPar || (parsedLimit - parsedPar) <= 300L)

    BallisticSpecDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.shot_timer_timing_title),
        icon = BallisticIcons.Tune,
        message = if (selectedMode == DrillTimingMode.PRESET_DEFAULT) {
            stringResource(R.string.shot_timer_timing_desc)
        } else null,
        confirmText = stringResource(R.string.shot_timer_apply),
        confirmEnabled = selectedMode == DrillTimingMode.PRESET_DEFAULT || isCustomValid,
        onConfirm = confirm@{
            if (selectedMode == DrillTimingMode.PRESET_DEFAULT) {
                onSelectTiming(
                    DrillTimingMode.PRESET_DEFAULT,
                    drillPreset.defaultParMs,
                    drillPreset.defaultStageTimeLimitMs
                )
            } else {
                val resolvedPar = if (parText.isBlank()) null else parseParMillis(parText) ?: return@confirm
                val resolvedLimit = if (limitText.isBlank()) null else parseParMillis(limitText) ?: return@confirm
                onSelectTiming(DrillTimingMode.CUSTOM, resolvedPar, resolvedLimit)
            }
            onDismiss()
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BallisticSpecChip(
                    label = stringResource(R.string.shot_timer_timing_mode_builtin),
                    onClick = { selectedMode = DrillTimingMode.PRESET_DEFAULT },
                    isSelected = selectedMode == DrillTimingMode.PRESET_DEFAULT
                )
                BallisticSpecChip(
                    label = stringResource(R.string.shot_timer_timing_mode_custom),
                    onClick = { selectedMode = DrillTimingMode.CUSTOM },
                    isSelected = selectedMode == DrillTimingMode.CUSTOM
                )
            }

            if (selectedMode == DrillTimingMode.PRESET_DEFAULT) {
                val builtInParText = drillPreset.defaultParMs
                    ?.let { "${formatParSeconds(it)}s" }
                    ?: offLabel
                val builtInLimitText = drillPreset.defaultStageTimeLimitMs
                    ?.let { "${formatParSeconds(it)}s" }
                    ?: offLabel

                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(drillPreset.displayNameRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.shot_timer_timing_builtin_par_format, builtInParText),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = stringResource(R.string.shot_timer_timing_builtin_limit_format, builtInLimitText),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                if (hasConflict && parsedPar != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shot_timer_timing_conflict_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(
                                onClick = {
                                    val safeLimit = if (parsedPar <= Long.MAX_VALUE - 1000L) {
                                        parsedPar + 1000L
                                    } else {
                                        Long.MAX_VALUE
                                    }
                                    limitText = formatParSeconds(safeLimit)
                                }
                            ) {
                                Text(text = stringResource(R.string.shot_timer_timing_conflict_fix))
                            }
                        }
                    }
                }

                BallisticSpecTextField(
                    value = parText,
                    onValueChange = { parText = it },
                    label = stringResource(R.string.shot_timer_par_label),
                    errorText = parError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BallisticSpecChip(
                        label = offLabel,
                        onClick = { parText = "" },
                        isSelected = parText.isBlank()
                    )
                    parPresets.forEach { preset ->
                        val presetMs = kotlin.math.round(preset * 1000.0).toLong()
                        val formatted = formatParSeconds(presetMs)
                        BallisticSpecChip(
                            label = stringResource(R.string.shot_timer_par_seconds_chip_format, preset),
                            onClick = { parText = formatted },
                            isSelected = parsedPar != null && parsedPar == presetMs
                        )
                    }
                }

                BallisticSpecTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = stringResource(R.string.shot_timer_time_limit_label),
                    errorText = limitError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BallisticSpecChip(
                        label = offLabel,
                        onClick = { limitText = "" },
                        isSelected = limitText.isBlank()
                    )
                    limitPresets.forEach { preset ->
                        val presetMs = kotlin.math.round(preset * 1000.0).toLong()
                        val formatted = formatParSeconds(presetMs)
                        BallisticSpecChip(
                            label = stringResource(R.string.shot_timer_time_limit_chip_format, formatted),
                            onClick = { limitText = formatted },
                            isSelected = parsedLimit != null && parsedLimit == presetMs
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Built-in", showBackground = true)
@Composable
private fun DrillTimingDialogBuiltInLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        DrillTimingDialog(
            drillPreset = DrillPreset.STEEL_CHALLENGE,
            currentTimingMode = DrillTimingMode.PRESET_DEFAULT,
            currentParTimeMillis = 3500L,
            currentStageTimeLimitMillis = 30_000L,
            onSelectTiming = { _, _, _ -> },
            onDismiss = {}
        )
    }
}

@Preview(name = "Dark Custom Conflict", showBackground = true)
@Composable
private fun DrillTimingDialogCustomConflictDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        DrillTimingDialog(
            drillPreset = DrillPreset.BILL_DRILL,
            currentTimingMode = DrillTimingMode.CUSTOM,
            currentParTimeMillis = 3000L,
            currentStageTimeLimitMillis = 3100L,
            onSelectTiming = { _, _, _ -> },
            onDismiss = {}
        )
    }
}
