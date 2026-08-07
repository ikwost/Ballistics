package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.AmmoTrajectoryPreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TrajectoryUnitSystem
import com.eli.testai.ui.ballistics.BallisticTableUiAction
import com.eli.testai.ui.ballistics.BallisticTableUiState
import com.eli.testai.ui.target.components.CustomValueDialog
import kotlin.math.roundToInt

@Composable
fun BallisticTableSetupCard(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var unitMenuExpanded by remember { mutableStateOf(false) }
    var caliberMenuExpanded by remember { mutableStateOf(false) }
    var riserMenuExpanded by remember { mutableStateOf(false) }
    var zeroDistanceMenuExpanded by remember { mutableStateOf(false) }

    var showCustomZeroDialog by remember { mutableStateOf(false) }
    var showCustomRiserDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Ammunition & Rifle Parameters",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Row 1: Unit System & Zero Distance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ParameterDropdownField(
                    label = stringResource(R.string.unit_system),
                    valueText = if (state.isMetric) "Metric (m / cm)" else "Imperial (yd / in)",
                    expanded = unitMenuExpanded,
                    onExpandedChange = { unitMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    TrajectoryUnitSystem.entries.forEach { unitSys ->
                        DropdownMenuItem(
                            text = { Text(unitSys.displayName) },
                            onClick = {
                                onAction(BallisticTableUiAction.ToggleUnitSystem(unitSys))
                                unitMenuExpanded = false
                            }
                        )
                    }
                }

                ParameterDropdownField(
                    label = stringResource(R.string.zero_distance),
                    valueText = "${state.params.zeroDistance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                    expanded = zeroDistanceMenuExpanded,
                    onExpandedChange = { zeroDistanceMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    listOf(25f, 50f, 100f, 200f, 300f, 500f).forEach { zeroDist ->
                        DropdownMenuItem(
                            text = { Text("Zero @ ${zeroDist.toInt()} ${state.unitSystem.distanceUnitSymbol}") },
                            onClick = {
                                onAction(BallisticTableUiAction.UpdateZeroDistance(zeroDist))
                                zeroDistanceMenuExpanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Custom...", color = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            zeroDistanceMenuExpanded = false
                            showCustomZeroDialog = true
                        }
                    )
                }
            }

            // Row 2: Caliber Preset & Optic Riser Mount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ParameterDropdownField(
                    label = stringResource(R.string.ammo_preset),
                    valueText = state.params.ammoPreset.displayName,
                    expanded = caliberMenuExpanded,
                    onExpandedChange = { caliberMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    AmmoTrajectoryPreset.entries.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.displayName) },
                            onClick = {
                                onAction(BallisticTableUiAction.SelectAmmoPreset(preset))
                                caliberMenuExpanded = false
                            }
                        )
                    }
                }

                ParameterDropdownField(
                    label = stringResource(R.string.riser_height),
                    valueText = if (state.params.riserHeightInches == 0f) "Absent (0.0\")" else "+${state.params.riserHeightInches}\"",
                    expanded = riserMenuExpanded,
                    onExpandedChange = { riserMenuExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    RiserPreset.PRESETS.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.label) },
                            onClick = {
                                onAction(BallisticTableUiAction.UpdateRiserHeight(preset.heightInches))
                                riserMenuExpanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Custom...", color = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            riserMenuExpanded = false
                            showCustomRiserDialog = true
                        }
                    )
                }
            }

            if (showCustomZeroDialog) {
                CustomValueDialog(
                    title = "Custom Zero Distance (${state.unitSystem.distanceUnitSymbol})",
                    label = "Zero distance",
                    currentValue = state.params.zeroDistance.toInt().toString(),
                    onDismiss = { showCustomZeroDialog = false },
                    onApply = { value ->
                        onAction(BallisticTableUiAction.UpdateZeroDistance(value.toInt().toFloat()))
                    },
                    validate = { value ->
                        when {
                            value < 1f -> "Minimum 1"
                            value > 2000f -> "Maximum 2000"
                            else -> null
                        }
                    },
                    keyboardType = KeyboardType.Number
                )
            }

            if (showCustomRiserDialog) {
                CustomValueDialog(
                    title = "Custom Optic Riser (inches)",
                    label = "Riser height",
                    currentValue = state.params.riserHeightInches.toString(),
                    onDismiss = { showCustomRiserDialog = false },
                    onApply = { rawVal ->
                        val rounded = (rawVal * 100f).roundToInt() / 100f
                        onAction(BallisticTableUiAction.UpdateRiserHeight(rounded))
                    },
                    validate = { value ->
                        when {
                            value < 0f -> "Must be 0 or greater"
                            value > 3.0f -> "Maximum 3.0 inches"
                            else -> null
                        }
                    },
                    keyboardType = KeyboardType.Decimal
                )
            }

            // Row 3: Muzzle Velocity & BC Edit Row
            var velocityInput by remember(state.params.muzzleVelocityMps) {
                mutableStateOf("%.0f".format(state.params.muzzleVelocityMps))
            }
            var bcInput by remember(state.params.ballisticCoefficientG1) {
                mutableStateOf("%.3f".format(state.params.ballisticCoefficientG1))
            }

            val velocityError = remember(velocityInput) {
                val sanitized = velocityInput.trim().replace(',', '.')
                val v = sanitized.toFloatOrNull()
                when {
                    velocityInput.isBlank() -> "Required"
                    v == null || v.isNaN() || v.isInfinite() -> "Invalid"
                    v < 50f -> "Min 50 m/s"
                    v > 2000f -> "Max 2000 m/s"
                    else -> null
                }
            }

            val bcError = remember(bcInput) {
                val sanitized = bcInput.trim().replace(',', '.')
                val bc = sanitized.toFloatOrNull()
                when {
                    bcInput.isBlank() -> "Required"
                    bc == null || bc.isNaN() || bc.isInfinite() -> "Invalid"
                    bc < 0.01f -> "Min 0.01"
                    bc > 1.50f -> "Max 1.50"
                    else -> null
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = velocityInput,
                    onValueChange = { input ->
                        velocityInput = input
                        val sanitized = input.trim().replace(',', '.')
                        val v = sanitized.toFloatOrNull()
                        if (v != null && !v.isNaN() && !v.isInfinite() && v in 50f..2000f) {
                            onAction(BallisticTableUiAction.UpdateMuzzleVelocity(v))
                        }
                    },
                    label = { Text(stringResource(R.string.muzzle_velocity)) },
                    isError = velocityError != null,
                    supportingText = velocityError?.let { { Text(it) } },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    singleLine = true
                )

                OutlinedTextField(
                    value = bcInput,
                    onValueChange = { input ->
                        bcInput = input
                        val sanitized = input.trim().replace(',', '.')
                        val bc = sanitized.toFloatOrNull()
                        if (bc != null && !bc.isNaN() && !bc.isInfinite() && bc in 0.01f..1.50f) {
                            onAction(BallisticTableUiAction.UpdateBallisticCoefficient(bc))
                        }
                    },
                    label = { Text(stringResource(R.string.ballistic_coefficient)) },
                    isError = bcError != null,
                    supportingText = bcError?.let { { Text(it) } },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    singleLine = true
                )
            }
        }
    }
}
