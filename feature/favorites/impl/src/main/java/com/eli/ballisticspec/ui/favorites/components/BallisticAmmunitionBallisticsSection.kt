package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.ui.components.picker.BallisticSpecPickerField
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import com.eli.ballisticspec.core.ui.mapper.displayName
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

private val AmmoPresets = AmmoTrajectoryPreset.entries.toImmutableList()

@Composable
fun BallisticAmmunitionBallisticsSection(
    selectedAmmoPreset: AmmoTrajectoryPreset?,
    onAmmoPresetSelected: (AmmoTrajectoryPreset) -> Unit,
    bulletGrain: String,
    onBulletGrainChange: (String) -> Unit,
    ballisticCoefficient: String,
    onBallisticCoefficientChange: (String) -> Unit,
    velocityValue: String,
    onVelocityValueChange: (String) -> Unit,
    isVelocityMps: Boolean,
    isMvTempTableEnabled: Boolean = false,
    onToggleMvTempTable: (Boolean) -> Unit = {},
    mvTempTable: List<com.eli.ballisticspec.core.model.MvTempNode> = emptyList(),
    onAddMvTempNode: (com.eli.ballisticspec.core.model.MvTempNode) -> Unit = {},
    onRemoveMvTempNode: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    grainErrorMessage: String? = null,
    bulletWeightUnit: com.eli.ballisticspec.core.model.BulletWeightUnit = com.eli.ballisticspec.core.model.BulletWeightUnit.GRAINS,
    temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    bcErrorMessage: String? = null,
    velocityErrorMessage: String? = null,
    lastChronoShotVelocity: Float? = null,
    averageChronoVelocity: Float? = null,
    onApplyChronoVelocity: ((Float) -> Unit)? = null,
    onInfoClick: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current

    BallisticSpecSection(
        title = stringResource(R.string.section_ammunition_ballistics),
        icon = BallisticIcons.Balance,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        BallisticSpecPickerField(
            label = stringResource(R.string.quick_ammo_preset_label),
            selectedValueText = selectedAmmoPreset?.displayName ?: stringResource(R.string.custom_load_spec),
            options = AmmoPresets,
            selectedItem = selectedAmmoPreset ?: AmmoTrajectoryPreset.default(),
            optionLabel = { it.displayName },
            onOptionSelected = onAmmoPresetSelected,
            explanation = ParameterExplanations.AMMO_PRESET,
            modifier = Modifier.fillMaxWidth()
        )

        BallisticSpecTextField(
            value = bulletGrain,
            onValueChange = onBulletGrainChange,
            label = stringResource(R.string.label_bullet_grain),
            unit = bulletWeightUnit.symbol,
            errorText = grainErrorMessage?.let {
                if (bulletWeightUnit == com.eli.ballisticspec.core.model.BulletWeightUnit.GRAMS) {
                    "$it (0.06479891\u201364.79891 ${bulletWeightUnit.symbol})"
                } else it
            },
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecTextField(
            value = ballisticCoefficient,
            onValueChange = onBallisticCoefficientChange,
            label = stringResource(R.string.ballistic_coefficient),
            unit = "G1",
            errorText = bcErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        BallisticSpecTextField(
            value = velocityValue,
            onValueChange = onVelocityValueChange,
            label = stringResource(R.string.muzzle_velocity),
            unit = if (isVelocityMps) "m/s" else "fps",
            errorText = velocityErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        val hasValidLastShot = lastChronoShotVelocity != null && !lastChronoShotVelocity.isNaN() && lastChronoShotVelocity in 100f..5000f
        val hasValidAverage = averageChronoVelocity != null && !averageChronoVelocity.isNaN() && averageChronoVelocity in 100f..5000f

        if (onApplyChronoVelocity != null && (hasValidLastShot || hasValidAverage)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasValidLastShot && lastChronoShotVelocity != null) {
                    OutlinedButton(
                        onClick = { onApplyChronoVelocity(lastChronoShotVelocity) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${stringResource(R.string.chrono_use_last_shot)} (${lastChronoShotVelocity.roundToInt()})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                if (hasValidAverage && averageChronoVelocity != null) {
                    OutlinedButton(
                        onClick = { onApplyChronoVelocity(averageChronoVelocity) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${stringResource(R.string.chrono_use_average)} (${averageChronoVelocity.roundToInt()})",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }


        // MV-Temp Table Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.mv_temp_table_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = isMvTempTableEnabled,
                        onCheckedChange = onToggleMvTempTable
                    )
                }

                if (isMvTempTableEnabled) {
                    mvTempTable.forEachIndexed { index, node ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.mv_temp_node_readout_format,
                                    stringResource(R.string.mv_temp_temp_label),
                                    String.format(java.util.Locale.US, "%.1f%s",
                                        if (temperatureUnit == TemperatureUnit.FAHRENHEIT)
                                            UnitConverterUtil.celsiusToFahrenheit(node.temperatureCelsius)
                                        else node.temperatureCelsius,
                                        temperatureUnit.symbol),
                                    stringResource(R.string.mv_temp_velocity_label),
                                    String.format(java.util.Locale.US, "%.0f %s",
                                        if (isVelocityMps) UnitConverterUtil.fpsToMps(node.velocityFps) else node.velocityFps,
                                        if (isVelocityMps) "m/s" else "fps")
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            IconButton(
                                onClick = { onRemoveMvTempNode(index) }
                            ) {
                                Icon(
                                    imageVector = BallisticIcons.Delete,
                                    contentDescription = stringResource(R.string.mv_temp_remove_node),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            onAddMvTempNode(defaultMvTemperatureNode(velocityValue, isVelocityMps, mvTempTable))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.mv_temp_add_node))
                    }
                }
            }
        }
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticAmmunitionBallisticsSectionLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticAmmunitionBallisticsSection(
            selectedAmmoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            onAmmoPresetSelected = {},
            bulletGrain = "62",
            onBulletGrainChange = {},
            ballisticCoefficient = "0.304",
            onBallisticCoefficientChange = {},
            velocityValue = "3050",
            onVelocityValueChange = {},
            isVelocityMps = false
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticAmmunitionBallisticsSectionDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticAmmunitionBallisticsSection(
            selectedAmmoPreset = AmmoTrajectoryPreset.NATO_556_M855,
            onAmmoPresetSelected = {},
            bulletGrain = "62",
            onBulletGrainChange = {},
            ballisticCoefficient = "0.304",
            onBallisticCoefficientChange = {},
            velocityValue = "3050",
            onVelocityValueChange = {},
            isVelocityMps = false
        )
    }
}
