package com.eli.testai.ui.favorites.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSection
import com.eli.testai.core.designsystem.ui.theme.TestAiTheme
import com.eli.testai.core.ui.label
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TurretIncrement

@Composable
fun BallisticOpticsMountingSection(
    selectedCaliber: CaliberPreset,
    onCaliberPickerClick: () -> Unit,
    selectedTurret: TurretIncrement,
    onTurretPickerClick: () -> Unit,
    selectedRiser: RiserPreset,
    onRiserPickerClick: () -> Unit,
    modifier: Modifier = Modifier,
    onInfoClick: (() -> Unit)? = null
) {
    BallisticSpecSection(
        title = stringResource(R.string.section_optics_mounting),
        icon = Icons.Default.Tune,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticPickerFieldSelector(
            label = stringResource(R.string.label_caliber),
            selectedValue = selectedCaliber.displayName,
            onClick = onCaliberPickerClick
        )

        BallisticPickerFieldSelector(
            label = stringResource(R.string.label_turret_clicks),
            selectedValue = selectedTurret.shortLabel,
            onClick = onTurretPickerClick
        )

        BallisticPickerFieldSelector(
            label = stringResource(R.string.riser_mount_label),
            selectedValue = selectedRiser.label,
            onClick = onRiserPickerClick
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticOpticsMountingSectionLightPreview() {
    TestAiTheme(darkTheme = false) {
        BallisticOpticsMountingSection(
            selectedCaliber = CaliberPreset.CAL_223_REM,
            onCaliberPickerClick = {},
            selectedTurret = TurretIncrement.MIL_TENTH,
            onTurretPickerClick = {},
            selectedRiser = RiserPreset.PRESETS.first(),
            onRiserPickerClick = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticOpticsMountingSectionDarkPreview() {
    TestAiTheme(darkTheme = true) {
        BallisticOpticsMountingSection(
            selectedCaliber = CaliberPreset.CAL_223_REM,
            onCaliberPickerClick = {},
            selectedTurret = TurretIncrement.MIL_TENTH,
            onTurretPickerClick = {},
            selectedRiser = RiserPreset.PRESETS.first(),
            onRiserPickerClick = {}
        )
    }
}

