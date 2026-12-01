package com.eli.ballisticspec.core.preferences.data

import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.AltitudeUnit
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.BulletDimensionUnit
import com.eli.ballisticspec.core.model.BulletWeightUnit
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.EnergyUnit
import com.eli.ballisticspec.core.model.HoldIndicatorStyle
import com.eli.ballisticspec.core.model.HoldPrecision
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.PressureUnit
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.StartDelayMode
import com.eli.ballisticspec.core.model.TargetDesignationMode
import com.eli.ballisticspec.core.model.TemperatureUnit
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.WindReferenceMode
import com.eli.ballisticspec.core.model.WindSpeedUnit
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import okio.Buffer
import kotlin.test.Test
import kotlin.test.assertEquals

class UserSettingsPortableParityTest {
    @Test
    fun okioSerializerRoundTripsAllFieldsAndRespectsRegionDefaults() = runTest {
        val custom = UserSettings(
            themeMode = ThemeMode.DARK,
            nightVisionColor = NightVisionColor.AMBER,
            language = AppLanguage.GERMAN,
            keepScreenOn = true,
            startScreen = AppStartScreen.SNIPER_MODE,
            unitSystem = MeasurementUnitSystem.METRIC,
            scaleUnit = MeasurementUnit.CENTIMETERS,
            distanceUnit = DistanceUnit.METERS,
            turretIncrement = TurretIncrement.MIL_TENTH,
            velocityUnit = VelocityUnit.METERS_PER_SECOND,
            bulletWeightUnit = BulletWeightUnit.GRAMS,
            temperatureUnit = TemperatureUnit.CELSIUS,
            pressureUnit = PressureUnit.HECTOPASCALS,
            altitudeUnit = AltitudeUnit.METERS,
            windSpeedUnit = WindSpeedUnit.METERS_PER_SECOND,
            energyUnit = EnergyUnit.JOULES,
            bulletDimensionUnit = BulletDimensionUnit.MILLIMETERS,
            windReference = WindReferenceMode.COMPASS_NORTH,
            targetDesignation = TargetDesignationMode.NUMERIC,
            holdIndicatorStyle = HoldIndicatorStyle.LETTERS,
            holdPrecision = HoldPrecision.ROUNDED,
            hideInlineMetricButtons = false,
            visibleTopBarActions = listOf(TopBarAction.SHOT_TIMER, TopBarAction.FAVORITES),
            calibrationDotStyle = CalibrationDotStyle.CROSS_HAIR_BOX,
            calibrationDotColor = DotColorPreset.NEON_GREEN,
            aimDotStyle = AimDotStyle.OPEN_CIRCLE,
            aimDotColor = DotColorPreset.CRIMSON_RED,
            shotDotStyle = ShotDotStyle.NUMBERED_BADGE,
            shotDotColor = DotColorPreset.ELECTRIC_BLUE,
            moaDotStyle = MoaDotStyle.CONCENTRIC_CIRCLES,
            moaDotColor = DotColorPreset.AMBER_GOLD,
            showImpactNumbersOnCanvas = false,
            hapticFeedbackEnabled = false,
            autoMagnifierEnabled = false,
            defaultTimerSensitivity = 0.65f,
            defaultEchoLockoutMs = 160,
            defaultStartDelayMode = StartDelayMode.FIXED_3S,
            defaultParTimeMillis = 4500L,
            highVisRangeHudEnabled = true
        )

        val buffer = Buffer()
        PortableUserSettingsSerializer.writeTo(custom, buffer)
        val decoded = PortableUserSettingsSerializer.readFrom(buffer)
        assertEquals(custom, decoded)

        val usDefaults = PortableUserSettingsCodec.defaultUserSettings("US")
        assertEquals(MeasurementUnitSystem.IMPERIAL, usDefaults.unitSystem)
        assertEquals(DistanceUnit.YARDS, usDefaults.distanceUnit)

        val deDefaults = PortableUserSettingsCodec.defaultUserSettings("DE")
        assertEquals(MeasurementUnitSystem.METRIC, deDefaults.unitSystem)
        assertEquals(DistanceUnit.METERS, deDefaults.distanceUnit)
    }

    @Test
    fun appearanceAdapterMapsThemeAndLanguageThroughUserSettingsRepository() = runTest {
        val state = MutableStateFlow(UserSettings())
        val repo = object : UserSettingsRepository {
            override val userSettings: Flow<UserSettings> = state
            override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
                state.update(transform)
            }
            override suspend fun resetToDefaults() {
                state.value = UserSettings()
            }
        }
        val adapter = UserSettingsAppearancePreferencesAdapter(repo)

        adapter.apply(AppearancePreferenceChange.SelectTheme(ThemeChoice.Dark))
        adapter.apply(AppearancePreferenceChange.SelectLanguage(AppLanguage.FRENCH))

        val prefs = adapter.appearancePreferences.first()
        assertEquals(AppearanceTheme.Dark, prefs.theme)
        assertEquals(AppLanguage.FRENCH, prefs.language)
    }
}
