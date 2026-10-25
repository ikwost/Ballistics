package com.eli.ballisticspec.ui.target.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.ui.components.picker.BallisticParameterDropdownChip
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

private val GunTypes = GunTypePreset.entries.toImmutableList()
private val CaliberPresets = CaliberPreset.entries.toImmutableList()
private val TurretIncrements = TurretIncrement.entries.toImmutableList()
private val DistanceUnits = DistanceUnit.entries.toImmutableList()
private val PresetDistances = persistentListOf(10f, 25f, 50f, 100f, 200f, 300f, 500f)
private val PresetZeroDistances = persistentListOf(25f, 50f, 100f, 200f, 300f, 500f)
private val PresetScaleLengthsInches = persistentListOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f)
private val PresetScaleLengthsCm = persistentListOf(1.0f, 2.0f, 2.5f, 5.0f, 10.0f)
private val RiserHeightValues = persistentListOf(0.00f, 0.20f, 0.36f, 0.49f, 0.72f, 1.05f)

/**
 * M3 Ballistic Parameters Row Sub-Composable (Horizontally Scrollable)
 */
@Composable
fun BallisticParametersRow(
    mode: AnalysisMode,
    calibration: TargetCalibration,
    hideInlineMetricButtons: Boolean = false,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (mode) {
            AnalysisMode.CALIBRATE_SCALE -> {
                // Gun Type Selector
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_gun),
                    selectedValueText = calibration.gunType.displayName,
                    options = GunTypes,
                    selectedItem = calibration.gunType,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectGunType(it)) },
                    explanation = ParameterExplanations.GUN_TYPE
                )

                // Unit Toggle (IN / CM)
                if (!hideInlineMetricButtons) {
                    OutlinedButton(
                        onClick = {
                            val nextUnit = if (calibration.unit == MeasurementUnit.INCHES) {
                                MeasurementUnit.CENTIMETERS
                            } else {
                                MeasurementUnit.INCHES
                            }
                            onAction(TargetAnalysisUiAction.SelectUnit(nextUnit))
                        },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (calibration.unit == MeasurementUnit.INCHES) stringResource(R.string.unit_in) else stringResource(R.string.unit_cm),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Scale Length Selector
                val currentScalePresets = if (calibration.unit == MeasurementUnit.INCHES) PresetScaleLengthsInches else PresetScaleLengthsCm
                val scaleText = if (calibration.unit == MeasurementUnit.INCHES) {
                    stringResource(R.string.scale_inches_format, calibration.referenceLength)
                } else {
                    stringResource(R.string.scale_cm_format, calibration.referenceLength)
                }

                val errMinScale = stringResource(R.string.err_length_min)
                val errMaxScale = stringResource(R.string.err_length_max)
                val unitLabel = if (calibration.unit == MeasurementUnit.INCHES) stringResource(R.string.unit_in) else stringResource(R.string.unit_cm)

                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_length_format, unitLabel),
                    selectedValueText = scaleText,
                    options = currentScalePresets,
                    selectedItem = currentScalePresets.find { it == calibration.referenceLength } ?: calibration.referenceLength,
                    optionLabel = {
                        if (calibration.unit == MeasurementUnit.INCHES) {
                            stringResource(R.string.inches_format, it)
                        } else {
                            stringResource(R.string.cm_format, it)
                        }
                    },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateReferenceLength(it)) },
                    customOptionLabel = stringResource(R.string.custom_option_default),
                    customInputLabel = stringResource(R.string.label_length_format, unitLabel),
                    customCurrentValue = calibration.referenceLength.toString(),
                    onApplyCustom = { onAction(TargetAnalysisUiAction.UpdateReferenceLength(it)) },
                    customValidate = { value ->
                        when {
                            value < 0.01f -> errMinScale
                            value > 500.0f -> errMaxScale
                            else -> null
                        }
                    },
                    explanation = ParameterExplanations.REFERENCE_SCALE
                )

                // Riser Mount Height Selector
                val riserLabelInches = stringResource(R.string.riser_height_inches)
                val errRiserMin = stringResource(R.string.err_riser_min)
                val errRiserMax = stringResource(R.string.err_riser_max)

                BallisticParameterDropdownChip(
                    label = stringResource(R.string.riser_mount_label),
                    selectedValueText = if (calibration.isRiserAbsent) stringResource(R.string.riser_preset_absent) else "+${calibration.riserHeightInches}\"",
                    options = RiserHeightValues,
                    selectedItem = calibration.riserHeightInches,
                    optionLabel = { height ->
                        when (height) {
                            0.00f -> stringResource(R.string.riser_preset_absent)
                            0.20f -> stringResource(R.string.riser_preset_absolute_cowitness)
                            0.36f -> stringResource(R.string.riser_preset_lower_third)
                            0.49f -> stringResource(R.string.riser_preset_badger_c1)
                            0.72f -> stringResource(R.string.riser_preset_tall_193)
                            1.05f -> stringResource(R.string.riser_preset_unity_fast)
                            else -> "+$height\""
                        }
                    },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateRiserHeight(it)) },
                    customOptionLabel = stringResource(R.string.custom_option_default),
                    customInputLabel = riserLabelInches,
                    customCurrentValue = calibration.riserHeightInches.toString(),
                    onApplyCustom = { rawVal ->
                        val rounded = (rawVal * 100f).roundToInt() / 100f
                        onAction(TargetAnalysisUiAction.UpdateRiserHeight(rounded))
                    },
                    customValidate = { value ->
                        when {
                            value < 0f -> errRiserMin
                            value > 3.0f -> errRiserMax
                            else -> null
                        }
                    },
                    customKeyboardType = KeyboardType.Decimal,
                    explanation = ParameterExplanations.RISER_HEIGHT
                )
            }

            AnalysisMode.SET_AIM_POINT -> {
                // Zero Distance Selector
                val errMin1 = stringResource(R.string.err_min_1)
                val errMax2000 = stringResource(R.string.err_max_2000)

                BallisticParameterDropdownChip(
                    label = stringResource(R.string.optic_zero_distance),
                    selectedValueText = "${calibration.zeroDistanceValue.toInt()} ${calibration.distanceUnit.symbol}",
                    options = PresetZeroDistances,
                    selectedItem = calibration.zeroDistanceValue,
                    optionLabel = { "${it.toInt()} ${calibration.distanceUnit.symbol}" },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateZeroDistance(it)) },
                    customOptionLabel = stringResource(R.string.custom_option_default),
                    customInputLabel = stringResource(R.string.zero_distance_format, calibration.distanceUnit.symbol),
                    customCurrentValue = calibration.zeroDistanceValue.toInt().toString(),
                    onApplyCustom = { onAction(TargetAnalysisUiAction.UpdateZeroDistance(it)) },
                    customValidate = { value ->
                        when {
                            value < 1f -> errMin1
                            value > 2000f -> errMax2000
                            else -> null
                        }
                    },
                    customKeyboardType = KeyboardType.Number,
                    explanation = ParameterExplanations.ZERO_DISTANCE
                )

                // Target Distance Selector
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_target_distance),
                    selectedValueText = "${calibration.distanceValue.toInt()} ${calibration.distanceUnit.symbol}",
                    options = PresetDistances,
                    selectedItem = calibration.distanceValue,
                    optionLabel = { "${it.toInt()} ${calibration.distanceUnit.symbol}" },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateDistance(it)) },
                    customOptionLabel = stringResource(R.string.custom_option_default),
                    customInputLabel = stringResource(R.string.distance_label_format, calibration.distanceUnit.symbol),
                    customCurrentValue = calibration.distanceValue.toInt().toString(),
                    onApplyCustom = { onAction(TargetAnalysisUiAction.UpdateDistance(it)) },
                    customValidate = { value ->
                        when {
                            value < 1f -> errMin1
                            value > 2000f -> errMax2000
                            else -> null
                        }
                    },
                    customKeyboardType = KeyboardType.Number,
                    explanation = ParameterExplanations.TARGET_DISTANCE
                )

                // Distance Unit Toggle (YD / M)
                if (!hideInlineMetricButtons) {
                    BallisticParameterDropdownChip(
                        label = stringResource(R.string.unit_label),
                        selectedValueText = calibration.distanceUnit.symbol,
                        options = DistanceUnits,
                        selectedItem = calibration.distanceUnit,
                        optionLabel = { it.symbol },
                        onOptionSelected = { onAction(TargetAnalysisUiAction.SelectDistanceUnit(it)) }
                    )
                }
            }

            AnalysisMode.MARK_IMPACTS -> {
                // Bullet Caliber Selector
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_caliber),
                    selectedValueText = calibration.caliber.displayName,
                    options = CaliberPresets,
                    selectedItem = calibration.caliber,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectCaliber(it)) },
                    explanation = ParameterExplanations.CALIBER
                )

                // Scope Turret Click Increments
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_turret_clicks),
                    selectedValueText = calibration.turretIncrement.displayName,
                    options = TurretIncrements,
                    selectedItem = calibration.turretIncrement,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectTurretIncrement(it)) },
                    explanation = ParameterExplanations.TURRET_INCREMENT
                )
            }
        }
    }
}
