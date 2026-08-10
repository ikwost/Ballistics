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
import androidx.compose.material.icons.filled.Balance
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
import com.eli.testai.domain.model.AmmoTrajectoryPreset

@Composable
fun AmmunitionBallisticsSection(
    selectedAmmoPreset: AmmoTrajectoryPreset?,
    onAmmoPickerClick: () -> Unit,
    bulletGrain: String,
    onBulletGrainChange: (String) -> Unit,
    grainErrorMessage: String? = null,
    ballisticCoefficient: String,
    onBallisticCoefficientChange: (String) -> Unit,
    bcErrorMessage: String? = null,
    velocityValue: String,
    onVelocityValueChange: (String) -> Unit,
    velocityErrorMessage: String? = null,
    isVelocityMps: Boolean,
    onVelocityMpsToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    FormSectionContainer(
        title = stringResource(R.string.section_ammunition_ballistics),
        icon = Icons.Default.Balance,
        modifier = modifier
    ) {
        PickerFieldSelector(
            label = stringResource(R.string.quick_ammo_preset_label),
            selectedValue = selectedAmmoPreset?.displayName ?: stringResource(R.string.custom_load_spec),
            onClick = onAmmoPickerClick
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = bulletGrain,
                onValueChange = onBulletGrainChange,
                label = { Text(stringResource(R.string.label_bullet_grain)) },
                isError = grainErrorMessage != null,
                supportingText = grainErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Right) }),
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = ballisticCoefficient,
                onValueChange = onBallisticCoefficientChange,
                label = { Text(stringResource(R.string.ballistic_coefficient)) },
                isError = bcErrorMessage != null,
                supportingText = bcErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = velocityValue,
                onValueChange = onVelocityValueChange,
                label = {
                    Text(
                        if (isVelocityMps) stringResource(R.string.muzzle_velocity_mps) else stringResource(R.string.muzzle_velocity_fps)
                    )
                },
                isError = velocityErrorMessage != null,
                supportingText = velocityErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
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
                    SegmentedButton(
                        selected = !isVelocityMps,
                        onClick = { onVelocityMpsToggle(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("FPS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = isVelocityMps,
                        onClick = { onVelocityMpsToggle(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("m/s", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
