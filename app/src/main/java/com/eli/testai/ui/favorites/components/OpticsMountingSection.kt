package com.eli.testai.ui.favorites.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.eli.testai.R
import com.eli.testai.domain.model.CaliberPreset
import com.eli.testai.domain.model.RiserPreset
import com.eli.testai.domain.model.TurretIncrement

@Composable
fun OpticsMountingSection(
    selectedCaliber: CaliberPreset,
    onCaliberPickerClick: () -> Unit,
    selectedTurret: TurretIncrement,
    onTurretPickerClick: () -> Unit,
    selectedRiser: RiserPreset,
    onRiserPickerClick: () -> Unit,
    onInfoClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    FormSectionContainer(
        title = stringResource(R.string.section_optics_mounting),
        icon = Icons.Default.Tune,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        PickerFieldSelector(
            label = stringResource(R.string.label_caliber),
            selectedValue = selectedCaliber.displayName,
            onClick = onCaliberPickerClick
        )

        PickerFieldSelector(
            label = stringResource(R.string.label_turret_clicks),
            selectedValue = selectedTurret.shortLabel,
            onClick = onTurretPickerClick
        )

        PickerFieldSelector(
            label = stringResource(R.string.riser_mount_label),
            selectedValue = selectedRiser.label,
            onClick = onRiserPickerClick
        )
    }
}
