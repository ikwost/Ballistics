package com.eli.ballisticspec.feature.sniper.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.AtmosphericConditions
import com.eli.ballisticspec.core.model.SniperTargetInput
import com.eli.ballisticspec.feature.sniper.ui.components.AtmosphericSensorSheet

/**
 * Direct witnesses for the weather fetch states; the HUD hides them behind the atmosphere sheet,
 * so full-screen previews cannot show them. No network or sensor access occurs.
 */
@Composable
private fun WeatherSheetPreview(fetching: Boolean, error: UiText?) {
    BallisticPreviewEnvironment(darkTheme = false) {
        AtmosphericSensorSheet(
            atmosphere = AtmosphericConditions(),
            targetInput = SniperTargetInput(distanceMeters = 500f),
            isSensorLocked = false,
            isBarometerAvailable = false,
            isFetchingOnlineWeather = fetching,
            weatherErrorMessage = error,
            onDismiss = {},
            onToggleSensorLock = {},
            onFetchOnlineWeather = {},
            onPressureChanged = {},
            onTemperatureChanged = {},
            onHumidityChanged = {},
            onInclineChanged = {},
            onCantChanged = {}
        )
    }
}

@Preview(name = "Weather sheet fetching", widthDp = 360, heightDp = 1100, locale = "en")
@Composable
internal fun SniperWeatherSheetLoadingPreview() = WeatherSheetPreview(fetching = true, error = null)

@Preview(name = "Weather sheet error", widthDp = 360, heightDp = 1100, locale = "en")
@Composable
private fun SniperWeatherSheetErrorPreview() = WeatherSheetPreview(
    fetching = false,
    error = UiText.StringResource(R.string.sniper_weather_error_no_connection)
)
