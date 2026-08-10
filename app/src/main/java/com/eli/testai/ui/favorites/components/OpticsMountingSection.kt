package com.eli.testai.ui.favorites.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    totalSightHeightInches: Float,
    modifier: Modifier = Modifier
) {
    FormSectionContainer(
        title = stringResource(R.string.section_optics_mounting),
        icon = Icons.Default.Tune,
        modifier = modifier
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

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Height,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.total_sight_height_label),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "${"%.2f".format(totalSightHeightInches)}\" (${"%.1f".format(totalSightHeightInches * 2.54f)} cm)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
