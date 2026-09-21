package com.eli.ballisticspec.ui.favorites.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecSection
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecTextField
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.theme.TestAiTheme

@Composable
fun BallisticSniperZeroSection(
    zeroTemperatureCelsius: String,
    onZeroTemperatureChange: (String) -> Unit,
    zeroTemperatureErrorMessage: String? = null,
    zeroPressureHpa: String,
    onZeroPressureChange: (String) -> Unit,
    zeroPressureErrorMessage: String? = null,
    zeroRelativeHumidityPercent: String,
    onZeroRelativeHumidityChange: (String) -> Unit,
    zeroRelativeHumidityErrorMessage: String? = null,
    zeroPowderTempCelsius: String,
    onZeroPowderTempChange: (String) -> Unit,
    zeroPowderTempErrorMessage: String? = null,
    zeroLookAngleDegrees: String,
    onZeroLookAngleChange: (String) -> Unit,
    zeroLookAngleErrorMessage: String? = null,
    zeroAzimuthDegrees: String,
    onZeroAzimuthChange: (String) -> Unit,
    zeroAzimuthErrorMessage: String? = null,
    zeroCrosswindMps: String,
    onZeroCrosswindChange: (String) -> Unit,
    zeroCrosswindErrorMessage: String? = null,
    zeroOffsetElevationCm: String,
    onZeroOffsetElevationChange: (String) -> Unit,
    zeroOffsetElevationErrorMessage: String? = null,
    zeroOffsetWindageCm: String,
    onZeroOffsetWindageChange: (String) -> Unit,
    zeroOffsetWindageErrorMessage: String? = null,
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
                unit = "°C",
                isNumericOnly = true,
                errorText = zeroTemperatureErrorMessage,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            BallisticSpecTextField(
                value = zeroPressureHpa,
                onValueChange = onZeroPressureChange,
                label = stringResource(R.string.zero_pressure_label),
                unit = "hPa",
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
                unit = "°C",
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
                unit = "m/s",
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
    TestAiTheme(darkTheme = false) {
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
    TestAiTheme(darkTheme = true) {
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
