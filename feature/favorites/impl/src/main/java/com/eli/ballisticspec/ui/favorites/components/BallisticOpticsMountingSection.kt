package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.RiserPreset
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.ui.components.picker.BallisticSpecPickerField
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.core.ui.mapper.label
import com.eli.ballisticspec.core.ui.mapper.shortLabel
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.abs
import kotlin.math.roundToInt

private val CaliberPresets = CaliberPreset.entries.toImmutableList()
private val TurretIncrements = TurretIncrement.entries.toImmutableList()
private val RiserPresets = RiserPreset.PRESETS.toImmutableList()

@Composable
fun BallisticOpticsMountingSection(
    selectedCaliber: CaliberPreset,
    onCaliberSelected: (CaliberPreset) -> Unit,
    selectedTurret: TurretIncrement,
    onTurretSelected: (TurretIncrement) -> Unit,
    selectedRiser: RiserPreset,
    onRiserSelected: (RiserPreset) -> Unit,
    ssfElevation: String = "1.0000",
    onSsfElevationChange: (String) -> Unit = {},
    ssfWindage: String = "1.0000",
    onSsfWindageChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    onInfoClick: (() -> Unit)? = null
) {
    val riserLabelInches = stringResource(R.string.riser_height_inches)
    val errRiserMin = stringResource(R.string.err_riser_min)
    val errRiserMax = stringResource(R.string.err_riser_max)

    BallisticSpecSection(
        title = stringResource(R.string.section_optics_mounting),
        icon = BallisticIcons.Tune,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticSpecPickerField(
            label = stringResource(R.string.label_caliber),
            selectedValueText = selectedCaliber.displayName,
            options = CaliberPresets,
            selectedItem = selectedCaliber,
            optionLabel = { it.displayName },
            onOptionSelected = onCaliberSelected,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecPickerField(
            label = stringResource(R.string.label_turret_clicks),
            selectedValueText = "${selectedTurret.displayName} (${selectedTurret.shortLabel})",
            options = TurretIncrements,
            selectedItem = selectedTurret,
            optionLabel = { "${it.displayName} (${it.shortLabel})" },
            onOptionSelected = onTurretSelected,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecPickerField(
            label = stringResource(R.string.riser_mount_label),
            selectedValueText = selectedRiser.label,
            options = RiserPresets,
            selectedItem = selectedRiser,
            optionLabel = { it.label },
            onOptionSelected = onRiserSelected,
            customInputLabel = riserLabelInches,
            customCurrentValue = selectedRiser.heightInches.toString(),
            onApplyCustom = { rawVal ->
                val rounded = (rawVal * 100f).roundToInt() / 100f
                val preset = RiserPreset.PRESETS.find { abs(it.heightInches - rounded) < 0.01f }
                    ?: RiserPreset(rounded)
                onRiserSelected(preset)
            },
            customValidate = { value ->
                when {
                    value < 0f -> errRiserMin
                    value > 3.0f -> errRiserMax
                    else -> null
                }
            },
            explanation = ParameterExplanations.RISER_HEIGHT,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecTextField(
            value = ssfElevation,
            onValueChange = onSsfElevationChange,
            label = stringResource(R.string.ssf_elevation_label),
            isNumericOnly = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                imeAction = androidx.compose.ui.text.input.ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecTextField(
            value = ssfWindage,
            onValueChange = onSsfWindageChange,
            label = stringResource(R.string.ssf_windage_label),
            isNumericOnly = true,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal,
                imeAction = androidx.compose.ui.text.input.ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticOpticsMountingSectionLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticOpticsMountingSection(
            selectedCaliber = CaliberPreset.CAL_223_REM,
            onCaliberSelected = {},
            selectedTurret = TurretIncrement.MOA_QUARTER,
            onTurretSelected = {},
            selectedRiser = RiserPreset.PRESETS[0],
            onRiserSelected = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticOpticsMountingSectionDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticOpticsMountingSection(
            selectedCaliber = CaliberPreset.CAL_223_REM,
            onCaliberSelected = {},
            selectedTurret = TurretIncrement.MOA_QUARTER,
            onTurretSelected = {},
            selectedRiser = RiserPreset.PRESETS[0],
            onRiserSelected = {}
        )
    }
}
