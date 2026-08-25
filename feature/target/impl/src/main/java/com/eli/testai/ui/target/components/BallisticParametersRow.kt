package com.eli.testai.ui.target.components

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
import com.eli.testai.core.common.R
import com.eli.testai.core.model.AnalysisMode
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.GunTypePreset
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.TargetCalibration
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.ui.components.picker.ParameterExplanations
import com.eli.testai.core.ui.mapper.displayName
import com.eli.testai.ui.target.TargetAnalysisUiAction
import kotlin.math.roundToInt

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
    val presetDistances = listOf(10f, 25f, 50f, 100f, 200f, 300f, 500f)
    val presetZeroDistances = listOf(25f, 50f, 100f, 200f, 300f, 500f)
    val presetScaleLengthsInches = listOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f)
    val presetScaleLengthsCm = listOf(1.0f, 2.0f, 2.5f, 5.0f, 10.0f)

    val riserPresets = listOf(
        0.00f to stringResource(R.string.riser_preset_absent),
        0.20f to stringResource(R.string.riser_preset_absolute_cowitness),
        0.36f to stringResource(R.string.riser_preset_lower_third),
        0.49f to stringResource(R.string.riser_preset_badger_c1),
        0.72f to stringResource(R.string.riser_preset_tall_193),
        1.05f to stringResource(R.string.riser_preset_unity_fast)
    )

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
                    options = GunTypePreset.entries,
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
                val currentScalePresets = if (calibration.unit == MeasurementUnit.INCHES) presetScaleLengthsInches else presetScaleLengthsCm
                val scaleText = if (calibration.unit == MeasurementUnit.INCHES) {
                    stringResource(R.string.scale_inches_format, calibration.referenceLength)
                } else {
                    stringResource(R.string.scale_cm_format, calibration.referenceLength)
                }
                val unitLabel = if (calibration.unit == MeasurementUnit.INCHES) stringResource(R.string.unit_inches_label) else stringResource(R.string.unit_cm_label)
                val errLengthMin = stringResource(R.string.err_length_min)
                val errLengthMax = stringResource(R.string.err_length_max)

                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_reference),
                    selectedValueText = scaleText,
                    options = currentScalePresets,
                    optionLabel = { len ->
                        if (calibration.unit == MeasurementUnit.INCHES) stringResource(R.string.inches_format, len)
                        else stringResource(R.string.cm_format, len)
                    },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateReferenceLength(it)) },
                    customInputLabel = stringResource(R.string.label_length_format, unitLabel),
                    customCurrentValue = calibration.referenceLength.toString(),
                    onApplyCustom = { len -> onAction(TargetAnalysisUiAction.UpdateReferenceLength(len)) },
                    customValidate = { len ->
                        when {
                            len <= 0f -> errLengthMin
                            len > 500f -> errLengthMax
                            else -> null
                        }
                    },
                    explanation = ParameterExplanations.REFERENCE_SCALE
                )
            }

            AnalysisMode.MARK_IMPACTS -> {
                // Riser Selector
                val absentText = stringResource(R.string.riser_preset_absent_short)
                val riserText = if (calibration.isRiserAbsent) absentText else "+${calibration.riserHeightInches}\""
                val errRiserRange = stringResource(R.string.err_riser_range)
                val riserHeightInchesLabel = stringResource(R.string.riser_height_inches)

                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_riser),
                    selectedValueText = riserText,
                    options = riserPresets,
                    optionLabel = { it.second },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateRiserHeight(it.first)) },
                    customInputLabel = riserHeightInchesLabel,
                    customCurrentValue = calibration.riserHeightInches.toString(),
                    onApplyCustom = { height -> onAction(TargetAnalysisUiAction.UpdateRiserHeight(height)) },
                    customValidate = { height -> if (height < 0f || height > 5f) errRiserRange else null },
                    customKeyboardType = KeyboardType.Decimal,
                    explanation = ParameterExplanations.RISER_HEIGHT
                )

                // Caliber Selector
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_caliber),
                    selectedValueText = calibration.caliber.displayName,
                    options = CaliberPreset.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectCaliber(it)) },
                    explanation = ParameterExplanations.CALIBER
                )

                // Turret Increment Selector
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_clicks),
                    selectedValueText = calibration.turretIncrement.displayName,
                    options = TurretIncrement.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectTurretIncrement(it)) },
                    explanation = ParameterExplanations.TURRET_INCREMENT
                )
            }

            AnalysisMode.SET_AIM_POINT -> {
                // Distance Unit Toggle (YDS / M)
                if (!hideInlineMetricButtons) {
                    OutlinedButton(
                        onClick = {
                            val nextUnit = if (calibration.distanceUnit == DistanceUnit.YARDS) {
                                DistanceUnit.METERS
                            } else {
                                DistanceUnit.YARDS
                            }
                            onAction(TargetAnalysisUiAction.SelectDistanceUnit(nextUnit))
                        },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = calibration.distanceUnit.symbol,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val errDistRange = stringResource(R.string.err_distance_range)

                // Target Distance Selector
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_target),
                    selectedValueText = "${calibration.distanceValue.toInt()} ${calibration.distanceUnit.symbol}",
                    options = presetDistances,
                    optionLabel = { "${it.toInt()} ${calibration.distanceUnit.symbol}" },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateDistance(it)) },
                    customInputLabel = stringResource(R.string.distance_label_format, calibration.distanceUnit.symbol),
                    customCurrentValue = calibration.distanceValue.roundToInt().toString(),
                    onApplyCustom = { dist -> onAction(TargetAnalysisUiAction.UpdateDistance(dist)) },
                    customValidate = { dist -> if (dist < 1f || dist > 3000f) errDistRange else null },
                    explanation = ParameterExplanations.TARGET_DISTANCE
                )

                // Zero Distance Selector
                BallisticParameterDropdownChip(
                    label = stringResource(R.string.label_zero),
                    selectedValueText = "${calibration.zeroDistanceValue.toInt()} ${calibration.distanceUnit.symbol}",
                    options = presetZeroDistances,
                    optionLabel = { "${it.toInt()} ${calibration.distanceUnit.symbol}" },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateZeroDistance(it)) },
                    customInputLabel = stringResource(R.string.zero_distance_format, calibration.distanceUnit.symbol),
                    customCurrentValue = calibration.zeroDistanceValue.roundToInt().toString(),
                    onApplyCustom = { zeroDist -> onAction(TargetAnalysisUiAction.UpdateZeroDistance(zeroDist)) },
                    customValidate = { zeroDist -> if (zeroDist < 1f || zeroDist > 3000f) errDistRange else null },
                    explanation = ParameterExplanations.ZERO_DISTANCE
                )
            }
        }
    }
}

