package com.eli.testai.ui.settings.components



import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecHeaderCard
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSegmentedControlRow
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSwitchRow
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.TurretIncrement

@Composable
fun SettingsUnitsCard(
    unitSystem: MeasurementUnitSystem,
    scaleUnit: MeasurementUnit,
    distanceUnit: DistanceUnit,
    turretIncrement: TurretIncrement,
    hideInlineMetricButtons: Boolean,
    onSelectUnitSystem: (MeasurementUnitSystem) -> Unit,
    onSelectScaleUnit: (MeasurementUnit) -> Unit,
    onSelectDistanceUnit: (DistanceUnit) -> Unit,
    onSelectTurretIncrement: (TurretIncrement) -> Unit,
    onToggleHideInlineMetric: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BallisticSpecHeaderCard(
        title = stringResource(R.string.settings_category_units),
        icon = Icons.Default.Straighten,
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.unit_system_global_label),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.unit_system_global_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))

        val unitSystemOptions = listOf("Imperial (yd, in, MOA)", "Metric (m, cm, MIL)")
        val unitSystemSelectedIndex = if (unitSystem == MeasurementUnitSystem.IMPERIAL) 0 else 1

        BallisticSpecSegmentedControl(
            items = unitSystemOptions,
            selectedIndex = unitSystemSelectedIndex,
            onItemSelected = { idx ->
                val selectedSystem = if (idx == 0) MeasurementUnitSystem.IMPERIAL else MeasurementUnitSystem.METRIC
                onSelectUnitSystem(selectedSystem)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.scale_unit_override_label),
            selectedText = if (scaleUnit == MeasurementUnit.INCHES) "Inches (in)" else "Centimeters (cm)",
            options = MeasurementUnit.entries,
            optionLabel = { if (it == MeasurementUnit.INCHES) "Inches (in)" else "Centimeters (cm)" },
            onOptionSelected = onSelectScaleUnit
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.distance_unit_override_label),
            selectedText = if (distanceUnit == DistanceUnit.YARDS) "Yards (yd)" else "Meters (m)",
            options = DistanceUnit.entries,
            optionLabel = { if (it == DistanceUnit.YARDS) "Yards (yd)" else "Meters (m)" },
            onOptionSelected = onSelectDistanceUnit
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.turret_unit_override_label),
            selectedText = turretIncrement.shortLabel,
            options = TurretIncrement.entries,
            optionLabel = { it.shortLabel },
            onOptionSelected = onSelectTurretIncrement
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(4.dp))

        BallisticSpecSwitchRow(
            label = stringResource(R.string.hide_inline_metric_buttons_label),
            description = stringResource(R.string.hide_inline_metric_buttons_desc),
            checked = hideInlineMetricButtons,
            onCheckedChange = onToggleHideInlineMetric
        )
    }
}

