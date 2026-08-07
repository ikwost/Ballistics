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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.TargetCalibration
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.ui.target.AnalysisMode
import com.eli.testai.ui.target.TargetAnalysisUiAction
import kotlin.math.roundToInt

/**
 * M3 Ballistic Parameters Row Sub-Composable (Horizontally Scrollable)
 * Refactored using ParameterDropdownChip to eliminate repetitive dropdown code.
 */
@Composable
fun BallisticParametersRow(
    mode: AnalysisMode,
    calibration: TargetCalibration,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    var showCustomScaleDialog by remember { mutableStateOf(false) }
    var showCustomDistanceDialog by remember { mutableStateOf(false) }
    var showCustomZeroDialog by remember { mutableStateOf(false) }
    var showCustomRiserDialog by remember { mutableStateOf(false) }

    val presetDistances = listOf(10f, 25f, 50f, 100f, 200f, 300f, 500f)
    val presetZeroDistances = listOf(25f, 50f, 100f, 200f, 300f, 500f)
    val presetScaleLengthsInches = listOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f)
    val presetScaleLengthsCm = listOf(1.0f, 2.0f, 2.5f, 5.0f, 10.0f)

    val riserPresets = listOf(
        0.00f to "Riser: Absent (0.0\")",
        0.20f to "Absolute Cowitness (+0.20\")",
        0.36f to "Lower 1/3 Cowitness (+0.36\")",
        0.49f to "1.70\" Badger C1 (+0.49\")",
        0.72f to "1.93\" Tall Mount (+0.72\")",
        1.05f to "2.26\" Unity FAST (+1.05\")"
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
                ParameterDropdownChip(
                    label = "Gun",
                    selectedValueText = calibration.gunType.displayName,
                    options = GunTypePreset.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectGunType(it)) }
                )

                // Unit Toggle (IN / CM)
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

                // Scale Length Selector
                val currentScalePresets = if (calibration.unit == MeasurementUnit.INCHES) presetScaleLengthsInches else presetScaleLengthsCm
                val scaleText = if (calibration.unit == MeasurementUnit.INCHES) {
                    stringResource(R.string.scale_inches_format, calibration.referenceLength)
                } else {
                    stringResource(R.string.scale_cm_format, calibration.referenceLength)
                }

                ParameterDropdownChip(
                    label = "Reference",
                    selectedValueText = scaleText,
                    options = currentScalePresets,
                    optionLabel = { len ->
                        if (calibration.unit == MeasurementUnit.INCHES) stringResource(R.string.inches_format, len)
                        else stringResource(R.string.cm_format, len)
                    },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateReferenceLength(it)) },
                    onCustomClicked = { showCustomScaleDialog = true }
                )
            }

            AnalysisMode.MARK_IMPACTS -> {
                // Riser Selector
                val riserText = if (calibration.isRiserAbsent) "Absent" else "+${calibration.riserHeightInches}\""
                ParameterDropdownChip(
                    label = "Riser",
                    selectedValueText = riserText,
                    options = riserPresets,
                    optionLabel = { it.second },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateRiserHeight(it.first)) },
                    onCustomClicked = { showCustomRiserDialog = true }
                )

                // Caliber Selector
                ParameterDropdownChip(
                    label = "Caliber",
                    selectedValueText = calibration.caliber.displayName,
                    options = CaliberPreset.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectCaliber(it)) }
                )

                // Turret Increment Selector
                ParameterDropdownChip(
                    label = "Clicks",
                    selectedValueText = calibration.turretIncrement.displayName,
                    options = TurretIncrement.entries,
                    optionLabel = { it.displayName },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.SelectTurretIncrement(it)) }
                )
            }

            AnalysisMode.SET_AIM_POINT -> {
                // Distance Unit Toggle (YDS / M)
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

                // Target Distance Selector
                ParameterDropdownChip(
                    label = "Target",
                    selectedValueText = "${calibration.distanceValue.toInt()} ${calibration.distanceUnit.symbol}",
                    options = presetDistances,
                    optionLabel = { "${it.toInt()} ${calibration.distanceUnit.symbol}" },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateDistance(it)) },
                    onCustomClicked = { showCustomDistanceDialog = true }
                )

                // Zero Distance Selector
                ParameterDropdownChip(
                    label = "Zero",
                    selectedValueText = "${calibration.zeroDistanceValue.toInt()} ${calibration.distanceUnit.symbol}",
                    options = presetZeroDistances,
                    optionLabel = { "${it.toInt()} ${calibration.distanceUnit.symbol}" },
                    onOptionSelected = { onAction(TargetAnalysisUiAction.UpdateZeroDistance(it)) },
                    onCustomClicked = { showCustomZeroDialog = true }
                )
            }
        }
    }

    // Dialogs
    if (showCustomScaleDialog) {
        val unitLabel = if (calibration.unit == MeasurementUnit.INCHES) "Inches" else "Centimeters"
        CustomValueDialog(
            title = "Custom Scale Length ($unitLabel)",
            label = "Length ($unitLabel)",
            currentValue = calibration.referenceLength.toString(),
            onDismiss = { showCustomScaleDialog = false },
            onApply = { len ->
                onAction(TargetAnalysisUiAction.UpdateReferenceLength(len))
                showCustomScaleDialog = false
            },
            validate = { len ->
                if (len <= 0f) "Length must be greater than 0" else null
            }
        )
    }

    if (showCustomDistanceDialog) {
        CustomValueDialog(
            title = "Custom Target Distance (${calibration.distanceUnit.symbol})",
            label = "Distance (${calibration.distanceUnit.symbol})",
            currentValue = calibration.distanceValue.roundToInt().toString(),
            onDismiss = { showCustomDistanceDialog = false },
            onApply = { dist ->
                onAction(TargetAnalysisUiAction.UpdateDistance(dist))
                showCustomDistanceDialog = false
            },
            validate = { dist ->
                if (dist < 1f || dist > 3000f) "Enter distance between 1 and 3000" else null
            }
        )
    }

    if (showCustomZeroDialog) {
        CustomValueDialog(
            title = "Custom Zero Distance (${calibration.distanceUnit.symbol})",
            label = "Zero Distance (${calibration.distanceUnit.symbol})",
            currentValue = calibration.zeroDistanceValue.roundToInt().toString(),
            onDismiss = { showCustomZeroDialog = false },
            onApply = { zeroDist ->
                onAction(TargetAnalysisUiAction.UpdateZeroDistance(zeroDist))
                showCustomZeroDialog = false
            },
            validate = { zeroDist ->
                if (zeroDist < 1f || zeroDist > 3000f) "Enter distance between 1 and 3000" else null
            }
        )
    }

    if (showCustomRiserDialog) {
        CustomValueDialog(
            title = "Custom Riser Height (Inches)",
            label = "Riser Height (Inches)",
            currentValue = calibration.riserHeightInches.toString(),
            onDismiss = { showCustomRiserDialog = false },
            onApply = { height ->
                onAction(TargetAnalysisUiAction.UpdateRiserHeight(height))
                showCustomRiserDialog = false
            },
            validate = { height ->
                if (height < 0f || height > 5f) "Enter height between 0 and 5 inches" else null
            }
        )
    }
}
