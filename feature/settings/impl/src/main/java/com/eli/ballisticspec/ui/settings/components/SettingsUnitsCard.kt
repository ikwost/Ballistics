package com.eli.ballisticspec.ui.settings.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControlRow
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSwitchRow
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.LocalSpacing
import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.BulletDimensionUnit
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.HoldIndicatorStyle
import com.eli.ballisticspec.core.model.HoldPrecision
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.ui.mapper.shortLabel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

private val UnitSystems = persistentListOf(MeasurementUnitSystem.IMPERIAL, MeasurementUnitSystem.METRIC)
private val ScaleUnits = persistentListOf(MeasurementUnit.INCHES, MeasurementUnit.CENTIMETERS)
private val DistanceUnits = persistentListOf(DistanceUnit.YARDS, DistanceUnit.METERS)
private val TurretIncrements = TurretIncrement.entries.toImmutableList()
private val VelocityUnits = persistentListOf(VelocityUnit.FEET_PER_SECOND, VelocityUnit.METERS_PER_SECOND)
private val BulletWeightUnits = persistentListOf(BulletWeightUnit.GRAINS, BulletWeightUnit.GRAMS)
private val TemperatureUnits = persistentListOf(TemperatureUnit.FAHRENHEIT, TemperatureUnit.CELSIUS)
private val PressureUnits = persistentListOf(
    PressureUnit.INCHES_OF_MERCURY,
    PressureUnit.HECTOPASCALS,
    PressureUnit.MILLIMETERS_OF_MERCURY,
    PressureUnit.POUNDS_PER_SQUARE_INCH
)
private val AltitudeUnits = persistentListOf(AltitudeUnit.FEET, AltitudeUnit.METERS)
private val WindSpeedUnits = persistentListOf(
    WindSpeedUnit.MILES_PER_HOUR,
    WindSpeedUnit.METERS_PER_SECOND,
    WindSpeedUnit.KNOTS,
    WindSpeedUnit.KILOMETERS_PER_HOUR
)
private val EnergyUnits = persistentListOf(EnergyUnit.FOOT_POUNDS, EnergyUnit.JOULES)
private val BulletDimensionUnits = persistentListOf(BulletDimensionUnit.INCHES, BulletDimensionUnit.MILLIMETERS)
private val WindReferenceModes = persistentListOf(WindReferenceMode.CLOCK_FACE, WindReferenceMode.DIRECTION_OF_FIRE)
private val HoldIndicatorStyles = persistentListOf(HoldIndicatorStyle.ARROWS, HoldIndicatorStyle.LETTERS, HoldIndicatorStyle.PLUS_MINUS)
private val HoldPrecisions = persistentListOf(HoldPrecision.ROUNDED, HoldPrecision.PRECISE)

