package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Dedicated Density Altitude tool that inverts the barometric formula to compute
 * station pressure from user-specified DA and temperature.
 *
 * Formula:
 * P_station = P0 * (1 - (L * DA) / T0)^( (g * M) / (R * L) )
 * where P0 = 1013.25 hPa, T0 = 288.15 K, L = 0.0065 K/m, exponent = 5.25588
 */
@Composable
fun DensityAltitudeDialog(
    initialDaFeet: Float,
    initialTempCelsius: Float,
    isMetric: Boolean,
    onDismiss: () -> Unit,
    onApply: (daMeters: Float, tempCelsius: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var daFeet by remember { mutableFloatStateOf(initialDaFeet.coerceIn(-2000f, 20000f)) }
    var tempCelsius by remember { mutableFloatStateOf(initialTempCelsius.coerceIn(-40f, 60f)) }

    val daMeters = daFeet * 0.3048f
    val tempFahrenheit = tempCelsius * 9f / 5f + 32f

    // Calculate station pressure from DA
    val base = (1.0 - (0.0065 * daMeters) / 288.15).coerceAtLeast(0.01)
    val computedPressureHpa = (1013.25 * base.pow(5.25588)).toFloat()
    val computedPressureInHg = computedPressureHpa * 0.0295299830714f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Density Altitude (DA) Tool",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Inverts the barometric formula to compute true station pressure from desired Density Altitude and ambient temperature.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Density Altitude Slider & Value
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Density Altitude",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isMetric) "${daMeters.roundToInt()} m" else "${daFeet.roundToInt()} ft",
                            style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = daFeet,
                        onValueChange = { daFeet = it },
                        valueRange = -2000f..15000f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Ambient Temperature Slider & Value
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ambient Temperature",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isMetric) "${tempCelsius.roundToInt()}°C" else "${tempFahrenheit.roundToInt()}°F",
                            style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = tempCelsius,
                        onValueChange = { tempCelsius = it },
                        valueRange = -30f..50f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Computed Output Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Text(
                        text = "COMPUTED STATION PRESSURE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.1f hPa (%.2f inHg)",
                            computedPressureHpa,
                            computedPressureInHg
                        ),
                        style = MaterialTheme.typography.titleLarge.withTabularDigits(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(daMeters, tempCelsius) }
            ) {
                Text("Apply to Environment", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        modifier = modifier
    )
}
