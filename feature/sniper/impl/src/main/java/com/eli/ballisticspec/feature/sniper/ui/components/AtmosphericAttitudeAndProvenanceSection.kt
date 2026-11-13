package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.feature.sniper.ui.DataProvenance
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun AtmosphericAttitudeAndOpticCards(
    targetInput: SniperTargetInput,
    onInclineChanged: (Float) -> Unit,
    onCantChanged: (Float) -> Unit,
    onAzimuthChanged: (Float) -> Unit,
    onMovingTargetSpeedChanged: (Float) -> Unit,
    scopeMagnification: Float,
    onMagnificationChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // CARD 2: Rifle Attitude & Incline
        BallisticSpecCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.sniper_rifle_attitude_section),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Incline Angle (Slant Range) Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.sniper_look_angle_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(text = "${targetInput.lookAngleDegrees.toInt()}°", style = MaterialTheme.typography.labelLarge.withTabularDigits(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = targetInput.lookAngleDegrees, onValueChange = onInclineChanged, valueRange = -45f..45f, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(12.dp))

                // Cant Angle Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.sniper_rifle_cant_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    val isCantSevere = abs(targetInput.cantAngleDegrees) > 2.0f
                    Text(
                        text = "${"%.1f".format(Locale.US, targetInput.cantAngleDegrees)}°",
                        style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = if (isCantSevere) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                Slider(value = targetInput.cantAngleDegrees, onValueChange = onCantChanged, valueRange = -15f..15f, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(12.dp))

                // Compass Azimuth Heading
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.sniper_engagement_azimuth_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    val headingText = when (targetInput.azimuthHeadingDegrees.toInt()) {
                        in 338..360, in 0..22 -> stringResource(R.string.sniper_cardinal_heading_format, stringResource(R.string.sniper_cardinal_north_short), targetInput.azimuthHeadingDegrees.toInt())
                        in 68..112 -> stringResource(R.string.sniper_cardinal_heading_format, stringResource(R.string.sniper_cardinal_east_short), targetInput.azimuthHeadingDegrees.toInt())
                        in 158..202 -> stringResource(R.string.sniper_cardinal_heading_format, stringResource(R.string.sniper_cardinal_south_short), targetInput.azimuthHeadingDegrees.toInt())
                        in 248..292 -> stringResource(R.string.sniper_cardinal_heading_format, stringResource(R.string.sniper_cardinal_west_short), targetInput.azimuthHeadingDegrees.toInt())
                        else -> "${targetInput.azimuthHeadingDegrees.toInt()}°"
                    }
                    Text(text = headingText, style = MaterialTheme.typography.labelLarge.withTabularDigits(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Slider(value = targetInput.azimuthHeadingDegrees, onValueChange = onAzimuthChanged, valueRange = 0f..360f, modifier = Modifier.fillMaxWidth())
            }
        }

        // CARD 3: Target & Optic Dynamics
        BallisticSpecCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.sniper_target_optic_section),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Moving Target Velocity Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.sniper_moving_target_speed_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    val speedMph = targetInput.targetSpeedMps * 2.23694f
                    Text(
                        text = stringResource(
                            R.string.sniper_moving_target_speed_format,
                            targetInput.targetSpeedMps,
                            speedMph
                        ),
                        style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = if (targetInput.targetSpeedMps > 0f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                }
                Slider(value = targetInput.targetSpeedMps, onValueChange = onMovingTargetSpeedChanged, valueRange = 0f..12f, modifier = Modifier.fillMaxWidth())

                Spacer(modifier = Modifier.height(12.dp))

                // Optic Magnification Zoom
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.sniper_optic_magnification_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = stringResource(R.string.sniper_scope_magnification_format, scopeMagnification),
                        style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(value = scopeMagnification, onValueChange = onMagnificationChanged, valueRange = 1f..35f, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun AtmosphericParameterReadoutHeader(
    title: String,
    provenance: DataProvenance,
    valueText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            DataProvenanceBadge(provenance)
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private data class ProvenanceBadgeStyle(
    val label: String,
    val icon: String,
    val containerColor: Color,
    val contentColor: Color
)

@Composable
fun DataProvenanceBadge(
    provenance: DataProvenance,
    modifier: Modifier = Modifier
) {
    val style = when (provenance) {
        DataProvenance.MANUAL_INPUT ->
            ProvenanceBadgeStyle(stringResource(R.string.sniper_sensor_manual), "✏️", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        DataProvenance.INTERNET_WEATHER ->
            ProvenanceBadgeStyle("OPEN-METEO", "🌐", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        DataProvenance.DEVICE_BLE ->
            ProvenanceBadgeStyle("BLE", "📡", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
        DataProvenance.PHONE_SENSOR ->
            ProvenanceBadgeStyle(stringResource(R.string.sniper_source_sensor), "📱", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        DataProvenance.CALCULATED_TOOL ->
            ProvenanceBadgeStyle(stringResource(R.string.sniper_source_da_tool), "🛠️", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
    }

    Surface(
        shape = CircleShape,
        color = style.containerColor,
        modifier = modifier
    ) {
        Text(
            text = "${style.icon} ${style.label}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = style.contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