@Composable
fun SettingsUnitsCard(
    unitSystem: MeasurementUnitSystem,
    scaleUnit: MeasurementUnit,
    distanceUnit: DistanceUnit,
    turretIncrement: TurretIncrement,
    velocityUnit: VelocityUnit,
    onSelectUnitSystem: (MeasurementUnitSystem) -> Unit,
    onSelectScaleUnit: (MeasurementUnit) -> Unit,
    onSelectDistanceUnit: (DistanceUnit) -> Unit,
    onSelectTurretIncrement: (TurretIncrement) -> Unit,
    onSelectVelocityUnit: (VelocityUnit) -> Unit,
    modifier: Modifier = Modifier,
    bulletWeightUnit: BulletWeightUnit = BulletWeightUnit.GRAINS,
    temperatureUnit: TemperatureUnit = TemperatureUnit.FAHRENHEIT,
    pressureUnit: PressureUnit = PressureUnit.INCHES_OF_MERCURY,
    altitudeUnit: AltitudeUnit = AltitudeUnit.FEET,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.MILES_PER_HOUR,
    energyUnit: EnergyUnit = EnergyUnit.FOOT_POUNDS,
    bulletDimensionUnit: BulletDimensionUnit = BulletDimensionUnit.INCHES,
    windReference: WindReferenceMode = WindReferenceMode.DIRECTION_OF_FIRE,
    holdIndicatorStyle: HoldIndicatorStyle = HoldIndicatorStyle.ARROWS,
    holdPrecision: HoldPrecision = HoldPrecision.PRECISE,
    hideInlineMetricButtons: Boolean = true,
    onSelectBulletWeightUnit: (BulletWeightUnit) -> Unit = {},
    onSelectTemperatureUnit: (TemperatureUnit) -> Unit = {},
    onSelectPressureUnit: (PressureUnit) -> Unit = {},
    onSelectAltitudeUnit: (AltitudeUnit) -> Unit = {},
    onSelectWindSpeedUnit: (WindSpeedUnit) -> Unit = {},
    onSelectEnergyUnit: (EnergyUnit) -> Unit = {},
    onSelectBulletDimensionUnit: (BulletDimensionUnit) -> Unit = {},
    onSelectWindReferenceMode: (WindReferenceMode) -> Unit = {},
    onSelectHoldIndicatorStyle: (HoldIndicatorStyle) -> Unit = {},
    onSelectHoldPrecision: (HoldPrecision) -> Unit = {},
    onToggleHideInlineMetric: (Boolean) -> Unit = {},
    showHideInlineMetricToggle: Boolean = false,
    initiallyAdvancedExpanded: Boolean = false
) {
    val spacing = LocalSpacing.current
    var isAdvancedExpanded by rememberSaveable { mutableStateOf(initiallyAdvancedExpanded) }

    BallisticSpecSection(
        title = stringResource(R.string.settings_category_units),
        icon = BallisticIcons.Straighten,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            Text(
                text = stringResource(R.string.unit_system_global_label),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.unit_system_global_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        val inchesLabel = stringResource(R.string.unit_inches_with_symbol)
        val cmLabel = stringResource(R.string.unit_cm_with_symbol)
        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.scale_unit_override_label),
            selectedOption = scaleUnit,
            options = ScaleUnits,
            optionLabel = { if (it == MeasurementUnit.INCHES) inchesLabel else cmLabel },
            onOptionSelected = onSelectScaleUnit
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        val yardsLabel = stringResource(R.string.unit_yards_with_symbol)
        val metersLabel = stringResource(R.string.unit_meters_with_symbol)
        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.distance_unit_override_label),
            selectedOption = distanceUnit,
            options = DistanceUnits,
            optionLabel = { if (it == DistanceUnit.YARDS) yardsLabel else metersLabel },
            onOptionSelected = onSelectDistanceUnit
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.turret_unit_override_label),
            selectedOption = turretIncrement,
            options = TurretIncrements,
            optionLabel = { it.shortLabel },
            onOptionSelected = onSelectTurretIncrement
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        val fpsLabel = stringResource(R.string.unit_fps_with_symbol)
        val mpsLabel = stringResource(R.string.unit_mps_with_symbol)
        BallisticSpecSegmentedControlRow(
            label = stringResource(R.string.velocity_unit_override_label),
            selectedOption = velocityUnit,
            options = VelocityUnits,
            optionLabel = { if (it == VelocityUnit.FEET_PER_SECOND) fpsLabel else mpsLabel },
            onOptionSelected = onSelectVelocityUnit
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Expandable Environmental, Ballistic & HUD Units group
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.medium),
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(
                        if (isAdvancedExpanded) R.string.cd_collapse_section else R.string.cd_expand_section
                    ),
                    onClick = { isAdvancedExpanded = !isAdvancedExpanded }
                )
                .heightIn(min = 56.dp)
                .padding(horizontal = spacing.extraSmall, vertical = spacing.small)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                Text(
                    text = stringResource(R.string.settings_units_advanced_label),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_units_advanced_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Text(
                    text = "${bulletWeightUnit.symbol} · ${temperatureUnit.symbol} · ${windSpeedUnit.symbol}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                )
            }
            Icon(
                imageVector = if (isAdvancedExpanded) BallisticIcons.ExpandUp else BallisticIcons.ExpandDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = isAdvancedExpanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_bullet_weight),
                    selectedOption = bulletWeightUnit,
                    options = BulletWeightUnits,
                    optionLabel = { it.symbol },
                    onOptionSelected = onSelectBulletWeightUnit
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_temperature),
                    selectedOption = temperatureUnit,
                    options = TemperatureUnits,
                    optionLabel = { it.symbol },
                    onOptionSelected = onSelectTemperatureUnit
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_pressure),
                    selectedOption = pressureUnit,
                    options = PressureUnits,
                    optionLabel = { it.symbol },
                    onOptionSelected = onSelectPressureUnit
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_altitude),
                    selectedOption = altitudeUnit,
                    options = AltitudeUnits,
                    optionLabel = { it.symbol },
                    onOptionSelected = onSelectAltitudeUnit
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_wind_speed),
                    selectedOption = windSpeedUnit,
                    options = WindSpeedUnits,
                    optionLabel = { it.symbol },
                    onOptionSelected = onSelectWindSpeedUnit
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_energy),
                    selectedOption = energyUnit,
                    options = EnergyUnits,
                    optionLabel = { it.symbol },
                    onOptionSelected = onSelectEnergyUnit
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_bullet_dimension),
                    selectedOption = bulletDimensionUnit,
                    options = BulletDimensionUnits,
                    optionLabel = { it.symbol },
                    onOptionSelected = onSelectBulletDimensionUnit
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val windRefClock = stringResource(R.string.unit_wind_ref_clock)
                val windRefDof = stringResource(R.string.unit_wind_ref_dof)
                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.unit_wind_reference),
                    selectedOption = windReference,
                    options = WindReferenceModes,
                    optionLabel = { mode ->
                        if (mode == WindReferenceMode.CLOCK_FACE) windRefClock else windRefDof
                    },
                    onOptionSelected = onSelectWindReferenceMode
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val holdArrows = stringResource(R.string.hud_hold_style_arrows)
                val holdLetters = stringResource(R.string.hud_hold_style_letters)
                val holdPlusMinus = stringResource(R.string.hud_hold_style_plus_minus)
                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.hud_hold_style_label),
                    selectedOption = holdIndicatorStyle,
                    options = HoldIndicatorStyles,
                    optionLabel = { style ->
                        when (style) {
                            HoldIndicatorStyle.ARROWS -> holdArrows
                            HoldIndicatorStyle.LETTERS -> holdLetters
                            HoldIndicatorStyle.PLUS_MINUS -> holdPlusMinus
                        }
                    },
                    onOptionSelected = onSelectHoldIndicatorStyle
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val holdRounded = stringResource(R.string.hud_hold_precision_rounded)
                val holdPrecise = stringResource(R.string.hud_hold_precision_precise)
                BallisticSpecSegmentedControlRow(
                    label = stringResource(R.string.hud_hold_precision_label),
                    selectedOption = holdPrecision,
                    options = HoldPrecisions,
                    optionLabel = { precision ->
                        if (precision == HoldPrecision.ROUNDED) holdRounded else holdPrecise
                    },
                    onOptionSelected = onSelectHoldPrecision
                )
            }
        }

        if (showHideInlineMetricToggle) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BallisticSpecSwitchRow(
                label = stringResource(R.string.hide_inline_metric_buttons_label),
                description = stringResource(R.string.hide_inline_metric_buttons_desc),
                checked = hideInlineMetricButtons,
                onCheckedChange = onToggleHideInlineMetric
            )
        }
    }
}
