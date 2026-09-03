package com.eli.testai.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.testai.core.model.AtmosphericConditions
import com.eli.testai.core.model.SniperTargetInput
import kotlin.math.roundToInt

/**
 * Bottom Sheet for tactical environmental parameters, sensor status, and EW manual overrides.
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
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header: Title & Sensor Lock Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Atmospheric & Sensor Controls",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val statusText = if (isSensorLocked) {
                        "LOCKED (Manual Tactical Override)"
                    } else if (isBarometerAvailable) {
                        "LIVE (Hardware Barometer Active)"
                    } else {
                        "ESTIMATED (No Barometer Hardware)"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSensorLocked) Color(0xFFFF9800) else Color(0xFF4CAF50),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = { onToggleSensorLock(!isSensorLocked) },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isSensorLocked) Color(0xFFFF9800).copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Icon(
                        imageVector = if (isSensorLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSensorLocked) "Unlock" else "Lock")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1-Tap Online Weather Sync
            Button(
                onClick = onFetchOnlineWeather,
                enabled = !isFetchingOnlineWeather,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isFetchingOnlineWeather) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Querying Open-Meteo...")
                } else {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync Free Online Weather (Open-Meteo)")
                }
            }

            if (weatherErrorMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = weatherErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(16.dp))

            // Station Pressure Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Station Pressure",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${atmosphere.stationPressureHpa.toInt()} hPa (${"%.2f".format(atmosphere.stationPressureInHg)} inHg)",
                    style = MaterialTheme.typography.labelLarge,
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
            Text(
                text = "Density Altitude (DA): ${atmosphere.densityAltitudeFeet.roundToInt()} ft / ${atmosphere.densityAltitudeMeters.roundToInt()} m",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Temperature Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Temperature",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${atmosphere.temperatureCelsius.toInt()}°C (${atmosphere.temperatureFahrenheit.toInt()}°F)",
                    style = MaterialTheme.typography.labelLarge,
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

            Spacer(modifier = Modifier.height(16.dp))

            // Incline Angle (Slant Range) Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Look Angle (Incline)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${targetInput.lookAngleDegrees.toInt()}°",
                    style = MaterialTheme.typography.labelLarge,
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

            Spacer(modifier = Modifier.height(16.dp))

            // Cant Angle Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Rifle Cant Angle",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${"%.1f".format(targetInput.cantAngleDegrees)}°",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (kotlin.math.abs(targetInput.cantAngleDegrees) > 2.0f) Color(0xFFFF5722) else MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = targetInput.cantAngleDegrees,
                onValueChange = onCantChanged,
                valueRange = -15f..15f,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(16.dp))

            // Compass Azimuth Heading (for Coriolis / Eötvös calculations)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Engagement Azimuth",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val headingText = when (targetInput.azimuthHeadingDegrees.toInt()) {
                    in 338..360, in 0..22 -> "N (${targetInput.azimuthHeadingDegrees.toInt()}°)"
                    in 68..112 -> "E (${targetInput.azimuthHeadingDegrees.toInt()}°)"
                    in 158..202 -> "S (${targetInput.azimuthHeadingDegrees.toInt()}°)"
                    in 248..292 -> "W (${targetInput.azimuthHeadingDegrees.toInt()}°)"
                    else -> "${targetInput.azimuthHeadingDegrees.toInt()}°"
                }
                Text(
                    text = headingText,
                    style = MaterialTheme.typography.labelLarge,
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

            Spacer(modifier = Modifier.height(16.dp))

            // Moving Target Velocity Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Moving Target Speed",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                val speedMph = targetInput.targetSpeedMps * 2.23694f
                Text(
                    text = "${"%.1f".format(targetInput.targetSpeedMps)} m/s (${"%.1f".format(speedMph)} mph)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (targetInput.targetSpeedMps > 0f) Color(0xFF00E676) else MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = targetInput.targetSpeedMps,
                onValueChange = onMovingTargetSpeedChanged,
                valueRange = 0f..12f, // 0 to ~27 mph
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Optic Magnification Zoom (SFP Stadia Scaling)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Optic Magnification Zoom",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${"%.1f".format(scopeMagnification)}x",
                    style = MaterialTheme.typography.labelLarge,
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
