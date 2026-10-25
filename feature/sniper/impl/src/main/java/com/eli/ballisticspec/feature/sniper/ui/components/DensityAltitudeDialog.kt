package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.feature.sniper.ui.DensityAltitudeRejection
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.UnitConverterUtil
import com.eli.ballisticspec.core.model.AltitudeUnit

/**
 * Collects density altitude and temperature for the environment calculation.
 * The ViewModel uses the current humidity when it computes station pressure.
 */
@Composable
fun DensityAltitudeDialog(
    initialDaFeet: Float,
    initialTempCelsius: Float,
    onDismiss: () -> Unit,
    onApply: (daMeters: Float, tempCelsius: Float) -> Unit,
    temperatureUnit: TemperatureUnit = TemperatureUnit.FAHRENHEIT,
    altitudeUnit: AltitudeUnit = AltitudeUnit.FEET,
    modifier: Modifier = Modifier,
    rejection: DensityAltitudeRejection? = null,
    onDraftEdit: () -> Unit = {}
) {
    var daFeet by remember {
        mutableFloatStateOf(if (initialDaFeet.isFinite()) initialDaFeet.coerceIn(-2000f, 20000f) else 0f)
    }
    var tempCelsius by remember {
        mutableFloatStateOf(if (initialTempCelsius.isFinite()) initialTempCelsius.coerceIn(-40f, 60f) else 15f)
    }
    var hasValidDaDraft by remember { mutableStateOf(initialDaFeet.isFinite()) }
    var hasValidTempDraft by remember { mutableStateOf(initialTempCelsius.isFinite()) }

    // Drafts and invalid-initial flags belong to this open dialog session.
    val feedback = if (!hasValidDaDraft || !hasValidTempDraft) DensityAltitudeRejection.InvalidInput else rejection
    val feedbackResource = when (feedback) {
        DensityAltitudeRejection.InvalidInput -> R.string.sniper_da_error_invalid_input
        DensityAltitudeRejection.InvalidHumidity -> R.string.sniper_da_error_invalid_humidity
        DensityAltitudeRejection.UnsupportedCombination -> R.string.sniper_da_error_unsupported_combination
        null -> null
    }
    val daMeters = UnitConverterUtil.feetToMeters(daFeet)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.sniper_da_tool_title),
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
                // Density Altitude Slider & Value
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.sniper_da_density_altitude_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = atmosphereAltitudeLabel(daMeters, altitudeUnit),
                            style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = daFeet,
                        onValueChange = {
                            if (it.isFinite() && it != daFeet) {
                                daFeet = it; hasValidDaDraft = true; onDraftEdit()
                            }
                        },
                        valueRange = -2000f..20000f,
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
                            text = stringResource(R.string.sniper_da_ambient_temperature_label),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = atmosphereTemperatureLabel(tempCelsius, temperatureUnit),
                            style = MaterialTheme.typography.labelMedium.withTabularDigits(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = tempCelsius,
                        onValueChange = {
                            if (it.isFinite() && it != tempCelsius) {
                                tempCelsius = it; hasValidTempDraft = true; onDraftEdit()
                            }
                        },
                        valueRange = -40f..60f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (feedbackResource != null) {
                    Text(stringResource(feedbackResource), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(daMeters, tempCelsius) },
                enabled = hasValidDaDraft && hasValidTempDraft
            ) {
                Text(stringResource(R.string.sniper_da_apply_to_environment), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        modifier = modifier
    )
}
