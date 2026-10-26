package com.eli.ballisticspec.ui.ballistics.components

import java.util.Locale

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticUnitTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.distanceUnitSymbol
import com.eli.ballisticspec.core.model.isMetric
import com.eli.ballisticspec.core.ui.components.picker.BallisticSpecPickerField
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.core.ui.mapper.label
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiAction
import com.eli.ballisticspec.ui.ballistics.BallisticTableUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

private val ZeroDistances = persistentListOf(25f, 50f, 100f, 200f, 300f, 500f)
private val AmmoPresets = AmmoTrajectoryPreset.entries.toImmutableList()
private val RiserPresets = RiserPreset.PRESETS.toImmutableList()
private val UnitSystemOptions = persistentListOf(MeasurementUnitSystem.IMPERIAL, MeasurementUnitSystem.METRIC)

@Composable
fun BallisticTableSetupCard(
    state: BallisticTableUiState.Success,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) = BallisticTableSetupCard(state.params, onAction, modifier)

@Composable
fun BallisticTableSetupCard(
    params: BallisticTrajectoryParams,
    onAction: (BallisticTableUiAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var isAdvancedExpanded by remember { mutableStateOf(false) }

    BallisticSpecCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.ammo_rifle_params),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Unit System Segmented Control
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.unit_system),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                BallisticSpecSegmentedControl(
                    items = UnitSystemOptions,
                    selectedIndex = UnitSystemOptions.indexOf(params.unitSystem).coerceAtLeast(0),
                    itemLabel = { system ->
                        if (system == MeasurementUnitSystem.METRIC) {
                            stringResource(R.string.unit_system_metric_label)
                        } else {
                            stringResource(R.string.unit_system_imperial_label)
                        }
                    },
                    onItemSelected = { index ->
                        val newSystem = UnitSystemOptions[index]
                        if (newSystem != params.unitSystem) {
                            onAction(BallisticTableUiAction.ToggleUnitSystem(newSystem))
                        }
                    }
                )
            }

            // Zero Distance
            val errMin1 = stringResource(R.string.err_min_1)
            val errMax2000 = stringResource(R.string.err_max_2000)

            BallisticSpecPickerField(
                label = stringResource(R.string.zero_distance),
                selectedValueText = "${UnitConverterUtil.formatWholeOrDecimal(params.zeroDistance)} ${params.unitSystem.distanceUnitSymbol}",
                options = ZeroDistances,
                selectedItem = ZeroDistances.find { it == params.zeroDistance } ?: params.zeroDistance,
                optionLabel = { "${UnitConverterUtil.formatWholeOrDecimal(it)} ${params.unitSystem.distanceUnitSymbol}" },
                onOptionSelected = { onAction(BallisticTableUiAction.UpdateZeroDistance(it)) },
                customInputLabel = stringResource(R.string.zero_distance_format, params.unitSystem.distanceUnitSymbol),
                customCurrentValue = UnitConverterUtil.formatWholeOrDecimal(params.zeroDistance),
                onApplyCustom = { value -> onAction(BallisticTableUiAction.UpdateZeroDistance(value)) },
                customValidate = { value ->
                    when {
                        value < 1f -> errMin1
                        value > 2000f -> errMax2000
                        else -> null
                    }
                },
                explanation = ParameterExplanations.ZERO_DISTANCE,
                modifier = Modifier.fillMaxWidth()
            )

            // Ammo Preset
            BallisticSpecPickerField(
                label = stringResource(R.string.ammo_preset),
                selectedValueText = params.ammoPreset.displayName,
                options = AmmoPresets,
                selectedItem = params.ammoPreset,
                optionLabel = { it.displayName },
                onOptionSelected = { onAction(BallisticTableUiAction.SelectAmmoPreset(it)) },
                explanation = ParameterExplanations.AMMO_PRESET,
                modifier = Modifier.fillMaxWidth()
            )

            // Riser Height
            val absentShort = stringResource(R.string.riser_preset_absent_short)
            val riserLabelInches = stringResource(R.string.riser_height_inches)
            val errRiserMin = stringResource(R.string.err_riser_min)
            val errRiserMax = stringResource(R.string.err_riser_max)

            BallisticSpecPickerField(
                label = stringResource(R.string.riser_height),
                selectedValueText = if (params.riserHeightInches == 0f) absentShort else "+${params.riserHeightInches}\"",
                options = RiserPresets,
                selectedItem = RiserPresets.find { it.heightInches == params.riserHeightInches },
                optionLabel = { it.label },
                onOptionSelected = { onAction(BallisticTableUiAction.UpdateRiserHeight(it.heightInches)) },
                customInputLabel = riserLabelInches,
                customCurrentValue = params.riserHeightInches.toString(),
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
                modifier = Modifier.fillMaxWidth()
            )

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
                            .padding(bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isMetric = params.unitSystem.isMetric
                        val focusManager = LocalFocusManager.current

                        var bcInput by remember(params.ammoPreset, params.ballisticCoefficientG1, isMetric) {
                            mutableStateOf(String.format(Locale.US, "%.3f", params.ballisticCoefficientG1))
                        }

                        val errReq = stringResource(R.string.err_required)
                        val errInv = stringResource(R.string.err_invalid)
                        val errVelMps = stringResource(R.string.err_invalid_velocity_mps)
                        val errVelFps = stringResource(R.string.err_invalid_velocity)

                        BallisticUnitTextField(
                            canonicalValue = params.muzzleVelocityMps,
                            onCanonicalValueChange = { mps -> onAction(BallisticTableUiAction.UpdateMuzzleVelocity(mps)) },
                            isMetric = isMetric,
                            metricUnitBadge = "m/s",
                            imperialUnitBadge = "fps",
                            metricToImperial = { UnitConverterUtil.mpsToFps(it) },
                            imperialToMetric = { UnitConverterUtil.fpsToMps(it) },
                            formatDisplay = { String.format(Locale.US, "%.0f", it) },
                            validateDisplay = { raw, v, metric ->
                                val (min, max) = if (metric) 30f to 1524f else 100f to 5000f
                                val rangeErr = if (metric) errVelMps else errVelFps
                                when {
                                    raw.isBlank() -> errReq
                                    v == null || v.isNaN() || v.isInfinite() -> errInv
                                    v < min || v > max -> rangeErr
                                    else -> null
                                }
                            },
                            externalResetKey = params.ammoPreset,
                            label = stringResource(R.string.muzzle_velocity)
                        )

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

                        BallisticSpecTextField(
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
                            unit = "G1",
                            errorText = bcError,
                            isNumericOnly = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                        )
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
                            imageVector = BallisticIcons.ExpandDown,
                            contentDescription = stringResource(R.string.advanced_parameters),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = BallisticIcons.ExpandUp,
                            contentDescription = stringResource(R.string.advanced_parameters),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
