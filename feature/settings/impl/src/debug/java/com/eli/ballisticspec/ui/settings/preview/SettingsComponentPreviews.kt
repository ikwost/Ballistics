package com.eli.ballisticspec.ui.settings.preview

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.settings.SettingsScreen
import com.eli.ballisticspec.ui.settings.components.LanguagePickerBottomSheet
import com.eli.ballisticspec.ui.settings.components.SettingsCanvasCard
import com.eli.ballisticspec.ui.settings.components.SettingsUnitsCard
import com.eli.ballisticspec.ui.settings.components.StartScreenPickerBottomSheet
import com.eli.ballisticspec.ui.settings.components.TopBarCustomizationBottomSheet

// Explicit independent preferences. Locale changes below never change these physical units.
internal val mixedPreviewSettings = UserSettings(
    themeMode = ThemeMode.LIGHT, language = AppLanguage.ENGLISH_US,
    unitSystem = MeasurementUnitSystem.METRIC, scaleUnit = MeasurementUnit.INCHES,
    distanceUnit = DistanceUnit.METERS, turretIncrement = TurretIncrement.MIL_TENTH,
    velocityUnit = VelocityUnit.FEET_PER_SECOND, bulletWeightUnit = BulletWeightUnit.GRAMS,
    temperatureUnit = TemperatureUnit.CELSIUS, pressureUnit = PressureUnit.INCHES_OF_MERCURY,
    altitudeUnit = AltitudeUnit.FEET, windSpeedUnit = WindSpeedUnit.KNOTS,
    energyUnit = EnergyUnit.JOULES, bulletDimensionUnit = BulletDimensionUnit.MILLIMETERS,
    windReference = WindReferenceMode.CLOCK_FACE, holdIndicatorStyle = HoldIndicatorStyle.LETTERS,
    holdPrecision = HoldPrecision.ROUNDED, hideInlineMetricButtons = false
)

@Preview(name = "Settings - mixed preferences", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsMixedUnitsPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        SettingsScreen(SettingsPreviewFixtures.defaults.copy(userSettings = mixedPreviewSettings), {}, {})
    }
}

@Preview(name = "Settings units - mixed complete card", widthDp = 360, heightDp = 2800, locale = "en")
@Composable
private fun SettingsMixedUnitsCardPreview() {
    val s = mixedPreviewSettings
    BallisticPreviewEnvironment(darkTheme = false) {
        SettingsUnitsCard(
            unitSystem = s.unitSystem, scaleUnit = s.scaleUnit, distanceUnit = s.distanceUnit,
            turretIncrement = s.turretIncrement, velocityUnit = s.velocityUnit,
            bulletWeightUnit = s.bulletWeightUnit, temperatureUnit = s.temperatureUnit,
            pressureUnit = s.pressureUnit, altitudeUnit = s.altitudeUnit, windSpeedUnit = s.windSpeedUnit,
            energyUnit = s.energyUnit, bulletDimensionUnit = s.bulletDimensionUnit,
            windReference = s.windReference, holdIndicatorStyle = s.holdIndicatorStyle,
            holdPrecision = s.holdPrecision, hideInlineMetricButtons = s.hideInlineMetricButtons,
            onSelectUnitSystem = {}, onSelectScaleUnit = {}, onSelectDistanceUnit = {},
            onSelectTurretIncrement = {}, onSelectVelocityUnit = {}, onToggleHideInlineMetric = {},
            initiallyAdvancedExpanded = true,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Settings canvas - markers expanded", widthDp = 360, heightDp = 1800, locale = "en")
@Composable
private fun SettingsCanvasExpandedPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        SettingsCanvasCard(
            settings = mixedPreviewSettings,
            onSelectCalibrationDotStyle = {}, onSelectCalibrationDotColor = {},
            onSelectAimDotStyle = {}, onSelectAimDotColor = {},
            onSelectShotDotStyle = {}, onSelectShotDotColor = {},
            onSelectMoaDotStyle = {}, onSelectMoaDotColor = {},
            onToggleShowImpactNumbers = {}, onToggleHapticFeedback = {},
            onToggleAutoMagnifier = {},
            initiallyMarkersExpanded = true,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(name = "Settings - start screen picker", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsStartScreenPickerPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        StartScreenPickerBottomSheet(
            currentStartScreen = AppStartScreen.SNIPER_MODE,
            onSelectStartScreen = {},
            onDismiss = {}
        )
    }
}

@Preview(name = "Settings - top bar customization", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsTopBarCustomizationPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        TopBarCustomizationBottomSheet(
            visibleActions = listOf(TopBarAction.FAVORITES, TopBarAction.SHOT_TIMER, TopBarAction.BALLISTIC_TABLE),
            onSaveActions = {}, onDismiss = {}
        )
    }
}

@Preview(name = "Settings - language picker", widthDp = 360, heightDp = 800, locale = "en")
@Composable
private fun SettingsLanguagePickerPreview() {
    BallisticPreviewEnvironment(darkTheme = false) {
        LanguagePickerBottomSheet(AppLanguage.ENGLISH_US, {}, {})
    }
}
