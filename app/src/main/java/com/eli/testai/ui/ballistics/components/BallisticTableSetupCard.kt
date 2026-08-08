package com.eli.testai.ui.ballistics.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.eli.testai.ui.components.picker.ParameterExplanations
import kotlin.math.roundToInt

@Composable
fun BallisticTableSetupCard(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val zeroDistances = listOf(25f, 50f, 100f, 200f, 300f, 500f)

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
                    options = TrajectoryUnitSystem.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(BallisticTableUiAction.ToggleUnitSystem(it)) },
                    explanation = ParameterExplanations.UNIT_SYSTEM,
                    modifier = Modifier.weight(1f)
                )

                ParameterDropdownField(
                    label = stringResource(R.string.zero_distance),
                    valueText = "${state.params.zeroDistance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                    options = zeroDistances,
                    optionLabel = { "${it.toInt()} ${state.unitSystem.distanceUnitSymbol}" },
                    onOptionSelected = { onAction(BallisticTableUiAction.UpdateZeroDistance(it)) },
                    customInputLabel = "Zero Distance (${state.unitSystem.distanceUnitSymbol})",
                    customCurrentValue = state.params.zeroDistance.toInt().toString(),
                    onApplyCustom = { value -> onAction(BallisticTableUiAction.UpdateZeroDistance(value)) },
                    customValidate = { value ->
                        when {
                            value < 1f -> "Minimum 1"
                            value > 2000f -> "Maximum 2000"
                            else -> null
                        }
                    },
                    explanation = ParameterExplanations.ZERO_DISTANCE,
                    modifier = Modifier.weight(1f)
                )
            }

            // Row 2: Caliber Preset & Optic Riser Mount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ParameterDropdownField(
                    label = stringResource(R.string.ammo_preset),
                    valueText = state.params.ammoPreset.displayName,
                    options = AmmoTrajectoryPreset.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(BallisticTableUiAction.SelectAmmoPreset(it)) },
                    explanation = ParameterExplanations.AMMO_PRESET,
                    modifier = Modifier.weight(1f)
                )

                ParameterDropdownField(
                    label = stringResource(R.string.riser_height),
                    valueText = if (state.params.riserHeightInches == 0f) "Absent (0.0\")" else "+${state.params.riserHeightInches}\"",
                    options = RiserPreset.PRESETS,
                    optionLabel = { it.label },
                    onOptionSelected = { onAction(BallisticTableUiAction.UpdateRiserHeight(it.heightInches)) },
                    customInputLabel = "Riser Height (inches)",
                    customCurrentValue = state.params.riserHeightInches.toString(),
                    onApplyCustom = { rawVal ->
                        val rounded = (rawVal * 100f).roundToInt() / 100f
                        onAction(BallisticTableUiAction.UpdateRiserHeight(rounded))
                    },
                    customValidate = { value ->
                        when {
                            value < 0f -> "Must be 0 or greater"
                            value > 3.0f -> "Maximum 3.0 inches"
                            else -> null
                        }
                    },
                    customKeyboardType = KeyboardType.Decimal,
                    explanation = ParameterExplanations.RISER_HEIGHT,
                    modifier = Modifier.weight(1f)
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
