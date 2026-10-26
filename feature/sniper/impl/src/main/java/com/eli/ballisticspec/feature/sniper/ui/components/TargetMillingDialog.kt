package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.TargetMillingPreset
import com.eli.ballisticspec.core.model.isMilFamily
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TargetMillingDialog(
    onDismissRequest: () -> Unit,
    onApplyRange: (distanceMeters: Float) -> Unit,
    isMetricPreferred: Boolean = false,
    modifier: Modifier = Modifier
) {
    val presets = remember { TargetMillingPreset.STANDARD_PRESETS }
    var selectedPreset by remember { mutableStateOf(presets[0]) }
    var customHeightCmText by remember { mutableStateOf("76.2") }
    var isCustom by remember { mutableStateOf(false) }

    var selectedUnit by remember { mutableStateOf(AngularCorrectionUnit.MIL) }
    var measuredSubtension by remember { mutableFloatStateOf(1.5f) }

    val calculatedRangeMeters = calculateTargetMillingRange(
        customHeightCmText, isCustom, selectedPreset.heightCm, measuredSubtension, selectedUnit
    )

    val calculatedRangeYards = calculatedRangeMeters * 1.09361f


    fun roundedRangeLabel(value: Float, promotedValue: Double = value.toDouble()): String {
        if (!calculatedRangeMeters.isFinite() || calculatedRangeMeters <= 0f) return "—"
        return if (value.isFinite() && value.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
            value.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.3e", promotedValue)
        }
    }
    val metersLabel = roundedRangeLabel(calculatedRangeMeters)
    val yardsLabel = roundedRangeLabel(calculatedRangeYards, calculatedRangeMeters.toDouble() * 1.09361)

    BallisticSpecDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.tools_milling_title),
        icon = BallisticIcons.Target,
        confirmText = stringResource(R.string.milling_engage_range),
        onConfirm = {
            if (calculatedRangeMeters.isFinite() && calculatedRangeMeters > 10f) {
                onApplyRange(calculatedRangeMeters)
            }
            onDismissRequest()
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = onDismissRequest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.milling_select_dimensions),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Presets Horizontal Bar
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets, key = { it.id }) { preset ->
                    val presetName = when (preset.id) {
                        "ipsc_full" -> stringResource(R.string.milling_preset_ipsc_full)
                        "ipsc_a" -> stringResource(R.string.milling_preset_ipsc_a)
                        "gong_12" -> stringResource(R.string.milling_preset_gong_12)
                        "gong_10" -> stringResource(R.string.milling_preset_gong_10)
                        "nato_e" -> stringResource(R.string.milling_preset_nato_e)
                        "tank_trap" -> stringResource(R.string.milling_preset_tank_trap)
                        else -> preset.name
                    }
                    FilterChip(
                        selected = !isCustom && selectedPreset.id == preset.id,
                        onClick = {
                            isCustom = false
                            selectedPreset = preset
                        },
                        label = { Text(presetName, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                item {
                    FilterChip(
                        selected = isCustom,
                        onClick = { isCustom = true },
                        label = { Text(stringResource(R.string.shot_timer_tab_custom), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (isCustom) {
                OutlinedTextField(
                    value = customHeightCmText,
                    onValueChange = { customHeightCmText = it },
                    label = { Text(stringResource(R.string.milling_target_height)) },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.milling_dimensions_format,
                        "%.1f".format(selectedPreset.heightCm),
                        "%.1f".format(selectedPreset.heightInches),
                        "%.1f".format(selectedPreset.widthCm)
                    ),
                    style = MaterialTheme.typography.bodySmall.withTabularDigits(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Subtension Unit Toggle (MIL vs MOA)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.milling_measured_subtension),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val millingUnits = remember { listOf(AngularCorrectionUnit.MIL, AngularCorrectionUnit.MOA) }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    millingUnits.forEach { unit ->
                        FilterChip(
                            selected = selectedUnit == unit,
                            onClick = { selectedUnit = unit },
                            label = { Text(unit.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            // Subtension Readout & Micro-Steppers
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                FilledTonalIconButton(
                    onClick = { measuredSubtension = (measuredSubtension - 0.1f).coerceAtLeast(0.1f) }
                ) {
                    Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.milling_decrease_subtension_cd))
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = stringResource(R.string.milling_subtension_readout_format, measuredSubtension, selectedUnit.name),
                    style = MaterialTheme.typography.headlineSmall.withTabularDigits(),
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.width(16.dp))

                FilledTonalIconButton(
                    onClick = { measuredSubtension = (measuredSubtension + 0.1f).coerceAtMost(if (selectedUnit.isMilFamily) 15.0f else 50.0f) }
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.milling_increase_subtension_cd))
                }
            }

            Slider(
                value = measuredSubtension,
                onValueChange = { measuredSubtension = ((it * 10f).roundToInt() / 10f) },
                valueRange = 0.2f..(if (selectedUnit.isMilFamily) 10.0f else 35.0f),
                modifier = Modifier.fillMaxWidth()
            )

            // Calculated Distance Result Card
            BallisticSpecCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.milling_estimated_distance),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val distDisplay = if (isMetricPreferred) {
                        "${metersLabel}m (${yardsLabel} yd)"
                    } else {
                        "${yardsLabel} yd (${metersLabel} m)"
                    }
                    Text(
                        text = distDisplay,
                        style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}


internal fun calculateTargetMillingRange(
    customHeightCmText: String,
    isCustom: Boolean,
    presetHeightCm: Float,
    measuredSubtension: Float,
    unit: AngularCorrectionUnit
): Float {
    val effectiveHeightCm = if (isCustom) customHeightCmText.toDoubleOrNull() else presetHeightCm.toDouble()
    if (effectiveHeightCm == null || !effectiveHeightCm.isFinite() || effectiveHeightCm <= 0.0 ||
        !measuredSubtension.isFinite() || measuredSubtension <= 0.05f
    ) return Float.NaN

    // Retain the declared MIL and rounded MOA angular relations in metres.
    val factor = if (unit.isMilFamily) 10.0 else 34.3775
    val numerator = effectiveHeightCm * factor
    if (!numerator.isFinite() || numerator <= 0.0) return Float.NaN
    val rangeMeters = numerator / measuredSubtension.toDouble()
    if (!rangeMeters.isFinite() || rangeMeters <= 0.0) return Float.NaN
    val representedMeters = rangeMeters.toFloat()
    if (!representedMeters.isFinite() || representedMeters <= 0f) return Float.NaN
    if (!isCustom) {
        // Preserve ordinary stored-preset Float arithmetic after validation; promote unsafe intermediates.
        val factorFloat = if (unit.isMilFamily) 10f else 34.3775f
        val presetRangeMeters = (presetHeightCm * factorFloat) / measuredSubtension
        if (presetRangeMeters.isFinite() && presetRangeMeters > 0f) return presetRangeMeters
    }
    return representedMeters
}

@Deprecated(
    "Use calculateTargetMillingRange with AngularCorrectionUnit",
    ReplaceWith("calculateTargetMillingRange(customHeightCmText, isCustom, presetHeightCm, measuredSubtension, if (isMilUnit) AngularCorrectionUnit.MIL else AngularCorrectionUnit.MOA)")
)
internal fun calculateTargetMillingRange(
    customHeightCmText: String,
    isCustom: Boolean,
    presetHeightCm: Float,
    measuredSubtension: Float,
    isMilUnit: Boolean
): Float = calculateTargetMillingRange(
    customHeightCmText,
    isCustom,
    presetHeightCm,
    measuredSubtension,
    if (isMilUnit) AngularCorrectionUnit.MIL else AngularCorrectionUnit.MOA
)
