package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.ui.components.picker.BallisticSpecPickerField
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import com.eli.ballisticspec.core.ui.mapper.displayName
import kotlinx.collections.immutable.toImmutableList

private val AmmoPresets = AmmoTrajectoryPreset.entries.toImmutableList()

@Composable
fun BallisticAmmunitionBallisticsSection(
    selectedAmmoPreset: AmmoTrajectoryPreset?,
    onAmmoPresetSelected: (AmmoTrajectoryPreset) -> Unit,
    bulletGrain: String,
    onBulletGrainChange: (String) -> Unit,
    ballisticCoefficient: String,
    onBallisticCoefficientChange: (String) -> Unit,
    velocityValue: String,
    onVelocityValueChange: (String) -> Unit,
    isVelocityMps: Boolean,
    modifier: Modifier = Modifier,
    grainErrorMessage: String? = null,
    bcErrorMessage: String? = null,
    velocityErrorMessage: String? = null,
    onInfoClick: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current

    BallisticSpecSection(
        title = stringResource(R.string.section_ammunition_ballistics),
        icon = BallisticIcons.Balance,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticSpecPickerField(
            label = stringResource(R.string.quick_ammo_preset_label),
            selectedValueText = selectedAmmoPreset?.displayName ?: stringResource(R.string.custom_load_spec),
            options = AmmoPresets,
            selectedItem = selectedAmmoPreset ?: AmmoTrajectoryPreset.default(),
            optionLabel = { it.displayName },
            onOptionSelected = onAmmoPresetSelected,
            explanation = ParameterExplanations.AMMO_PRESET,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecTextField(
            value = bulletGrain,
            onValueChange = onBulletGrainChange,
            label = stringResource(R.string.label_bullet_grain),
            unit = "gr",
            errorText = grainErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecTextField(
            value = ballisticCoefficient,
            onValueChange = onBallisticCoefficientChange,
            label = stringResource(R.string.ballistic_coefficient),
            unit = "G1",
            errorText = bcErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecTextField(
            value = velocityValue,
            onValueChange = onVelocityValueChange,
            label = stringResource(R.string.muzzle_velocity),
            unit = if (isVelocityMps) "m/s" else "fps",
            errorText = velocityErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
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
            onAmmoPresetSelected = {},
            bulletGrain = "62",
            onBulletGrainChange = {},
            ballisticCoefficient = "0.304",
            onBallisticCoefficientChange = {},
            velocityValue = "3050",
            onVelocityValueChange = {},
            isVelocityMps = false
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticAmmunitionBallisticsSectionDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticAmmunitionBallisticsSection(
            selectedAmmoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            onAmmoPresetSelected = {},
            bulletGrain = "62",
            onBulletGrainChange = {},
            ballisticCoefficient = "0.304",
            onBallisticCoefficientChange = {},
            velocityValue = "3050",
            onVelocityValueChange = {},
            isVelocityMps = false
        )
    }
}
