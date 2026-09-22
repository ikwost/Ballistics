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
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme
import com.eli.ballisticspec.core.model.AmmoTrajectoryPreset
import com.eli.ballisticspec.core.ui.components.picker.BallisticSpecPickerField
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import com.eli.ballisticspec.core.ui.mapper.displayName
import kotlinx.collections.immutable.toImmutableList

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
    stabilityFactor: Float? = null,
    stabilityClassification: com.eli.ballisticspec.core.model.StabilityClassification? = null,
    isMvTempTableEnabled: Boolean = false,
    onToggleMvTempTable: (Boolean) -> Unit = {},
    mvTempTable: List<com.eli.ballisticspec.core.model.MvTempNode> = emptyList(),
    onAddMvTempNode: (com.eli.ballisticspec.core.model.MvTempNode) -> Unit = {},
    onRemoveMvTempNode: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    grainErrorMessage: String? = null,
    bcErrorMessage: String? = null,
    velocityErrorMessage: String? = null,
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
            unit = "gr",
            errorText = grainErrorMessage,
            isNumericOnly = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        // Live Gyroscopic Stability Badge
        if (stabilityFactor != null && stabilityClassification != null) {
            val badgeColor = when (stabilityClassification) {
                com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL -> Color(0xFF2E7D32)
                com.eli.ballisticspec.core.model.StabilityClassification.MARGINAL -> Color(0xFFF57F17)
                com.eli.ballisticspec.core.model.StabilityClassification.UNSTABLE -> MaterialTheme.colorScheme.error
            }
            val containerColor = when (stabilityClassification) {
                com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL -> Color(0xFFE8F5E9)
                com.eli.ballisticspec.core.model.StabilityClassification.MARGINAL -> Color(0xFFFFFDE7)
                com.eli.ballisticspec.core.model.StabilityClassification.UNSTABLE -> MaterialTheme.colorScheme.errorContainer
            }
            val classificationText = when (stabilityClassification) {
                com.eli.ballisticspec.core.model.StabilityClassification.OPTIMAL -> stringResource(R.string.stability_optimal)
                com.eli.ballisticspec.core.model.StabilityClassification.MARGINAL -> stringResource(R.string.stability_marginal)
                com.eli.ballisticspec.core.model.StabilityClassification.UNSTABLE -> stringResource(R.string.stability_unstable)
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = containerColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.stability_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = String.format(java.util.Locale.US, "%.2f (%s)", stabilityFactor, classificationText),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = badgeColor
                    )
                }
            }
        }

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
            enabled = !isMvTempTableEnabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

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
                    Text(
                        text = stringResource(R.string.mv_temp_controlled_badge),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    mvTempTable.forEachIndexed { index, node ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%s: %.1f°C | %s: %.0f fps",
                                    stringResource(R.string.mv_temp_temp_label),
                                    node.temperatureCelsius,
                                    stringResource(R.string.mv_temp_velocity_label),
                                    node.velocityFps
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
                            val defaultFps = velocityValue.toFloatOrNull() ?: 2800f
                            val defaultTemp = if (mvTempTable.isEmpty()) 15f else (mvTempTable.last().temperatureCelsius + 10f)
                            onAddMvTempNode(com.eli.ballisticspec.core.model.MvTempNode(defaultTemp, defaultFps))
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
    TestAiTheme(darkTheme = false) {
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
    TestAiTheme(darkTheme = true) {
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
