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
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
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
    BallisticSpecTheme(darkTheme = false) {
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
    BallisticSpecTheme(darkTheme = true) {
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
