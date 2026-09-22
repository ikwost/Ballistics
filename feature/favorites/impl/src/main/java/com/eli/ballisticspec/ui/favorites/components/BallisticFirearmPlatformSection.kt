package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.ui.components.picker.BallisticSpecPickerField
import com.eli.ballisticspec.core.ui.mapper.displayName
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private val GunTypes = GunTypePreset.entries.toImmutableList()
private val MetricToggleOptions = persistentListOf(false, true)

@Composable
fun BallisticFirearmPlatformSection(
    profileTitle: String,
    onTitleChange: (String) -> Unit,
    selectedGunType: GunTypePreset,
    onGunTypeSelected: (GunTypePreset) -> Unit,
    isMetric: Boolean,
    onToggleMetric: () -> Unit,
    twistDirection: com.eli.ballisticspec.core.model.TwistDirection = com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
    onTwistDirectionSelected: (com.eli.ballisticspec.core.model.TwistDirection) -> Unit = {},
    barrelTwistInches: String = "10.0",
    onBarrelTwistChange: (String) -> Unit = {},
    bulletLengthInches: String = "1.25",
    onBulletLengthChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    nameErrorMessage: String? = null,
    onInfoClick: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current

    BallisticSpecSection(
        title = stringResource(R.string.section_profile_identity),
        icon = BallisticIcons.Shield,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticSpecTextField(
            value = profileTitle,
            onValueChange = onTitleChange,
            label = stringResource(R.string.profile_name_label),
            errorText = nameErrorMessage,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecPickerField(
            label = stringResource(R.string.firearm_platform_label),
            selectedValueText = selectedGunType.displayName,
            options = GunTypes,
            selectedItem = selectedGunType,
            optionLabel = { it.displayName },
            onOptionSelected = onGunTypeSelected,
            modifier = Modifier.fillMaxWidth()
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.twist_direction_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            BallisticSpecSegmentedControl(
                items = persistentListOf(
                    com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
                    com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND
                ),
                selectedIndex = if (twistDirection == com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND) 1 else 0,
                itemLabel = { dir ->
                    if (dir == com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND) stringResource(R.string.twist_left_hand)
                    else stringResource(R.string.twist_right_hand)
                },
                onItemSelected = { index ->
                    onTwistDirectionSelected(
                        if (index == 1) com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND
                        else com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND
                    )
                }
            )
        }

        BallisticSpecTextField(
            value = barrelTwistInches,
            onValueChange = onBarrelTwistChange,
            label = stringResource(R.string.barrel_twist_label),
            unit = "1:in",
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecTextField(
            value = bulletLengthInches,
            onValueChange = onBulletLengthChange,
            label = stringResource(R.string.bullet_length_label),
            unit = "in",
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.unit_system),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            BallisticSpecSegmentedControl(
                items = MetricToggleOptions,
                selectedIndex = if (isMetric) 1 else 0,
                itemLabel = { metric ->
                    if (metric) stringResource(R.string.unit_system_metric_label)
                    else stringResource(R.string.unit_system_imperial_label)
                },
                onItemSelected = { index ->
                    if ((index == 1 && !isMetric) || (index == 0 && isMetric)) {
                        onToggleMetric()
                    }
                }
            )
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticFirearmPlatformSectionLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticFirearmPlatformSection(
            profileTitle = "AR-15 Precision Setup",
            onTitleChange = {},
            nameErrorMessage = null,
            selectedGunType = GunTypePreset.AR15,
            onGunTypeSelected = {},
            isMetric = false,
            onToggleMetric = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticFirearmPlatformSectionDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticFirearmPlatformSection(
            profileTitle = "AR-15 Precision Setup",
            onTitleChange = {},
            nameErrorMessage = null,
            selectedGunType = GunTypePreset.AR15,
            onGunTypeSelected = {},
            isMetric = false,
            onToggleMetric = {}
        )
    }
}
