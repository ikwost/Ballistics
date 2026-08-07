package com.eli.testai.ui.target.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.input.KeyboardType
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
 */
@Composable
fun BallisticParametersRow(
    mode: AnalysisMode,
    calibration: TargetCalibration,
    onAction: (TargetAnalysisUiAction) -> Unit
) {
    var gunTypeMenuExpanded by remember { mutableStateOf(false) }
    var caliberMenuExpanded by remember { mutableStateOf(false) }
    var distanceMenuExpanded by remember { mutableStateOf(false) }
    var zeroDistanceMenuExpanded by remember { mutableStateOf(false) }
    var riserMenuExpanded by remember { mutableStateOf(false) }
    var turretMenuExpanded by remember { mutableStateOf(false) }
    var scaleLengthMenuExpanded by remember { mutableStateOf(false) }

    var showCustomScaleDialog by remember { mutableStateOf(false) }
    var showCustomDistanceDialog by remember { mutableStateOf(false) }
    var showCustomZeroDialog by remember { mutableStateOf(false) }
    var showCustomRiserDialog by remember { mutableStateOf(false) }

    val presetDistances = listOf(10f, 25f, 50f, 100f, 200f, 300f, 500f)
    val presetZeroDistances = listOf(25f, 50f, 100f, 200f, 300f, 500f)
    val presetScaleLengthsInches = listOf(0.5f, 1.0f, 2.0f, 3.0f, 4.0f)
    val presetScaleLengthsCm = listOf(1.0f, 2.0f, 2.5f, 5.0f, 10.0f)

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
                Box {
                    OutlinedButton(
                        onClick = { gunTypeMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = calibration.gunType.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DropdownMenu(
                        expanded = gunTypeMenuExpanded,
                        onDismissRequest = { gunTypeMenuExpanded = false }
                    ) {
                        GunTypePreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.displayName) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.SelectGunType(preset))
                                    gunTypeMenuExpanded = false
                                }
                            )
                        }
                    }
                }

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
                Box {
                    OutlinedButton(
                        onClick = { scaleLengthMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val scaleText = if (calibration.unit == MeasurementUnit.INCHES) {
                            stringResource(R.string.scale_inches_format, calibration.referenceLength)
                        } else {
                            stringResource(R.string.scale_cm_format, calibration.referenceLength)
                        }
                        Text(scaleText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(
                        expanded = scaleLengthMenuExpanded,
                        onDismissRequest = { scaleLengthMenuExpanded = false }
                    ) {
                        val currentPresets = if (calibration.unit == MeasurementUnit.INCHES) {
                            presetScaleLengthsInches
                        } else {
                            presetScaleLengthsCm
                        }
                        currentPresets.forEach { len ->
                            DropdownMenuItem(
                                text = {
                                    val itemText = if (calibration.unit == MeasurementUnit.INCHES) {
                                        stringResource(R.string.inches_format, len)
                                    } else {
                                        stringResource(R.string.cm_format, len)
                                    }
                                    Text(itemText)
                                },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateReferenceLength(len))
                                    scaleLengthMenuExpanded = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Custom...", color = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                scaleLengthMenuExpanded = false
                                showCustomScaleDialog = true
                            }
                        )
                    }
                }
            }

            AnalysisMode.MARK_IMPACTS -> {
                // Riser Selector
                Box {
                    OutlinedButton(
                        onClick = { riserMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val riserText = if (calibration.isRiserAbsent) "Riser: Absent" else "Riser: +${calibration.riserHeightInches}\""
                        Text(
                            text = riserText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    DropdownMenu(
                        expanded = riserMenuExpanded,
                        onDismissRequest = { riserMenuExpanded = false }
                    ) {
                        val riserPresets = listOf(
                            0.00f to "Riser: Absent (0.0\")",
                            0.20f to "Absolute Cowitness (+0.20\")",
                            0.36f to "Lower 1/3 Cowitness (+0.36\")",
                            0.49f to "1.70\" Badger C1 (+0.49\")",
                            0.72f to "1.93\" Tall Mount (+0.72\")",
                            1.05f to "2.26\" Unity FAST (+1.05\")"
                        )
                        riserPresets.forEach { (h, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateRiserHeight(h))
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

                // Caliber Selector
                Box {
                    OutlinedButton(
                        onClick = { caliberMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(calibration.caliber.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    DropdownMenu(
                        expanded = caliberMenuExpanded,
                        onDismissRequest = { caliberMenuExpanded = false }
                    ) {
                        CaliberPreset.entries.forEach { cal ->
                            DropdownMenuItem(
                                text = { Text(cal.displayName) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.SelectCaliber(cal))
                                    caliberMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Turret Increment Selector
                Box {
                    OutlinedButton(
                        onClick = { turretMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(calibration.turretIncrement.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = turretMenuExpanded,
                        onDismissRequest = { turretMenuExpanded = false }
                    ) {
                        TurretIncrement.entries.forEach { inc ->
                            DropdownMenuItem(
                                text = { Text(inc.displayName) },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.SelectTurretIncrement(inc))
                                    turretMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            AnalysisMode.SET_AIM_POINT -> {
                // 1. Distance Unit Toggle (YDS / M)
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

                // 2. Target Distance Selector
                Box {
                    OutlinedButton(
                        onClick = { distanceMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val distLabel = "Target: ${calibration.distanceValue.toInt()} ${calibration.distanceUnit.symbol}"
                        Text(distLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = distanceMenuExpanded,
                        onDismissRequest = { distanceMenuExpanded = false }
                    ) {
                        presetDistances.forEach { dist ->
                            DropdownMenuItem(
                                text = { Text("Target @ ${dist.toInt()} ${calibration.distanceUnit.symbol}") },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateDistance(dist))
                                    distanceMenuExpanded = false
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Custom...", color = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                distanceMenuExpanded = false
                                showCustomDistanceDialog = true
                            }
                        )
                    }
                }

                // 3. Desired Zero Distance Selector
                Box {
                    OutlinedButton(
                        onClick = { zeroDistanceMenuExpanded = true },
                        shape = MaterialTheme.shapes.small
                    ) {
                        val zeroLabel = "Zero: ${calibration.zeroDistanceValue.toInt()} ${calibration.distanceUnit.symbol}"
                        Text(zeroLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    DropdownMenu(
                        expanded = zeroDistanceMenuExpanded,
                        onDismissRequest = { zeroDistanceMenuExpanded = false }
                    ) {
                        presetZeroDistances.forEach { zeroDist ->
                            DropdownMenuItem(
                                text = { Text("Zero @ ${zeroDist.toInt()} ${calibration.distanceUnit.symbol}") },
                                onClick = {
                                    onAction(TargetAnalysisUiAction.UpdateZeroDistance(zeroDist))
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
            }
        }
    }

    if (showCustomScaleDialog) {
        val unitLabel = if (calibration.unit == MeasurementUnit.INCHES) "inches" else "cm"
        CustomValueDialog(
            title = "Custom Scale Reference ($unitLabel)",
            label = "Reference length",
            currentValue = calibration.referenceLength.toString(),
            onDismiss = { showCustomScaleDialog = false },
            onApply = { rawVal ->
                val rounded = (rawVal * 100f).roundToInt() / 100f
                onAction(TargetAnalysisUiAction.UpdateReferenceLength(rounded))
            },
            validate = { value ->
                when {
                    value < 0.1f -> "Minimum 0.1"
                    value > 100f -> "Maximum 100"
                    else -> null
                }
            },
            keyboardType = KeyboardType.Decimal
        )
    }

    if (showCustomRiserDialog) {
        CustomValueDialog(
            title = "Custom Riser Height (inches)",
            label = "Riser height",
            currentValue = calibration.riserHeightInches.toString(),
            onDismiss = { showCustomRiserDialog = false },
            onApply = { rawVal ->
                val rounded = (rawVal * 100f).roundToInt() / 100f
                onAction(TargetAnalysisUiAction.UpdateRiserHeight(rounded))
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

    if (showCustomDistanceDialog) {
        CustomValueDialog(
            title = "Custom Target Distance (${calibration.distanceUnit.symbol})",
            label = "Target distance",
            currentValue = calibration.distanceValue.toInt().toString(),
            onDismiss = { showCustomDistanceDialog = false },
            onApply = { value ->
                onAction(TargetAnalysisUiAction.UpdateDistance(value.toInt().toFloat()))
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

    if (showCustomZeroDialog) {
        CustomValueDialog(
            title = "Custom Zero Distance (${calibration.distanceUnit.symbol})",
            label = "Zero distance",
            currentValue = calibration.zeroDistanceValue.toInt().toString(),
            onDismiss = { showCustomZeroDialog = false },
            onApply = { value ->
                onAction(TargetAnalysisUiAction.UpdateZeroDistance(value.toInt().toFloat()))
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
}
