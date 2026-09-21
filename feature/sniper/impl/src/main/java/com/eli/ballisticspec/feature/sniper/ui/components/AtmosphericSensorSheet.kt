package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBanner
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBannerVariant
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.SniperTargetInput
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Bottom Sheet for tactical environmental parameters, sensor status, and EW manual overrides.
 * Grouped into 3 structured Material 3 cards:
 * 1. Atmosphere & Density Altitude (Pressure, Temp, Online Weather)
 * 2. Rifle Attitude & Incline (Look Angle, Cant, Azimuth)
 * 3. Target & Optic Dynamics (Target Speed, Optic Magnification)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtmosphericSensorSheet(
    atmosphere: AtmosphericConditions,
    targetInput: SniperTargetInput,
    isSensorLocked: Boolean,
    isBarometerAvailable: Boolean,
    isFetchingOnlineWeather: Boolean,
    weatherErrorMessage: String?,
    onDismiss: () -> Unit,
    onToggleSensorLock: (Boolean) -> Unit,
    onFetchOnlineWeather: () -> Unit,
    onPressureChanged: (Float) -> Unit,
    onTemperatureChanged: (Float) -> Unit,
    onHumidityChanged: (Float) -> Unit,
    onInclineChanged: (Float) -> Unit,
    onCantChanged: (Float) -> Unit,
    scopeMagnification: Float = 10.0f,
    onAzimuthChanged: (Float) -> Unit = {},
    onMovingTargetSpeedChanged: (Float) -> Unit = {},
    onMagnificationChanged: (Float) -> Unit = {},
    pressureProvenance: com.eli.ballisticspec.feature.sniper.ui.DataProvenance = com.eli.ballisticspec.feature.sniper.ui.DataProvenance.MANUAL_INPUT,
    temperatureProvenance: com.eli.ballisticspec.feature.sniper.ui.DataProvenance = com.eli.ballisticspec.feature.sniper.ui.DataProvenance.MANUAL_INPUT,
    humidityProvenance: com.eli.ballisticspec.feature.sniper.ui.DataProvenance = com.eli.ballisticspec.feature.sniper.ui.DataProvenance.MANUAL_INPUT,
    onOpenDaTool: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = "Atmospheric & Sensor Controls",
        trailingAction = {
            Surface(
                shape = CircleShape,
                color = if (isSensorLocked) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                }
            ) {
                Text(
                    text = if (isSensorLocked) "MANUAL" else if (isBarometerAvailable) "LIVE" else "ESTIMATED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSensorLocked) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sensor Status & Lock Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    val statusDetail = if (isSensorLocked) {
                        "Manual override active"
                    } else if (isBarometerAvailable) {
                        "Hardware barometer active"
                    } else {
                        "ISA standard model fallback"
                    }
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BallisticSpecButton(
                    text = if (isSensorLocked) "Unlock Sensors" else "Lock Sensors",
                    onClick = { onToggleSensorLock(!isSensorLocked) },
                    icon = if (isSensorLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    variant = if (isSensorLocked) BallisticSpecButtonVariant.TONAL else BallisticSpecButtonVariant.OUTLINED,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // CARD 1: Atmosphere & Density Altitude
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
                        text = "ATMOSPHERE & DENSITY ALTITUDE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Station Pressure Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Station Pressure",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                            DataProvenanceBadge(pressureProvenance)
                        }
                        Text(
                            text = "${atmosphere.stationPressureHpa.toInt()} hPa (${"%.2f".format(atmosphere.stationPressureInHg)} inHg)",
                            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = atmosphere.stationPressureHpa,
                        onValueChange = onPressureChanged,
                        valueRange = 600f..1100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Density Altitude (DA): ${atmosphere.densityAltitudeFeet.roundToInt()} ft / ${atmosphere.densityAltitudeMeters.roundToInt()} m",
                            style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                            color = MaterialTheme.colorScheme.outline
                        )
                        androidx.compose.material3.TextButton(
                            onClick = onOpenDaTool,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text("🛠️ DA Tool", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Temperature Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Temperature",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                            DataProvenanceBadge(temperatureProvenance)
                        }
                        Text(
                            text = "${atmosphere.temperatureCelsius.toInt()}°C (${atmosphere.temperatureFahrenheit.toInt()}°F)",
                            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = atmosphere.temperatureCelsius,
                        onValueChange = onTemperatureChanged,
                        valueRange = -20f..50f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // 1-Tap Online Weather Sync
                    BallisticSpecButton(
                        text = if (isFetchingOnlineWeather) "Querying Open-Meteo..." else "Sync Online Weather (Open-Meteo)",
                        onClick = onFetchOnlineWeather,
                        icon = if (!isFetchingOnlineWeather) Icons.Default.CloudDownload else null,
                        enabled = !isFetchingOnlineWeather,
                        variant = BallisticSpecButtonVariant.PRIMARY,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (weatherErrorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BallisticSpecNoticeBanner(
                            title = weatherErrorMessage,
                            variant = BallisticSpecNoticeBannerVariant.ERROR
                        )
                    }
                }
            }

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
                        text = "RIFLE ATTITUDE & INCLINE",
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
                        Text(
                            text = "Look Angle (Incline)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${targetInput.lookAngleDegrees.toInt()}Â°",
                            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = targetInput.lookAngleDegrees,
                        onValueChange = onInclineChanged,
                        valueRange = -45f..45f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Cant Angle Slider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Rifle Cant Angle",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        val isCantSevere = abs(targetInput.cantAngleDegrees) > 2.0f
                        Text(
                            text = "${"%.1f".format(targetInput.cantAngleDegrees)}Â°",
                            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = if (isCantSevere) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = targetInput.cantAngleDegrees,
                        onValueChange = onCantChanged,
                        valueRange = -15f..15f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Compass Azimuth Heading
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Engagement Azimuth",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        val headingText = when (targetInput.azimuthHeadingDegrees.toInt()) {
                            in 338..360, in 0..22 -> "N (${targetInput.azimuthHeadingDegrees.toInt()}Â°)"
                            in 68..112 -> "E (${targetInput.azimuthHeadingDegrees.toInt()}Â°)"
                            in 158..202 -> "S (${targetInput.azimuthHeadingDegrees.toInt()}Â°)"
                            in 248..292 -> "W (${targetInput.azimuthHeadingDegrees.toInt()}Â°)"
                            else -> "${targetInput.azimuthHeadingDegrees.toInt()}Â°"
                        }
                        Text(
                            text = headingText,
                            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = targetInput.azimuthHeadingDegrees,
                        onValueChange = onAzimuthChanged,
                        valueRange = 0f..360f,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                        text = "TARGET & OPTIC DYNAMICS",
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
                        Text(
                            text = "Moving Target Speed",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        val speedMph = targetInput.targetSpeedMps * 2.23694f
                        Text(
                            text = "${"%.1f".format(targetInput.targetSpeedMps)} m/s (${"%.1f".format(speedMph)} mph)",
                            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = if (targetInput.targetSpeedMps > 0f) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = targetInput.targetSpeedMps,
                        onValueChange = onMovingTargetSpeedChanged,
                        valueRange = 0f..12f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Optic Magnification Zoom
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Optic Magnification Zoom",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${"%.1f".format(scopeMagnification)}x",
                            style = MaterialTheme.typography.labelLarge.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = scopeMagnification,
                        onValueChange = onMagnificationChanged,
                        valueRange = 1f..35f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun DataProvenanceBadge(
    provenance: com.eli.ballisticspec.feature.sniper.ui.DataProvenance,
    modifier: Modifier = Modifier
) {
    val (label, icon, containerColor, contentColor) = when (provenance) {
        com.eli.ballisticspec.feature.sniper.ui.DataProvenance.MANUAL_INPUT ->
            listOf("MANUAL", "✏️", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
        com.eli.ballisticspec.feature.sniper.ui.DataProvenance.INTERNET_WEATHER ->
            listOf("OPEN-METEO", "🌐", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        com.eli.ballisticspec.feature.sniper.ui.DataProvenance.DEVICE_BLE ->
            listOf("BLE", "📡", androidx.compose.ui.graphics.Color(0xFF00E5FF).copy(alpha = 0.2f), androidx.compose.ui.graphics.Color(0xFF00E5FF))
        com.eli.ballisticspec.feature.sniper.ui.DataProvenance.PHONE_SENSOR ->
            listOf("SENSOR", "📱", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        com.eli.ballisticspec.feature.sniper.ui.DataProvenance.CALCULATED_TOOL ->
            listOf("DA TOOL", "🛠️", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
    }

    Surface(
        shape = CircleShape,
        color = containerColor as androidx.compose.ui.graphics.Color,
        modifier = modifier
    ) {
        Text(
            text = "$icon $label",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor as androidx.compose.ui.graphics.Color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}


