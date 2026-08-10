package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.MeasurementUnit

@Composable
fun DistanceEnvironmentSection(
    distanceValue: String,
    onDistanceValueChange: (String) -> Unit,
    distanceErrorMessage: String? = null,
    selectedDistanceUnit: DistanceUnit,
    onDistanceUnitChange: (DistanceUnit) -> Unit,
    zeroDistanceValue: String,
    onZeroDistanceValueChange: (String) -> Unit,
    zeroDistanceErrorMessage: String? = null,
    selectedUnit: MeasurementUnit,
    onUnitChange: (MeasurementUnit) -> Unit,
    notes: String,
    onNotesChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    FormSectionContainer(
        title = stringResource(R.string.section_distance_environment),
        icon = Icons.Default.Straighten,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = distanceValue,
                onValueChange = onDistanceValueChange,
                label = { Text(stringResource(R.string.label_target_distance)) },
                isError = distanceErrorMessage != null,
                supportingText = distanceErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = stringResource(R.string.unit_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                SingleChoiceSegmentedButtonRow {
                    DistanceUnit.entries.forEachIndexed { index, unit ->
                        SegmentedButton(
                            selected = selectedDistanceUnit == unit,
                            onClick = { onDistanceUnitChange(unit) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = DistanceUnit.entries.size)
                        ) {
                            Text(
                                text = unit.symbol,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        OutlinedTextField(
            value = zeroDistanceValue,
            onValueChange = onZeroDistanceValueChange,
            label = { Text(stringResource(R.string.optic_zero_distance_format, selectedDistanceUnit.symbol)) },
            isError = zeroDistanceErrorMessage != null,
            supportingText = zeroDistanceErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.target_scale_unit_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                MeasurementUnit.entries.forEachIndexed { index, unit ->
                    SegmentedButton(
                        selected = selectedUnit == unit,
                        onClick = { onUnitChange(unit) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = MeasurementUnit.entries.size)
                    ) {
                        Text(
                            text = if (unit == MeasurementUnit.INCHES) stringResource(R.string.unit_inches_label) else stringResource(R.string.unit_cm_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text(stringResource(R.string.label_weather_notes)) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 3,
            shape = RoundedCornerShape(12.dp)
        )
    }
}
