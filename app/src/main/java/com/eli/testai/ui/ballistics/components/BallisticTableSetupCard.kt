package com.eli.testai.ui.ballistics.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.eli.testai.ui.components.BallisticTextField
import com.eli.testai.ui.components.picker.ParameterExplanations
import kotlin.math.roundToInt

@Composable
fun BallisticTableSetupCard(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val zeroDistances = listOf(25f, 50f, 100f, 200f, 300f, 500f)
    var isAdvancedExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.ammo_rifle_params),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Row 1: Unit System & Zero Distance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BallisticParameterDropdownField(
                    label = stringResource(R.string.unit_system),
                    valueText = if (state.isMetric) "Metric (m / cm)" else "Imperial (yd / in)",
                    options = TrajectoryUnitSystem.entries,
                    selectedItem = state.params.unitSystem,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(BallisticTableUiAction.ToggleUnitSystem(it)) },
                    explanation = ParameterExplanations.UNIT_SYSTEM,
                    modifier = Modifier.weight(1f)
                )

                val errMin1 = stringResource(R.string.err_min_1)
                val errMax2000 = stringResource(R.string.err_max_2000)

                BallisticParameterDropdownField(
                    label = stringResource(R.string.zero_distance),
                    valueText = "${state.params.zeroDistance.toInt()} ${state.unitSystem.distanceUnitSymbol}",
                    options = zeroDistances,
                    selectedItem = zeroDistances.find { it == state.params.zeroDistance } ?: state.params.zeroDistance,
                    optionLabel = { "${it.toInt()} ${state.unitSystem.distanceUnitSymbol}" },
                    onOptionSelected = { onAction(BallisticTableUiAction.UpdateZeroDistance(it)) },
                    customInputLabel = stringResource(R.string.zero_distance_format, state.unitSystem.distanceUnitSymbol),
                    customCurrentValue = state.params.zeroDistance.toInt().toString(),
                    onApplyCustom = { value -> onAction(BallisticTableUiAction.UpdateZeroDistance(value)) },
                    customValidate = { value ->
                        when {
                            value < 1f -> errMin1
                            value > 2000f -> errMax2000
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
                BallisticParameterDropdownField(
                    label = stringResource(R.string.ammo_preset),
                    valueText = state.params.ammoPreset.displayName,
                    options = AmmoTrajectoryPreset.entries,
                    selectedItem = state.params.ammoPreset,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(BallisticTableUiAction.SelectAmmoPreset(it)) },
                    explanation = ParameterExplanations.AMMO_PRESET,
                    modifier = Modifier.weight(1f)
                )

                val absentShort = stringResource(R.string.riser_preset_absent_short)
                val riserLabelInches = stringResource(R.string.riser_height_inches)
                val errRiserMin = stringResource(R.string.err_riser_min)
                val errRiserMax = stringResource(R.string.err_riser_max)

                BallisticParameterDropdownField(
                    label = stringResource(R.string.riser_height),
                    valueText = if (state.params.riserHeightInches == 0f) absentShort else "+${state.params.riserHeightInches}\"",
                    options = RiserPreset.PRESETS,
                    selectedItem = RiserPreset.PRESETS.find { it.heightInches == state.params.riserHeightInches },
                    optionLabel = { it.label },
                    onOptionSelected = { onAction(BallisticTableUiAction.UpdateRiserHeight(it.heightInches)) },
                    customInputLabel = riserLabelInches,
                    customCurrentValue = state.params.riserHeightInches.toString(),
                    onApplyCustom = { rawVal ->
                        val rounded = (rawVal * 100f).roundToInt() / 100f
                        onAction(BallisticTableUiAction.UpdateRiserHeight(rounded))
                    },
                    customValidate = { value ->
                        when {
                            value < 0f -> errRiserMin
                            value > 3.0f -> errRiserMax
                            else -> null
                        }
                    },
                    customKeyboardType = KeyboardType.Decimal,
                    explanation = ParameterExplanations.RISER_HEIGHT,
                    modifier = Modifier.weight(1f)
                )
            }

            // Advanced Section + Toggle Button Container
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = isAdvancedExpanded,
                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        var velocityInput by remember(state.params.muzzleVelocityMps) {
                            mutableStateOf("%.0f".format(state.params.muzzleVelocityMps))
                        }
                        var bcInput by remember(state.params.ballisticCoefficientG1) {
                            mutableStateOf("%.3f".format(state.params.ballisticCoefficientG1))
                        }

                        val errReq = stringResource(R.string.err_required)
                        val errInv = stringResource(R.string.err_invalid)
                        val errMinVel = stringResource(R.string.err_min_velocity)
                        val errMaxVel = stringResource(R.string.err_max_velocity)

                        val velocityError = remember(velocityInput, errReq, errInv, errMinVel, errMaxVel) {
                            val sanitized = velocityInput.trim().replace(',', '.')
                            val v = sanitized.toFloatOrNull()
                            when {
                                velocityInput.isBlank() -> errReq
                                v == null || v.isNaN() || v.isInfinite() -> errInv
                                v < 50f -> errMinVel
                                v > 2000f -> errMaxVel
                                else -> null
                            }
                        }

                        val errMinBc = stringResource(R.string.err_min_bc)
                        val errMaxBc = stringResource(R.string.err_max_bc)

                        val bcError = remember(bcInput, errReq, errInv, errMinBc, errMaxBc) {
                            val sanitized = bcInput.trim().replace(',', '.')
                            val bc = sanitized.toFloatOrNull()
                            when {
                                bcInput.isBlank() -> errReq
                                bc == null || bc.isNaN() || bc.isInfinite() -> errInv
                                bc < 0.01f -> errMinBc
                                bc > 1.50f -> errMaxBc
                                else -> null
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BallisticTextField(
                                value = velocityInput,
                                onValueChange = { input ->
                                    velocityInput = input
                                    val sanitized = input.trim().replace(',', '.')
                                    val v = sanitized.toFloatOrNull()
                                    if (v != null && !v.isNaN() && !v.isInfinite() && v in 50f..2000f) {
                                        onAction(BallisticTableUiAction.UpdateMuzzleVelocity(v))
                                    }
                                },
                                label = stringResource(R.string.muzzle_velocity),
                                errorText = velocityError,
                                isNumericOnly = true,
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                singleLine = true
                            )

                            BallisticTextField(
                                value = bcInput,
                                onValueChange = { input ->
                                    bcInput = input
                                    val sanitized = input.trim().replace(',', '.')
                                    val bc = sanitized.toFloatOrNull()
                                    if (bc != null && !bc.isNaN() && !bc.isInfinite() && bc in 0.01f..1.50f) {
                                        onAction(BallisticTableUiAction.UpdateBallisticCoefficient(bc))
                                    }
                                },
                                label = stringResource(R.string.ballistic_coefficient),
                                errorText = bcError,
                                isNumericOnly = true,
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                                singleLine = true
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { isAdvancedExpanded = !isAdvancedExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = if (isAdvancedExpanded) PaddingValues(vertical = 0.dp) else PaddingValues(vertical = 2.dp)
                ) {
                    if (!isAdvancedExpanded) {
                        Text(
                            text = stringResource(R.string.advanced_parameters),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.advanced_parameters),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.advanced_parameters),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
