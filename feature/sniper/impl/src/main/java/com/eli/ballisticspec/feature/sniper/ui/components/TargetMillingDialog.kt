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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDialog
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.TargetMillingPreset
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

    var isMilUnit by remember { mutableStateOf(true) }
    var measuredSubtension by remember { mutableFloatStateOf(1.5f) }

    val effectiveHeightCm = if (isCustom) {
        customHeightCmText.toFloatOrNull() ?: 76.2f
    } else {
        selectedPreset.heightCm
    }

    // Mil-Relation formula: Range (m) = (Height in cm * 10) / MIL
    // MOA formula: Range (m) = (Height in cm * 34.3775) / MOA
    val calculatedRangeMeters = if (measuredSubtension > 0.05f) {
        if (isMilUnit) {
            (effectiveHeightCm * 10f) / measuredSubtension
        } else {
            (effectiveHeightCm * 34.3775f) / measuredSubtension
        }
    } else {
        0.0f
    }

    val calculatedRangeYards = calculatedRangeMeters * 1.09361f

    BallisticSpecDialog(
        onDismissRequest = onDismissRequest,
        title = "Optical Reticle Milling Ranging",
        icon = BallisticIcons.Target,
        confirmText = "Engage Range",
        onConfirm = {
            if (calculatedRangeMeters > 10f) {
                onApplyRange(calculatedRangeMeters)
            }
            onDismissRequest()
        },
        dismissText = "Cancel",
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
                text = "Select Known Target Dimensions:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Presets Horizontal Bar
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets) { preset ->
                    FilterChip(
                        selected = !isCustom && selectedPreset.id == preset.id,
                        onClick = {
                            isCustom = false
                            selectedPreset = preset
                        },
                        label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                item {
                    FilterChip(
                        selected = isCustom,
                        onClick = { isCustom = true },
                        label = { Text("Custom", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (isCustom) {
                OutlinedTextField(
                    value = customHeightCmText,
                    onValueChange = { customHeightCmText = it },
                    label = { Text("Target Height (cm)") },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            } else {
                Text(
                    text = "Height: ${"%.1f".format(selectedPreset.heightCm)} cm (${"%.1f".format(selectedPreset.heightInches)}\") | Width: ${"%.1f".format(selectedPreset.widthCm)} cm",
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
                    text = "Measured Reticle Subtension:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(
                        selected = isMilUnit,
                        onClick = { isMilUnit = true },
                        label = { Text("MIL", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = !isMilUnit,
                        onClick = { isMilUnit = false },
                        label = { Text("MOA", style = MaterialTheme.typography.labelSmall) }
                    )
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
                    Icon(Icons.Default.Remove, contentDescription = "Decrease Subtension")
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "${"%.2f".format(measuredSubtension)} ${if (isMilUnit) "MIL" else "MOA"}",
                    style = MaterialTheme.typography.headlineSmall.withTabularDigits(),
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.width(16.dp))

                FilledTonalIconButton(
                    onClick = { measuredSubtension = (measuredSubtension + 0.1f).coerceAtMost(if (isMilUnit) 15.0f else 50.0f) }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase Subtension")
                }
            }

            Slider(
                value = measuredSubtension,
                onValueChange = { measuredSubtension = ((it * 10f).roundToInt() / 10f) },
                valueRange = 0.2f..(if (isMilUnit) 10.0f else 35.0f),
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
                        text = "ESTIMATED TARGET DISTANCE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val distDisplay = if (isMetricPreferred) {
                        "${calculatedRangeMeters.roundToInt()}m (${calculatedRangeYards.roundToInt()} yd)"
                    } else {
                        "${calculatedRangeYards.roundToInt()} yd (${calculatedRangeMeters.roundToInt()} m)"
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

