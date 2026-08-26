package com.eli.testai.ui.settings.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.common.R
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSection
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSegmentedControlRow
import com.eli.testai.core.designsystem.ui.components.BallisticSpecSwitchRow
import com.eli.testai.core.designsystem.ui.icon.BallisticIcons
import com.eli.testai.core.model.DistanceUnit
import com.eli.testai.core.model.MeasurementUnit
import com.eli.testai.core.model.MeasurementUnitSystem
import com.eli.testai.core.model.TurretIncrement
import com.eli.testai.core.model.VelocityUnit
import com.eli.testai.core.ui.mapper.shortLabel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private val UnitSystems = persistentListOf(MeasurementUnitSystem.IMPERIAL, MeasurementUnitSystem.METRIC)
private val ScaleUnits = persistentListOf(MeasurementUnit.INCHES, MeasurementUnit.CENTIMETERS)
private val DistanceUnits = persistentListOf(DistanceUnit.YARDS, DistanceUnit.METERS)
private val TurretIncrements = TurretIncrement.entries.toImmutableList()
private val VelocityUnits = persistentListOf(VelocityUnit.FEET_PER_SECOND, VelocityUnit.METERS_PER_SECOND)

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
    modifier: Modifier = Modifier,
    velocityUnit: VelocityUnit = VelocityUnit.FEET_PER_SECOND,
    onSelectVelocityUnit: (VelocityUnit) -> Unit = {}
) {
    BallisticSpecSection(
        title = stringResource(R.string.settings_category_units),
        icon = BallisticIcons.Straighten,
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

        val unitSystemSelectedIndex = if (unitSystem == MeasurementUnitSystem.IMPERIAL) 0 else 1

        BallisticSpecSegmentedControl(
            items = UnitSystems,
            selectedIndex = unitSystemSelectedIndex,
            itemLabel = { system ->
                if (system == MeasurementUnitSystem.IMPERIAL) {
                    stringResource(R.string.unit_system_imperial_full)
                } else {
                    stringResource(R.string.unit_system_metric_full)
                }
            },
            onItemSelected = { idx ->
                onSelectUnitSystem(UnitSystems[idx])
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        val inchesLabel = stringResource(R.string.unit_inches_with_symbol)
        val cmLabel = stringResource(R.string.unit_cm_with_symbol)
        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.scale_unit_override_label),
            selectedText = if (scaleUnit == MeasurementUnit.INCHES) inchesLabel else cmLabel,
            options = ScaleUnits,
            optionLabel = { if (it == MeasurementUnit.INCHES) inchesLabel else cmLabel },
            onOptionSelected = onSelectScaleUnit
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        val yardsLabel = stringResource(R.string.unit_yards_with_symbol)
        val metersLabel = stringResource(R.string.unit_meters_with_symbol)
        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.distance_unit_override_label),
            selectedText = if (distanceUnit == DistanceUnit.YARDS) yardsLabel else metersLabel,
            options = DistanceUnits,
            optionLabel = { if (it == DistanceUnit.YARDS) yardsLabel else metersLabel },
            onOptionSelected = onSelectDistanceUnit
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.turret_unit_override_label),
            selectedText = turretIncrement.shortLabel,
            options = TurretIncrements,
            optionLabel = { it.shortLabel },
            onOptionSelected = onSelectTurretIncrement
        )

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        val fpsLabel = stringResource(R.string.unit_fps_with_symbol)
        val mpsLabel = stringResource(R.string.unit_mps_with_symbol)
        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.velocity_unit_override_label),
            selectedText = if (velocityUnit == VelocityUnit.FEET_PER_SECOND) fpsLabel else mpsLabel,
            options = VelocityUnits,
            optionLabel = { if (it == VelocityUnit.FEET_PER_SECOND) fpsLabel else mpsLabel },
            onOptionSelected = onSelectVelocityUnit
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
