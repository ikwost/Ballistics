package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.eli.testai.R
import com.eli.testai.domain.model.GunTypePreset

@Composable
fun FirearmPlatformSection(
    profileTitle: String,
    onTitleChange: (String) -> Unit,
    nameErrorMessage: String?,
    selectedGunType: GunTypePreset,
    onGunTypePickerClick: () -> Unit,
    isMetric: Boolean,
    onToggleMetric: () -> Unit,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    FormSectionContainer(
        title = stringResource(R.string.section_profile_identity),
        icon = Icons.Default.Shield,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        OutlinedTextField(
            value = profileTitle,
            onValueChange = onTitleChange,
            label = { Text(stringResource(R.string.profile_name_label)) },
            modifier = Modifier.fillMaxWidth(),
            isError = nameErrorMessage != null,
            supportingText = nameErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
        )

        PickerFieldSelector(
            label = stringResource(R.string.firearm_platform_label),
            selectedValue = selectedGunType.displayName,
            onClick = onGunTypePickerClick
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.unit_system),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = !isMetric,
                    onClick = { if (isMetric) onToggleMetric() },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {}
                ) {
                    Text(
                        text = stringResource(R.string.unit_system_imperial_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                SegmentedButton(
                    selected = isMetric,
                    onClick = { if (!isMetric) onToggleMetric() },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {}
                ) {
                    Text(
                        text = stringResource(R.string.unit_system_metric_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
