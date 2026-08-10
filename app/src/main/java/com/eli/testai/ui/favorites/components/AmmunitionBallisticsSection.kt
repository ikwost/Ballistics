package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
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
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    FormSectionContainer(
        title = stringResource(R.string.section_ammunition_ballistics),
        icon = Icons.Default.Balance,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        PickerFieldSelector(
            label = stringResource(R.string.quick_ammo_preset_label),
            selectedValue = selectedAmmoPreset?.displayName ?: stringResource(R.string.custom_load_spec),
            onClick = onAmmoPickerClick
        )

        OutlinedTextField(
            value = bulletGrain,
            onValueChange = onBulletGrainChange,
            label = { Text(stringResource(R.string.label_bullet_grain)) },
            trailingIcon = {
                Text(
                    text = "gr",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            },
            isError = grainErrorMessage != null,
            supportingText = grainErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = ballisticCoefficient,
            onValueChange = onBallisticCoefficientChange,
            label = { Text(stringResource(R.string.ballistic_coefficient)) },
            trailingIcon = {
                Text(
                    text = "G1",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            },
            isError = bcErrorMessage != null,
            supportingText = bcErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = velocityValue,
            onValueChange = onVelocityValueChange,
            label = { Text(stringResource(R.string.muzzle_velocity)) },
            trailingIcon = {
                Text(
                    text = if (isVelocityMps) "m/s" else "fps",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 12.dp)
                )
            },
            isError = velocityErrorMessage != null,
            supportingText = velocityErrorMessage?.let { msg -> { Text(msg, color = MaterialTheme.colorScheme.error) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
    }
}
