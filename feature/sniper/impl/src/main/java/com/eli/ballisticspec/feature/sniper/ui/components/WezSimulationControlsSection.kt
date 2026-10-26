package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.AimingMethod
import com.eli.ballisticspec.core.model.WezConfidencePreset
import com.eli.ballisticspec.core.model.WezTargetSilhouette
import kotlin.math.roundToInt

@Composable
internal fun WezSimulationControlsSection(
    selectedPreset: WezConfidencePreset,
    onSelectPreset: (WezConfidencePreset) -> Unit,
    selectedSilhouette: WezTargetSilhouette,
    onSelectSilhouette: (WezTargetSilhouette) -> Unit,
    aspectAngleDeg: Float,
    onAspectAngleChange: (Float) -> Unit,
    mvSdFps: Float,
    onMvSdFpsChange: (Float) -> Unit,
    rangeSdPercent: Float,
    onRangeSdPercentChange: (Float) -> Unit,
    windSdMps: Float,
    onWindSdMpsChange: (Float) -> Unit,
    rifleMoa: Float,
    onRifleMoaChange: (Float) -> Unit,
    bcSdPercent: Float,
    onBcSdPercentChange: (Float) -> Unit,
    aimingMethod: AimingMethod,
    onAimingMethodChange: (AimingMethod) -> Unit,
    terrainClutterEnabled: Boolean,
    onTerrainClutterEnabledChange: (Boolean) -> Unit,
    onRunSimulation: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // CONFIDENCE PRESETS ROW
        BallisticSpecCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = stringResource(R.string.wez_confidence_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WezConfidencePreset.entries.forEach { preset ->
                        val presetLabel = when (preset) {
                            WezConfidencePreset.HIGH -> stringResource(R.string.wez_confidence_high)
                            WezConfidencePreset.MEDIUM -> stringResource(R.string.wez_confidence_medium)
                            WezConfidencePreset.LOW -> stringResource(R.string.wez_confidence_low)
                            WezConfidencePreset.CUSTOM -> stringResource(R.string.wez_confidence_custom)
                        }
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(presetLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        // TARGET SILHOUETTE SELECTOR
        BallisticSpecCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = stringResource(R.string.wez_silhouette_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WezTargetSilhouette.entries.forEach { sil ->
                        val silLabel = when (sil) {
                            WezTargetSilhouette.GONG_12_INCH -> stringResource(R.string.wez_silhouette_gong_12)
                            WezTargetSilhouette.IPSC_A_ZONE -> stringResource(R.string.wez_silhouette_ipsc_a)
                            WezTargetSilhouette.IPSC_FULL -> stringResource(R.string.wez_silhouette_ipsc_full)
                            WezTargetSilhouette.NATO_E_TYPE -> stringResource(R.string.wez_silhouette_nato_e)
                            WezTargetSilhouette.COYOTE_VITALS -> stringResource(R.string.wez_silhouette_coyote)
                            WezTargetSilhouette.WHITETAIL_DEER_VITALS -> stringResource(R.string.wez_silhouette_whitetail)
                            WezTargetSilhouette.ELK_VITALS -> stringResource(R.string.wez_silhouette_elk)
                        }
                        FilterChip(
                            selected = selectedSilhouette == sil,
                            onClick = { onSelectSilhouette(sil) },
                            label = { Text(silLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.wez_aspect_angle), style = MaterialTheme.typography.labelMedium)
                    Text(text = stringResource(R.string.wez_yaw_format, aspectAngleDeg.roundToInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium.withTabularDigits())
                }
                Slider(value = aspectAngleDeg, onValueChange = onAspectAngleChange, valueRange = 0f..60f, modifier = Modifier.fillMaxWidth())
            }
        }

        // UNCERTAINTY SLIDERS
        BallisticSpecCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text = stringResource(R.string.wez_uncertainty_title), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))

                // MV SD
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.wez_muzzle_velocity_sd), style = MaterialTheme.typography.labelMedium)
                    Text(text = stringResource(R.string.wez_uncertainty_fps_format, mvSdFps.roundToInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium.withTabularDigits())
                }
                Slider(value = mvSdFps, onValueChange = onMvSdFpsChange, valueRange = 3f..40f, modifier = Modifier.fillMaxWidth())

                // Range SD
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.wez_range_error_sd), style = MaterialTheme.typography.labelMedium)
                    Text(text = stringResource(R.string.wez_uncertainty_percent_format, rangeSdPercent), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium.withTabularDigits())
                }
                Slider(value = rangeSdPercent, onValueChange = onRangeSdPercentChange, valueRange = 0.2f..5.0f, modifier = Modifier.fillMaxWidth())

                // Wind SD
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.wez_wind_speed_uncertainty), style = MaterialTheme.typography.labelMedium)
                    Text(text = stringResource(R.string.wez_uncertainty_mps_format, windSdMps), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium.withTabularDigits())
                }
                Slider(value = windSdMps, onValueChange = onWindSdMpsChange, valueRange = 0.2f..4.0f, modifier = Modifier.fillMaxWidth())

                // Rifle Precision MOA
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.wez_rifle_precision), style = MaterialTheme.typography.labelMedium)
                    Text(text = stringResource(R.string.wez_uncertainty_moa_format, rifleMoa), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium.withTabularDigits())
                }
                Slider(value = rifleMoa, onValueChange = onRifleMoaChange, valueRange = 0.20f..2.0f, modifier = Modifier.fillMaxWidth())

                // Drag Factor / BC SD
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(text = stringResource(R.string.wez_bc_sd), style = MaterialTheme.typography.labelMedium)
                    Text(text = stringResource(R.string.wez_uncertainty_percent_format, bcSdPercent), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium.withTabularDigits())
                }
                Slider(value = bcSdPercent, onValueChange = onBcSdPercentChange, valueRange = 0.2f..3.5f, modifier = Modifier.fillMaxWidth())

                // Aiming Method & Terrain Clutter Toggles
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.wez_click_bias), style = MaterialTheme.typography.labelMedium)
                    Switch(checked = aimingMethod == AimingMethod.TURRET_DIAL, onCheckedChange = { onAimingMethodChange(if (it) AimingMethod.TURRET_DIAL else AimingMethod.RETICLE_HOLD) })
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.wez_terrain_clutter), style = MaterialTheme.typography.labelMedium)
                    Switch(checked = terrainClutterEnabled, onCheckedChange = onTerrainClutterEnabledChange)
                }
            }
        }

        // RUN SIMULATION ACTION BUTTON
        BallisticSpecButton(
            text = stringResource(R.string.wez_run_simulation),
            onClick = onRunSimulation,
            icon = Icons.Default.Casino,
            variant = BallisticSpecButtonVariant.PRIMARY,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Stable summary tokens plus historical labels; preserve unknown stored text. */
@Composable
internal fun wezVarianceDriverLabel(value: String): String {
    val resource = when (value) {
        "wez_variance_wind", "Wind Speed & Direction Estimation" -> R.string.wez_variance_wind
        "wez_variance_cant" -> R.string.wez_variance_cant
        "wez_variance_precision", "Rifle Mechanical Cone of Fire" -> R.string.wez_variance_precision
        "wez_variance_azimuth" -> R.string.wez_variance_azimuth
        "wez_variance_range", "Target Distance Uncertainty" -> R.string.wez_variance_range
        "wez_variance_muzzle_velocity", "Muzzle Velocity Variation (ES/SD)" -> R.string.wez_variance_muzzle_velocity
        "wez_variance_drag" -> R.string.wez_variance_drag
        "wez_variance_temperature" -> R.string.wez_variance_temperature
        "wez_variance_pressure" -> R.string.wez_variance_pressure
        "wez_variance_inclination" -> R.string.wez_variance_inclination
        "wez_variance_none" -> R.string.wez_variance_none
        else -> null
    }
    return resource?.let { stringResource(it) } ?: value
}
