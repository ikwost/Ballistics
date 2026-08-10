package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

@Composable
fun DistanceSection(
    distanceValue: String,
    onDistanceValueChange: (String) -> Unit,
    distanceErrorMessage: String? = null,
    selectedDistanceUnit: DistanceUnit,
    zeroDistanceValue: String,
    onZeroDistanceValueChange: (String) -> Unit,
    zeroDistanceErrorMessage: String? = null,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    FormSectionContainer(
        title = stringResource(R.string.section_distance_settings),
        icon = Icons.Default.Straighten,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        OutlinedTextField(
            value = distanceValue,
            onValueChange = onDistanceValueChange,
            label = { Text(stringResource(R.string.label_target_distance)) },
            trailingIcon = {
                Text(
                    text = selectedDistanceUnit.symbol,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            },
            isError = distanceErrorMessage != null,
            supportingText = distanceErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = zeroDistanceValue,
            onValueChange = onZeroDistanceValueChange,
            label = { Text(stringResource(R.string.optic_zero_distance)) },
            trailingIcon = {
                Text(
                    text = selectedDistanceUnit.symbol,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            },
            isError = zeroDistanceErrorMessage != null,
            supportingText = zeroDistanceErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
    }
}
