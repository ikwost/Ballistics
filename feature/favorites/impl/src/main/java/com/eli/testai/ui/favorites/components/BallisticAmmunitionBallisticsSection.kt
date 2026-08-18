package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSection
import com.eli.testai.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.ui.displayName
import com.eli.testai.domain.model.AmmoTrajectoryPreset

@Composable
fun BallisticAmmunitionBallisticsSection(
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
    onToggleVelocityUnit: (() -> Unit)? = null,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    BallisticSpecSection(
        title = stringResource(R.string.section_ammunition_ballistics),
        icon = Icons.Default.Balance,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticPickerFieldSelector(
            label = stringResource(R.string.quick_ammo_preset_label),
            selectedValue = selectedAmmoPreset?.displayName ?: stringResource(R.string.custom_load_spec),
            onClick = onAmmoPickerClick
        )

        BallisticSpecTextField(
            value = bulletGrain,
            onValueChange = onBulletGrainChange,
            label = stringResource(R.string.label_bullet_grain),
            unitBadge = "gr",
            errorText = grainErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecTextField(
            value = ballisticCoefficient,
            onValueChange = onBallisticCoefficientChange,
            label = stringResource(R.string.ballistic_coefficient),
            unitBadge = "G1",
            errorText = bcErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecTextField(
            value = velocityValue,
            onValueChange = onVelocityValueChange,
            label = stringResource(R.string.muzzle_velocity),
            unitBadge = if (isVelocityMps) "m/s" else "fps",
            onUnitBadgeClick = onToggleVelocityUnit,
            errorText = velocityErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticAmmunitionBallisticsSectionLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticAmmunitionBallisticsSection(
            selectedAmmoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            onAmmoPickerClick = {},
            bulletGrain = "62",
            onBulletGrainChange = {},
            ballisticCoefficient = "0.304",
            onBallisticCoefficientChange = {},
            velocityValue = "930",
            onVelocityValueChange = {},
            isVelocityMps = true
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticAmmunitionBallisticsSectionDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticAmmunitionBallisticsSection(
            selectedAmmoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            onAmmoPickerClick = {},
            bulletGrain = "62",
            onBulletGrainChange = {},
            ballisticCoefficient = "0.304",
            onBallisticCoefficientChange = {},
            velocityValue = "930",
            onVelocityValueChange = {},
            isVelocityMps = true
        )
    }
}

