package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSection
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.model.CaliberPreset
import com.eli.testai.core.model.RiserPreset
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.ui.components.picker.BallisticSpecPickerField
import com.eli.testai.core.ui.components.picker.ParameterExplanations
import com.eli.testai.core.ui.mapper.displayName
import com.eli.testai.core.ui.mapper.label
import com.eli.testai.core.ui.mapper.shortLabel
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BallisticOpticsMountingSection(
    selectedCaliber: CaliberPreset,
    onCaliberSelected: (CaliberPreset) -> Unit,
    selectedTurret: TurretIncrement,
    onTurretSelected: (TurretIncrement) -> Unit,
    selectedRiser: RiserPreset,
    onRiserSelected: (RiserPreset) -> Unit,
    modifier: Modifier = Modifier,
    onInfoClick: (() -> Unit)? = null
) {
    val absentShort = stringResource(R.string.riser_preset_absent_short)
    val riserLabelInches = stringResource(R.string.riser_height_inches)
    val errRiserMin = stringResource(R.string.err_riser_min)
    val errRiserMax = stringResource(R.string.err_riser_max)

    BallisticSpecSection(
        title = stringResource(R.string.section_optics_mounting),
        icon = Icons.Default.Tune,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticSpecPickerField(
            label = stringResource(R.string.label_caliber),
            selectedValueText = selectedCaliber.displayName,
            options = CaliberPreset.entries,
            selectedItem = selectedCaliber,
            optionLabel = { it.displayName },
            onOptionSelected = onCaliberSelected,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecPickerField(
            label = stringResource(R.string.label_turret_clicks),
            selectedValueText = "${selectedTurret.displayName} (${selectedTurret.shortLabel})",
            options = TurretIncrement.entries,
            selectedItem = selectedTurret,
            optionLabel = { "${it.displayName} (${it.shortLabel})" },
            onOptionSelected = onTurretSelected,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecPickerField(
            label = stringResource(R.string.riser_mount_label),
            selectedValueText = selectedRiser.label,
            options = RiserPreset.PRESETS,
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
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticOpticsMountingSectionLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticOpticsMountingSection(
            selectedCaliber = CaliberPreset.CAL_223_REM,
            onCaliberSelected = {},
            selectedTurret = TurretIncrement.MIL_TENTH,
            onTurretSelected = {},
            selectedRiser = RiserPreset.PRESETS.first(),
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
            selectedTurret = TurretIncrement.MIL_TENTH,
            onTurretSelected = {},
            selectedRiser = RiserPreset.PRESETS.first(),
            onRiserSelected = {}
        )
    }
}
