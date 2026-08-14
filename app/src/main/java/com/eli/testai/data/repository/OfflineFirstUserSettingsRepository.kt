package com.eli.testai.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.eli.testai.di.IoDispatcher
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.DotColorPreset
import com.eli.testai.domain.model.ImpactMarkerColor
import com.eli.testai.domain.model.ImpactMarkerStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.domain.model.TopBarAction
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OfflineFirstUserSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : UserSettingsRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val repositoryScope = CoroutineScope(ioDispatcher + SupervisorJob())

    private val _userSettings = MutableStateFlow(loadSettings())
    override val userSettings: StateFlow<UserSettings> = _userSettings.asStateFlow()

    private fun loadSettings(): UserSettings {
        val isFirstRun = !prefs.contains(KEY_INITIALIZED)
        val defaultSystem = if (isFirstRun) {
            detectDefaultUnitSystem()
        } else {
            MeasurementUnitSystem.valueOf(
                prefs.getString(KEY_UNIT_SYSTEM, MeasurementUnitSystem.IMPERIAL.name) ?: MeasurementUnitSystem.IMPERIAL.name
            )
        }

        val themeMode = ThemeMode.valueOf(
            prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        )
        val language = AppLanguage.valueOf(
            prefs.getString(KEY_LANGUAGE, AppLanguage.SYSTEM.name) ?: AppLanguage.SYSTEM.name
        )

        val defaultScaleUnit = if (defaultSystem == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
        val defaultDistanceUnit = if (defaultSystem == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
        val defaultTurret = if (defaultSystem == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER

        val scaleUnit = MeasurementUnit.valueOf(
            prefs.getString(KEY_SCALE_UNIT, defaultScaleUnit.name) ?: defaultScaleUnit.name
        )
        val distanceUnit = DistanceUnit.valueOf(
            prefs.getString(KEY_DISTANCE_UNIT, defaultDistanceUnit.name) ?: defaultDistanceUnit.name
        )
        val turretIncrement = TurretIncrement.valueOf(
            prefs.getString(KEY_TURRET_INCREMENT, defaultTurret.name) ?: defaultTurret.name
        )

        val hideInline = prefs.getBoolean(KEY_HIDE_INLINE_METRIC, true)

        val topBarOrderedString = prefs.getString(KEY_TOP_BAR_ACTIONS_ORDERED, null)
        val visibleTopBar = if (topBarOrderedString != null) {
            topBarOrderedString.split(",")
                .mapNotNull { id -> TopBarAction.entries.find { it.id == id } }
        } else {
            val topBarRaw = prefs.getStringSet(KEY_TOP_BAR_ACTIONS, null)
            if (topBarRaw != null) {
                topBarRaw.mapNotNull { id -> TopBarAction.entries.find { it.id == id } }
            } else {
                listOf(TopBarAction.PHOTO_DROPDOWN, TopBarAction.BALLISTIC_TABLE, TopBarAction.GRID_TOGGLE)
            }
        }

        val calibrationStyle = CalibrationDotStyle.valueOf(
            prefs.getString(KEY_CALIBRATION_DOT_STYLE, CalibrationDotStyle.PRECISION_RETICLE.name) ?: CalibrationDotStyle.PRECISION_RETICLE.name
        )
        val calibrationColor = DotColorPreset.valueOf(
            prefs.getString(KEY_CALIBRATION_DOT_COLOR, DotColorPreset.ELECTRIC_BLUE.name) ?: DotColorPreset.ELECTRIC_BLUE.name
        )
        val aimStyle = AimDotStyle.valueOf(
            prefs.getString(KEY_AIM_DOT_STYLE, AimDotStyle.SCOPE_DIAMOND.name) ?: AimDotStyle.SCOPE_DIAMOND.name
        )
        val aimColor = DotColorPreset.valueOf(
            prefs.getString(KEY_AIM_DOT_COLOR, DotColorPreset.AMBER_GOLD.name) ?: DotColorPreset.AMBER_GOLD.name
        )
        val shotStyle = ShotDotStyle.valueOf(
            prefs.getString(KEY_SHOT_DOT_STYLE, ShotDotStyle.RING_WITH_DOT.name) ?: ShotDotStyle.RING_WITH_DOT.name
        )
        val shotColor = DotColorPreset.valueOf(
            prefs.getString(KEY_SHOT_DOT_COLOR, DotColorPreset.NEON_GREEN.name) ?: DotColorPreset.NEON_GREEN.name
        )
        val moaStyle = com.eli.testai.domain.model.MoaDotStyle.valueOf(
            prefs.getString(KEY_MOA_DOT_STYLE, com.eli.testai.domain.model.MoaDotStyle.MPI_CROSSHAIR_RING.name) ?: com.eli.testai.domain.model.MoaDotStyle.MPI_CROSSHAIR_RING.name
        )
        val moaColor = DotColorPreset.valueOf(
            prefs.getString(KEY_MOA_DOT_COLOR, DotColorPreset.CRIMSON_RED.name) ?: DotColorPreset.CRIMSON_RED.name
        )
        val markerStyle = ImpactMarkerStyle.valueOf(
            prefs.getString(KEY_MARKER_STYLE, ImpactMarkerStyle.RING_WITH_DOT.name) ?: ImpactMarkerStyle.RING_WITH_DOT.name
        )
        val markerColor = ImpactMarkerColor.valueOf(
            prefs.getString(KEY_MARKER_COLOR, ImpactMarkerColor.NEON_GREEN.name) ?: ImpactMarkerColor.NEON_GREEN.name
        )

        val showNumbers = prefs.getBoolean(KEY_SHOW_NUMBERS, true)
        val haptic = prefs.getBoolean(KEY_HAPTIC, true)
        val autoMagnifier = prefs.getBoolean(KEY_AUTO_MAGNIFIER, true)

        if (isFirstRun) {
            prefs.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putBoolean(KEY_SHOW_NUMBERS, true)
                .apply()
        }

        return UserSettings(
            themeMode = themeMode,
            language = language,
            unitSystem = defaultSystem,
            scaleUnit = scaleUnit,
            distanceUnit = distanceUnit,
            turretIncrement = turretIncrement,
            hideInlineMetricButtons = hideInline,
            visibleTopBarActions = visibleTopBar,
            calibrationDotStyle = calibrationStyle,
            calibrationDotColor = calibrationColor,
            aimDotStyle = aimStyle,
            aimDotColor = aimColor,
            shotDotStyle = shotStyle,
            shotDotColor = shotColor,
            moaDotStyle = moaStyle,
            moaDotColor = moaColor,
            impactMarkerStyle = markerStyle,
            impactMarkerColor = markerColor,
            showImpactNumbersOnCanvas = showNumbers,
            hapticFeedbackEnabled = haptic,
            autoMagnifierEnabled = autoMagnifier
        )
    }

    private fun detectDefaultUnitSystem(): MeasurementUnitSystem {
        val country = Locale.getDefault().country.uppercase()
        return if (country in listOf("US", "LR", "MM")) {
            MeasurementUnitSystem.IMPERIAL
        } else {
            MeasurementUnitSystem.METRIC
        }
    }

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_THEME_MODE, themeMode.name).apply()
            _userSettings.value = _userSettings.value.copy(themeMode = themeMode)
        }
    }

    override suspend fun updateLanguage(language: AppLanguage) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
            _userSettings.value = _userSettings.value.copy(language = language)
        }
    }

    override suspend fun updateUnitSystem(unitSystem: MeasurementUnitSystem) {
        withContext(ioDispatcher) {
            val scaleUnit = if (unitSystem == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
            val distanceUnit = if (unitSystem == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
            val turretIncrement = if (unitSystem == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER

            prefs.edit()
                .putString(KEY_UNIT_SYSTEM, unitSystem.name)
                .putString(KEY_SCALE_UNIT, scaleUnit.name)
                .putString(KEY_DISTANCE_UNIT, distanceUnit.name)
                .putString(KEY_TURRET_INCREMENT, turretIncrement.name)
                .putBoolean(KEY_HIDE_INLINE_METRIC, true)
                .apply()

            _userSettings.value = _userSettings.value.copy(
                unitSystem = unitSystem,
                scaleUnit = scaleUnit,
                distanceUnit = distanceUnit,
                turretIncrement = turretIncrement,
                hideInlineMetricButtons = true
            )
        }
    }

    override suspend fun updateScaleUnit(scaleUnit: MeasurementUnit) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_SCALE_UNIT, scaleUnit.name).apply()
            _userSettings.value = _userSettings.value.copy(scaleUnit = scaleUnit)
        }
    }

    override suspend fun updateDistanceUnit(distanceUnit: DistanceUnit) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_DISTANCE_UNIT, distanceUnit.name).apply()
            _userSettings.value = _userSettings.value.copy(distanceUnit = distanceUnit)
        }
    }

    override suspend fun updateTurretIncrement(turretIncrement: TurretIncrement) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_TURRET_INCREMENT, turretIncrement.name).apply()
            _userSettings.value = _userSettings.value.copy(turretIncrement = turretIncrement)
        }
    }

    override suspend fun updateHideInlineMetricButtons(hide: Boolean) {
        withContext(ioDispatcher) {
            prefs.edit().putBoolean(KEY_HIDE_INLINE_METRIC, hide).apply()
            _userSettings.value = _userSettings.value.copy(hideInlineMetricButtons = hide)
        }
    }

    override suspend fun updateVisibleTopBarActions(actions: List<TopBarAction>) {
        withContext(ioDispatcher) {
            val orderedString = actions.joinToString(",") { it.id }
            prefs.edit().putString(KEY_TOP_BAR_ACTIONS_ORDERED, orderedString).apply()
            _userSettings.value = _userSettings.value.copy(visibleTopBarActions = actions)
        }
    }

    override suspend fun updateCalibrationDotStyle(style: CalibrationDotStyle) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_CALIBRATION_DOT_STYLE, style.name).apply()
            _userSettings.value = _userSettings.value.copy(calibrationDotStyle = style)
        }
    }

    override suspend fun updateCalibrationDotColor(color: DotColorPreset) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_CALIBRATION_DOT_COLOR, color.name).apply()
            _userSettings.value = _userSettings.value.copy(calibrationDotColor = color)
        }
    }

    override suspend fun updateAimDotStyle(style: AimDotStyle) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_AIM_DOT_STYLE, style.name).apply()
            _userSettings.value = _userSettings.value.copy(aimDotStyle = style)
        }
    }

    override suspend fun updateAimDotColor(color: DotColorPreset) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_AIM_DOT_COLOR, color.name).apply()
            _userSettings.value = _userSettings.value.copy(aimDotColor = color)
        }
    }

    override suspend fun updateShotDotStyle(style: ShotDotStyle) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_SHOT_DOT_STYLE, style.name).apply()
            _userSettings.value = _userSettings.value.copy(shotDotStyle = style)
        }
    }

    override suspend fun updateShotDotColor(color: DotColorPreset) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_SHOT_DOT_COLOR, color.name).apply()
            _userSettings.value = _userSettings.value.copy(shotDotColor = color)
        }
    }

    override suspend fun updateMoaDotStyle(style: com.eli.testai.domain.model.MoaDotStyle) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_MOA_DOT_STYLE, style.name).apply()
            _userSettings.value = _userSettings.value.copy(moaDotStyle = style)
        }
    }

    override suspend fun updateMoaDotColor(color: DotColorPreset) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_MOA_DOT_COLOR, color.name).apply()
            _userSettings.value = _userSettings.value.copy(moaDotColor = color)
        }
    }

    override suspend fun updateImpactMarkerStyle(style: ImpactMarkerStyle) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_MARKER_STYLE, style.name).apply()
            _userSettings.value = _userSettings.value.copy(impactMarkerStyle = style)
        }
    }

    override suspend fun updateImpactMarkerColor(color: ImpactMarkerColor) {
        withContext(ioDispatcher) {
            prefs.edit().putString(KEY_MARKER_COLOR, color.name).apply()
            _userSettings.value = _userSettings.value.copy(impactMarkerColor = color)
        }
    }

    override suspend fun updateShowImpactNumbers(show: Boolean) {
        withContext(ioDispatcher) {
            prefs.edit().putBoolean(KEY_SHOW_NUMBERS, show).apply()
            _userSettings.value = _userSettings.value.copy(showImpactNumbersOnCanvas = show)
        }
    }

    override suspend fun updateHapticFeedback(enabled: Boolean) {
        withContext(ioDispatcher) {
            prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
            _userSettings.value = _userSettings.value.copy(hapticFeedbackEnabled = enabled)
        }
    }

    override suspend fun updateAutoMagnifier(enabled: Boolean) {
        withContext(ioDispatcher) {
            prefs.edit().putBoolean(KEY_AUTO_MAGNIFIER, enabled).apply()
            _userSettings.value = _userSettings.value.copy(autoMagnifierEnabled = enabled)
        }
    }

    override suspend fun resetToDefaults() {
        withContext(ioDispatcher) {
            prefs.edit().clear().putBoolean(KEY_INITIALIZED, true).apply()
            val defaults = loadSettings()
            _userSettings.value = defaults
        }
    }

    companion object {
        private const val PREFS_NAME = "ballistic_user_settings_prefs"
        private const val KEY_INITIALIZED = "is_initialized"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_UNIT_SYSTEM = "unit_system"
        private const val KEY_SCALE_UNIT = "scale_unit"
        private const val KEY_DISTANCE_UNIT = "distance_unit"
        private const val KEY_TURRET_INCREMENT = "turret_increment"
        private const val KEY_HIDE_INLINE_METRIC = "hide_inline_metric"
        private const val KEY_TOP_BAR_ACTIONS = "top_bar_actions"
        private const val KEY_TOP_BAR_ACTIONS_ORDERED = "top_bar_actions_ordered"
        private const val KEY_CALIBRATION_DOT_STYLE = "calibration_dot_style"
        private const val KEY_CALIBRATION_DOT_COLOR = "calibration_dot_color"
        private const val KEY_AIM_DOT_STYLE = "aim_dot_style"
        private const val KEY_AIM_DOT_COLOR = "aim_dot_color"
        private const val KEY_SHOT_DOT_STYLE = "shot_dot_style"
        private const val KEY_SHOT_DOT_COLOR = "shot_dot_color"
        private const val KEY_MOA_DOT_STYLE = "moa_dot_style"
        private const val KEY_MOA_DOT_COLOR = "moa_dot_color"
        private const val KEY_MARKER_STYLE = "marker_style"
        private const val KEY_MARKER_COLOR = "marker_color"
        private const val KEY_SHOW_NUMBERS = "show_numbers"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_AUTO_MAGNIFIER = "auto_magnifier"
    }
}
