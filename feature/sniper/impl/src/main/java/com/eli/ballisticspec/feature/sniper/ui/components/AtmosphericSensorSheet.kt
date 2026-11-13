package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecBottomSheet
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButton
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecButtonVariant
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecCard
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBanner
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecNoticeBannerVariant
import com.eli.ballisticspec.core.designsystem.ui.theme.withTabularDigits
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.feature.sniper.ui.DataProvenance

/**
 * Bottom Sheet for tactical environmental parameters, sensor status, and EW manual overrides.
 * Grouped into 3 structured Material 3 cards:
 * 1. Atmosphere & Density Altitude (Pressure, Temp, Online Weather)
 * 2. Rifle Attitude & Incline (Look Angle, Cant, Azimuth)
 * 3. Target & Optic Dynamics (Target Speed, Optic Magnification)
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AtmosphericSensorSheet(
    atmosphere: AtmosphericConditions,
    targetInput: SniperTargetInput,
    isSensorLocked: Boolean,
    isBarometerAvailable: Boolean,
    isFetchingOnlineWeather: Boolean,
    weatherErrorMessage: UiText? = null,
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
    pressureProvenance: DataProvenance = DataProvenance.MANUAL_INPUT,
    temperatureProvenance: DataProvenance = DataProvenance.MANUAL_INPUT,
    humidityProvenance: DataProvenance = DataProvenance.MANUAL_INPUT,
    onOpenDaTool: () -> Unit = {},
    temperatureUnit: TemperatureUnit = TemperatureUnit.FAHRENHEIT,
    altitudeUnit: AltitudeUnit = AltitudeUnit.FEET,
    pressureUnit: PressureUnit = PressureUnit.INCHES_OF_MERCURY,
    modifier: Modifier = Modifier
) {
    BallisticSpecBottomSheet(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.sniper_atmosphere_sensor_title),
        trailingAction = {
            val statusColor = when {
                isSensorLocked -> MaterialTheme.colorScheme.tertiaryContainer
                pressureProvenance == DataProvenance.DEVICE_BLE -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
            }
            val statusContentColor = when {
                isSensorLocked -> MaterialTheme.colorScheme.onTertiaryContainer
                pressureProvenance == DataProvenance.DEVICE_BLE -> MaterialTheme.colorScheme.onSecondaryContainer
                else -> MaterialTheme.colorScheme.onPrimaryContainer
            }
            val statusLabel = when {
                isSensorLocked -> stringResource(R.string.sniper_sensor_manual)
                pressureProvenance == DataProvenance.DEVICE_BLE -> "BLE"
                pressureProvenance == DataProvenance.INTERNET_WEATHER -> "OPEN-METEO"
                pressureProvenance == DataProvenance.CALCULATED_TOOL -> stringResource(R.string.sniper_source_da_tool)
                isBarometerAvailable -> stringResource(R.string.sniper_sensor_live)
                else -> stringResource(R.string.sniper_sensor_estimated)
            }
            Surface(
                shape = CircleShape,
                color = statusColor
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusContentColor,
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
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column {
                    val statusDetail = if (isSensorLocked) {
                        stringResource(R.string.sniper_sensor_manual_detail)
                    } else if (isBarometerAvailable) {
                        stringResource(R.string.sniper_sensor_live_detail)
                    } else {
                        stringResource(R.string.sniper_sensor_estimated_detail)
                    }
                    Text(
                        text = statusDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                BallisticSpecButton(
                    text = if (isSensorLocked) {
                        stringResource(R.string.sniper_sensor_unlock)
                    } else {
                        stringResource(R.string.sniper_sensor_lock)
                    },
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
                        text = stringResource(R.string.sniper_atmosphere_section),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Station Pressure Slider
                    AtmosphericParameterReadoutHeader(
                        title = stringResource(R.string.unit_pressure),
                        provenance = pressureProvenance,
                        valueText = atmospherePressureLabel(atmosphere.stationPressureHpa, pressureUnit)
                    )
                    Slider(
                        value = atmosphere.stationPressureHpa,
                        onValueChange = onPressureChanged,
                        valueRange = 600f..1100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.sniper_density_altitude_readout_format,
                                atmosphereAltitudeLabel(atmosphere.densityAltitudeMeters, altitudeUnit)
                            ),
                            style = MaterialTheme.typography.labelSmall.withTabularDigits(),
                            color = MaterialTheme.colorScheme.outline
                        )
                        TextButton(
                            onClick = onOpenDaTool,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = "🛠️ ${stringResource(R.string.sniper_da_tool_button)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Temperature Slider
                    AtmosphericParameterReadoutHeader(
                        title = stringResource(R.string.unit_temperature),
                        provenance = temperatureProvenance,
                        valueText = atmosphereTemperatureLabel(atmosphere.temperatureCelsius, temperatureUnit)
                    )
                    Slider(
                        value = atmosphere.temperatureCelsius,
                        onValueChange = onTemperatureChanged,
                        valueRange = -20f..50f,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // 1-Tap Online Weather Sync
                    BallisticSpecButton(
                        text = if (isFetchingOnlineWeather) {
                            stringResource(R.string.sniper_weather_querying)
                        } else {
                            stringResource(R.string.sniper_weather_sync)
                        },
                        onClick = onFetchOnlineWeather,
                        icon = if (!isFetchingOnlineWeather) Icons.Default.CloudDownload else null,
                        enabled = !isFetchingOnlineWeather,
                        variant = BallisticSpecButtonVariant.PRIMARY,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (weatherErrorMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        BallisticSpecNoticeBanner(
                            title = weatherErrorMessage.asString(),
                            variant = BallisticSpecNoticeBannerVariant.ERROR
                        )
                    }
                }
            }

            // CARDS 2 & 3: Attitude & Optic Cards
            AtmosphericAttitudeAndOpticCards(
                targetInput = targetInput,
                onInclineChanged = onInclineChanged,
                onCantChanged = onCantChanged,
                onAzimuthChanged = onAzimuthChanged,
                onMovingTargetSpeedChanged = onMovingTargetSpeedChanged,
                scopeMagnification = scopeMagnification,
                onMagnificationChanged = onMagnificationChanged
            )
        }
    }
}
