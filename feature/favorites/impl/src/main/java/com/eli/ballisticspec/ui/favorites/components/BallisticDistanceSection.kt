package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.ui.components.picker.BallisticSpecPickerField
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import kotlinx.collections.immutable.persistentListOf

private val PresetDistances = persistentListOf(25f, 50f, 75f, 100f, 150f, 200f, 250f, 300f, 400f, 500f, 600f, 800f, 1000f)

@Composable
fun BallisticDistanceSection(
    distanceValue: String,
    onDistanceValueChange: (String) -> Unit,
    selectedDistanceUnit: DistanceUnit,
    zeroDistanceValue: String,
    onZeroDistanceValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    distanceErrorMessage: String? = null,
    zeroDistanceErrorMessage: String? = null,
    onInfoClick: (() -> Unit)? = null
) {
    val errMin1 = stringResource(R.string.err_min_1)
    val errMax2000 = stringResource(R.string.err_max_2000)

    BallisticSpecSection(
        title = stringResource(R.string.section_distance_settings),
        icon = BallisticIcons.Straighten,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticSpecPickerField(
            label = stringResource(R.string.label_target_distance),
            selectedValueText = "$distanceValue ${selectedDistanceUnit.symbol}",
            options = PresetDistances,
            selectedItem = PresetDistances.find { it.toInt().toString() == distanceValue } ?: distanceValue.toFloatOrNull() ?: 100f,
            optionLabel = { "${it.toInt()} ${selectedDistanceUnit.symbol}" },
            onOptionSelected = { onDistanceValueChange(it.toInt().toString()) },
            customInputLabel = stringResource(R.string.distance_label_format, selectedDistanceUnit.symbol),
            customCurrentValue = distanceValue,
            onApplyCustom = { onDistanceValueChange(it.toInt().toString()) },
            customValidate = { value ->
                when {
                    value < 1f -> errMin1
                    value > 2000f -> errMax2000
                    else -> null
                }
            },
            customKeyboardType = KeyboardType.Number,
            explanation = ParameterExplanations.TARGET_DISTANCE,
            errorText = distanceErrorMessage,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecPickerField(
            label = stringResource(R.string.optic_zero_distance),
            selectedValueText = "$zeroDistanceValue ${selectedDistanceUnit.symbol}",
            options = PresetDistances,
            selectedItem = PresetDistances.find { it.toInt().toString() == zeroDistanceValue } ?: zeroDistanceValue.toFloatOrNull() ?: 100f,
            optionLabel = { "${it.toInt()} ${selectedDistanceUnit.symbol}" },
            onOptionSelected = { onZeroDistanceValueChange(it.toInt().toString()) },
            customInputLabel = stringResource(R.string.zero_distance_format, selectedDistanceUnit.symbol),
            customCurrentValue = zeroDistanceValue,
            onApplyCustom = { onZeroDistanceValueChange(it.toInt().toString()) },
            customValidate = { value ->
                when {
                    value < 1f -> errMin1
                    value > 2000f -> errMax2000
                    else -> null
                }
            },
            customKeyboardType = KeyboardType.Number,
            explanation = ParameterExplanations.ZERO_DISTANCE,
            errorText = zeroDistanceErrorMessage,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticDistanceSectionLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticDistanceSection(
            distanceValue = "100",
            onDistanceValueChange = {},
            selectedDistanceUnit = DistanceUnit.YARDS,
            zeroDistanceValue = "100",
            onZeroDistanceValueChange = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticDistanceSectionDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticDistanceSection(
            distanceValue = "100",
            onDistanceValueChange = {},
            selectedDistanceUnit = DistanceUnit.YARDS,
            zeroDistanceValue = "100",
            onZeroDistanceValueChange = {}
        )
    }
}
