package com.eli.testai.feature.sniper.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eli.testai.core.model.TargetMillingPreset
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

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = "Optical Reticle Milling Ranging",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select Known Target Dimensions:",
                    style = MaterialTheme.typography.labelMedium,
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
                            label = { Text(preset.name, fontSize = 12.sp) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = isCustom,
                            onClick = { isCustom = true },
                            label = { Text("Custom", fontSize = 12.sp) }
                        )
                    }
                }

                if (isCustom) {
                    OutlinedTextField(
                        value = customHeightCmText,
                        onValueChange = { customHeightCmText = it },
                        label = { Text("Target Height (cm)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                } else {
                    Text(
                        text = "Height: ${"%.1f".format(selectedPreset.heightCm)} cm (${"%.1f".format(selectedPreset.heightInches)}\") | Width: ${"%.1f".format(selectedPreset.widthCm)} cm",
                        style = MaterialTheme.typography.bodySmall,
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
                            label = { Text("MIL") }
                        )
                        FilterChip(
                            selected = !isMilUnit,
                            onClick = { isMilUnit = false },
                            label = { Text("MOA") }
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
                        style = MaterialTheme.typography.headlineSmall,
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ESTIMATED TARGET DISTANCE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isMetricPreferred) {
                                "${calculatedRangeMeters.roundToInt()} METERS (${calculatedRangeYards.roundToInt()} YARDS)"
                            } else {
                                "${calculatedRangeYards.roundToInt()} YARDS (${calculatedRangeMeters.roundToInt()} METERS)"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (calculatedRangeMeters > 10f) {
                        onApplyRange(calculatedRangeMeters)
                    }
                    onDismissRequest()
                }
            ) {
                Text("Engage at this Range")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    )
}
