package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSegmentedControl
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticSpecTheme
import kotlinx.collections.immutable.persistentListOf

@Composable
fun BallisticSniperZeroSection(
    zeroTemperatureCelsius: String,
    temperatureUnit: String = com.eli.ballisticspec.core.model.TemperatureUnit.CELSIUS.symbol,
    onZeroTemperatureChange: (String) -> Unit,
    zeroTemperatureErrorMessage: String? = null,
    zeroPressureHpa: String,
    pressureUnit: String = com.eli.ballisticspec.core.model.PressureUnit.HECTOPASCALS.symbol,
    onZeroPressureChange: (String) -> Unit,
    zeroPressureErrorMessage: String? = null,
    zeroRelativeHumidityPercent: String,
    onZeroRelativeHumidityChange: (String) -> Unit,
    zeroRelativeHumidityErrorMessage: String? = null,
    zeroPowderTempCelsius: String,
    powderTemperatureUnit: String = com.eli.ballisticspec.core.model.TemperatureUnit.CELSIUS.symbol,
    onZeroPowderTempChange: (String) -> Unit,
    zeroPowderTempErrorMessage: String? = null,
    zeroLookAngleDegrees: String,
    onZeroLookAngleChange: (String) -> Unit,
    zeroLookAngleErrorMessage: String? = null,
    zeroAzimuthDegrees: String,
    onZeroAzimuthChange: (String) -> Unit,
    zeroAzimuthErrorMessage: String? = null,
    zeroCrosswindMps: String,
    crosswindUnit: String = com.eli.ballisticspec.core.model.WindSpeedUnit.METERS_PER_SECOND.symbol,
    onZeroCrosswindChange: (String) -> Unit,
    zeroCrosswindErrorMessage: String? = null,
    zeroOffsetElevationCm: String,
    onZeroOffsetElevationChange: (String) -> Unit,
    zeroOffsetElevationErrorMessage: String? = null,
    zeroOffsetWindageCm: String,
    onZeroOffsetWindageChange: (String) -> Unit,
    zeroOffsetWindageErrorMessage: String? = null,
    zeroHeightInches: String = "0.0",
    onZeroHeightChange: (String) -> Unit = {},
    zeroHeightErrorMessage: String? = null,
    zeroHeightDirection: com.eli.ballisticspec.core.model.VerticalDirection = com.eli.ballisticspec.core.model.VerticalDirection.UP,
    onZeroHeightDirectionChange: (com.eli.ballisticspec.core.model.VerticalDirection) -> Unit = {},
    zeroOffsetInches: String = "0.0",
    onZeroOffsetChange: (String) -> Unit = {},
    zeroOffsetErrorMessage: String? = null,
    zeroOffsetDirection: com.eli.ballisticspec.core.model.HorizontalDirection = com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT,
    onZeroOffsetDirectionChange: (com.eli.ballisticspec.core.model.HorizontalDirection) -> Unit = {},
    twistDirection: com.eli.ballisticspec.core.model.TwistDirection = com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
    onTwistDirectionSelected: (com.eli.ballisticspec.core.model.TwistDirection) -> Unit = {},
    bulletDimensionUnit: com.eli.ballisticspec.core.model.BulletDimensionUnit = com.eli.ballisticspec.core.model.BulletDimensionUnit.INCHES,
    barrelTwistInches: String = "8.0",
    onBarrelTwistChange: (String) -> Unit = {},
    barrelTwistErrorMessage: String? = null,
    bulletLengthInches: String = "0.85",
    onBulletLengthChange: (String) -> Unit = {},
    bulletLengthErrorMessage: String? = null,
    stabilityFactor: Float? = null,
    stabilityClassification: com.eli.ballisticspec.core.model.StabilityClassification? = null,
    ssfElevation: String = "1.0000",
    onSsfElevationChange: (String) -> Unit = {},
    ssfElevationErrorMessage: String? = null,
    ssfWindage: String = "1.0000",
    onSsfWindageChange: (String) -> Unit = {},
    ssfWindageErrorMessage: String? = null,
    modifier: Modifier = Modifier,
    onInfoClick: (() -> Unit)? = null
) {
    val focusManager = LocalFocusManager.current

    BallisticSpecSection(
        title = stringResource(R.string.section_sniper_zeroing),
        icon = BallisticIcons.Target,
        modifier = modifier,
        onInfoClick = onInfoClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.zeroing_complex_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Atmospheric Conditions
            Text(
                text = stringResource(R.string.zero_atmosphere_header),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            BallisticSpecTextField(
                value = zeroTemperatureCelsius,
                onValueChange = onZeroTemperatureChange,
                label = stringResource(R.string.zero_temperature_label),
                unit = temperatureUnit,
                isNumericOnly = true,
                errorText = zeroTemperatureErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroPressureHpa,
                onValueChange = onZeroPressureChange,
                label = stringResource(R.string.zero_pressure_label),
                unit = pressureUnit,
                isNumericOnly = true,
                errorText = zeroPressureErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroRelativeHumidityPercent,
                onValueChange = onZeroRelativeHumidityChange,
                label = stringResource(R.string.zero_humidity_label),
                unit = "%",
                isNumericOnly = true,
                errorText = zeroRelativeHumidityErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroPowderTempCelsius,
                onValueChange = onZeroPowderTempChange,
                label = stringResource(R.string.zero_powder_temp_label),
                unit = powderTemperatureUnit,
                isNumericOnly = true,
                errorText = zeroPowderTempErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            // Geometry at Zero
            Text(
                text = stringResource(R.string.zero_geometry_header),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            BallisticSpecTextField(
                value = zeroLookAngleDegrees,
                onValueChange = onZeroLookAngleChange,
                label = stringResource(R.string.zero_look_angle_label),
                unit = "°",
                isNumericOnly = true,
                errorText = zeroLookAngleErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroAzimuthDegrees,
                onValueChange = onZeroAzimuthChange,
                label = stringResource(R.string.zero_azimuth_label),
                unit = "°",
                isNumericOnly = true,
                errorText = zeroAzimuthErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroCrosswindMps,
                onValueChange = onZeroCrosswindChange,
                label = stringResource(R.string.zero_crosswind_label),
                unit = crosswindUnit,
                isNumericOnly = true,
                errorText = zeroCrosswindErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            // POI Offsets
            Text(
                text = stringResource(R.string.zero_offsets_header),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.zero_height_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                BallisticSpecSegmentedControl(
                    items = persistentListOf(
                        com.eli.ballisticspec.core.model.VerticalDirection.UP,
                        com.eli.ballisticspec.core.model.VerticalDirection.DOWN
                    ),
                    selectedIndex = if (zeroHeightDirection == com.eli.ballisticspec.core.model.VerticalDirection.DOWN) 1 else 0,
                    itemLabel = { dir ->
                        if (dir == com.eli.ballisticspec.core.model.VerticalDirection.DOWN) stringResource(R.string.direction_down)
                        else stringResource(R.string.direction_up)
                    },
                    onItemSelected = { index ->
                        onZeroHeightDirectionChange(
                            if (index == 1) com.eli.ballisticspec.core.model.VerticalDirection.DOWN
                            else com.eli.ballisticspec.core.model.VerticalDirection.UP
                        )
                    }
                )
            }

            BallisticSpecTextField(
                value = zeroHeightInches,
                onValueChange = onZeroHeightChange,
                label = stringResource(R.string.zero_height_label),
                unit = "in",
                isNumericOnly = true,
                errorText = zeroHeightErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.zero_offset_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                BallisticSpecSegmentedControl(
                    items = persistentListOf(
                        com.eli.ballisticspec.core.model.HorizontalDirection.LEFT,
                        com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT
                    ),
                    selectedIndex = if (zeroOffsetDirection == com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT) 1 else 0,
                    itemLabel = { dir ->
                        if (dir == com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT) stringResource(R.string.direction_right)
                        else stringResource(R.string.direction_left)
                    },
                    onItemSelected = { index ->
                        onZeroOffsetDirectionChange(
                            if (index == 1) com.eli.ballisticspec.core.model.HorizontalDirection.RIGHT
                            else com.eli.ballisticspec.core.model.HorizontalDirection.LEFT
                        )
                    }
                )
            }

            BallisticSpecTextField(
                value = zeroOffsetInches,
                onValueChange = onZeroOffsetChange,
                label = stringResource(R.string.zero_offset_label),
                unit = "in",
                isNumericOnly = true,
                errorText = zeroOffsetErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroOffsetElevationCm,
                onValueChange = onZeroOffsetElevationChange,
                label = stringResource(R.string.zero_offset_elevation_label),
                unit = "cm",
                isNumericOnly = true,
                errorText = zeroOffsetElevationErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroOffsetWindageCm,
                onValueChange = onZeroOffsetWindageChange,
                label = stringResource(R.string.zero_offset_windage_label),
                unit = "cm",
                isNumericOnly = true,
                errorText = zeroOffsetWindageErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            // Rifling & Bullet Dynamics (Advanced Sniper Parameters)
            Text(
                text = stringResource(R.string.stability_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.twist_direction_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                BallisticSpecSegmentedControl(
                    items = persistentListOf(
                        com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND,
                        com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND
                    ),
                    selectedIndex = if (twistDirection == com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND) 1 else 0,
                    itemLabel = { dir ->
                        if (dir == com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND) stringResource(R.string.twist_left_hand)
                        else stringResource(R.string.twist_right_hand)
                    },
                    onItemSelected = { index ->
                        onTwistDirectionSelected(
                            if (index == 1) com.eli.ballisticspec.core.model.TwistDirection.LEFT_HAND
                            else com.eli.ballisticspec.core.model.TwistDirection.RIGHT_HAND
                        )
                    }
                )
            }

            BallisticSpecTextField(
                value = barrelTwistInches,
                onValueChange = onBarrelTwistChange,
                label = stringResource(R.string.barrel_twist_label),
                unit = "1:${bulletDimensionUnit.symbol}",
                isNumericOnly = true,
                errorText = barrelTwistErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = bulletLengthInches,
                onValueChange = onBulletLengthChange,
                label = stringResource(R.string.bullet_length_label),
                unit = bulletDimensionUnit.symbol,
                isNumericOnly = true,
                errorText = bulletLengthErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            // Live Gyroscopic Stability Indicator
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
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.stability_title),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format(java.util.Locale.US, "%.2f", stabilityFactor),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = badgeColor
                            )
                        }
                        Text(
                            text = classificationText,
                            style = MaterialTheme.typography.bodySmall,
                            color = badgeColor
                        )
                    }
                }
            }

            // Scope Scale Factor (Optics Calibration)
            Text(
                text = stringResource(R.string.section_optics_mounting),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )

            BallisticSpecTextField(
                value = ssfElevation,
                onValueChange = onSsfElevationChange,
                label = stringResource(R.string.ssf_elevation_label),
                isNumericOnly = true,
                errorText = ssfElevationErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = ssfWindage,
                onValueChange = onSsfWindageChange,
                label = stringResource(R.string.ssf_windage_label),
                isNumericOnly = true,
                errorText = ssfWindageErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


@Preview(name = "Light Mode", showBackground = true)
@Composable
private fun BallisticSniperZeroSectionLightPreview() {
    BallisticSpecTheme(darkTheme = false) {
        BallisticSniperZeroSection(
            zeroTemperatureCelsius = "15.0",
            onZeroTemperatureChange = {},
            zeroPressureHpa = "1013.25",
            onZeroPressureChange = {},
            zeroRelativeHumidityPercent = "50",
            onZeroRelativeHumidityChange = {},
            zeroPowderTempCelsius = "15.0",
            onZeroPowderTempChange = {},
            zeroLookAngleDegrees = "0.0",
            onZeroLookAngleChange = {},
            zeroAzimuthDegrees = "0.0",
            onZeroAzimuthChange = {},
            zeroCrosswindMps = "0.0",
            onZeroCrosswindChange = {},
            zeroOffsetElevationCm = "0.0",
            onZeroOffsetElevationChange = {},
            zeroOffsetWindageCm = "0.0",
            onZeroOffsetWindageChange = {}
        )
    }
}

@Preview(name = "Dark Mode", showBackground = true)
@Composable
private fun BallisticSniperZeroSectionDarkPreview() {
    BallisticSpecTheme(darkTheme = true) {
        BallisticSniperZeroSection(
            zeroTemperatureCelsius = "15.0",
            onZeroTemperatureChange = {},
            zeroPressureHpa = "1013.25",
            onZeroPressureChange = {},
            zeroRelativeHumidityPercent = "50",
            onZeroRelativeHumidityChange = {},
            zeroPowderTempCelsius = "15.0",
            onZeroPowderTempChange = {},
            zeroLookAngleDegrees = "0.0",
            onZeroLookAngleChange = {},
            zeroAzimuthDegrees = "0.0",
            onZeroAzimuthChange = {},
            zeroCrosswindMps = "0.0",
            onZeroCrosswindChange = {},
            zeroOffsetElevationCm = "0.0",
            onZeroOffsetElevationChange = {},
            zeroOffsetWindageCm = "0.0",
            onZeroOffsetWindageChange = {}
        )
    }
}
