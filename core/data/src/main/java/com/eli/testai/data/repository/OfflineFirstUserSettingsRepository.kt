package com.eli.testai.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.eli.testai.domain.model.AimDotStyle
import com.eli.testai.domain.model.AppLanguage
import com.eli.testai.domain.model.CalibrationDotStyle
import com.eli.testai.domain.model.DistanceUnit
import com.eli.testai.domain.model.DotColorPreset
import com.eli.testai.domain.model.ImpactMarkerColor
import com.eli.testai.domain.model.ImpactMarkerStyle
import com.eli.testai.domain.model.MeasurementUnit
import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.MoaDotStyle
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.ThemeMode
import com.eli.testai.domain.model.TopBarAction
import com.eli.testai.domain.model.TurretIncrement
import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.repository.UserSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Locale

class OfflineFirstUserSettingsRepository (
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher
) : UserSettingsRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _userSettings = MutableStateFlow(loadSettings())
    override val userSettings: StateFlow<UserSettings> = _userSettings.asStateFlow()

    private fun loadSettings(): UserSettings {
        val isFirstRun = !prefs.contains(KEY_INITIALIZED)
        val defaultSystem = if (isFirstRun) {
            detectDefaultUnitSystem()
        } else {
            prefs.getEnum(KEY_UNIT_SYSTEM, MeasurementUnitSystem.IMPERIAL)
        }

        val themeMode = prefs.getEnum(KEY_THEME_MODE, ThemeMode.SYSTEM)
        val language = prefs.getEnum(KEY_LANGUAGE, AppLanguage.SYSTEM)

        val defaultScaleUnit = if (defaultSystem == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
        val defaultDistanceUnit = if (defaultSystem == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
        val defaultTurret = if (defaultSystem == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER

        val scaleUnit = prefs.getEnum(KEY_SCALE_UNIT, defaultScaleUnit)
        val distanceUnit = prefs.getEnum(KEY_DISTANCE_UNIT, defaultDistanceUnit)
        val turretIncrement = prefs.getEnum(KEY_TURRET_INCREMENT, defaultTurret)

        val hideInline = prefs.getBoolean(KEY_HIDE_INLINE_METRIC, true)

        val topBarOrderedString = prefs.getString(KEY_TOP_BAR_ACTIONS_ORDERED, null)
        val visibleTopBar = if (topBarOrderedString != null) {
            topBarOrderedString.split(",")
                .mapNotNull { id -> TopBarAction.entries.find { it.id == id } }
        } else {
            val topBarRaw = prefs.getStringSet(KEY_TOP_BAR_ACTIONS, null)
            topBarRaw?.mapNotNull { id -> TopBarAction.entries.find { it.id == id } }
                ?: listOf(TopBarAction.PHOTO_DROPDOWN, TopBarAction.BALLISTIC_TABLE, TopBarAction.GRID_TOGGLE)
        }

        val calibrationStyle = prefs.getEnum(KEY_CALIBRATION_DOT_STYLE, CalibrationDotStyle.PRECISION_RETICLE)
        val calibrationColor = prefs.getEnum(KEY_CALIBRATION_DOT_COLOR, DotColorPreset.ELECTRIC_BLUE)
        val aimStyle = prefs.getEnum(KEY_AIM_DOT_STYLE, AimDotStyle.SCOPE_DIAMOND)
        val aimColor = prefs.getEnum(KEY_AIM_DOT_COLOR, DotColorPreset.AMBER_GOLD)
        val shotStyle = prefs.getEnum(KEY_SHOT_DOT_STYLE, ShotDotStyle.RING_WITH_DOT)
        val shotColor = prefs.getEnum(KEY_SHOT_DOT_COLOR, DotColorPreset.NEON_GREEN)
        val moaStyle = prefs.getEnum(KEY_MOA_DOT_STYLE, MoaDotStyle.MPI_CROSSHAIR_RING)
        val moaColor = prefs.getEnum(KEY_MOA_DOT_COLOR, DotColorPreset.CRIMSON_RED)
        val markerStyle = prefs.getEnum(KEY_MARKER_STYLE, ImpactMarkerStyle.RING_WITH_DOT)
        val markerColor = prefs.getEnum(KEY_MARKER_COLOR, ImpactMarkerColor.NEON_GREEN)

        val showNumbers = prefs.getBoolean(KEY_SHOW_NUMBERS, true)
        val haptic = prefs.getBoolean(KEY_HAPTIC, true)
        val autoMagnifier = prefs.getBoolean(KEY_AUTO_MAGNIFIER, true)

        if (isFirstRun) {
            prefs.edit {
                    putBoolean(KEY_INITIALIZED, true)
                    .putBoolean(KEY_SHOW_NUMBERS, true)
                }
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

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        withContext(ioDispatcher) {
            val current = _userSettings.value
            val updated = transform(current)
            
            // if unit system changes, apply automatic metric/imperial scale conversions
            val finalUpdated = if (current.unitSystem != updated.unitSystem) {
                val scaleUnit = if (updated.unitSystem == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
                val distanceUnit = if (updated.unitSystem == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
                val turretIncrement = if (updated.unitSystem == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER
                updated.copy(
                    scaleUnit = scaleUnit,
                    distanceUnit = distanceUnit,
                    turretIncrement = turretIncrement,
                    hideInlineMetricButtons = true
                )
            } else updated
            
            persistToDisk(finalUpdated)
            _userSettings.value = finalUpdated
        }
    }

    private fun persistToDisk(settings: UserSettings) {
        prefs.edit {
            putString(KEY_THEME_MODE, settings.themeMode.name)
            putString(KEY_LANGUAGE, settings.language.name)
            putString(KEY_UNIT_SYSTEM, settings.unitSystem.name)
            putString(KEY_SCALE_UNIT, settings.scaleUnit.name)
            putString(KEY_DISTANCE_UNIT, settings.distanceUnit.name)
            putString(KEY_TURRET_INCREMENT, settings.turretIncrement.name)
            putBoolean(KEY_HIDE_INLINE_METRIC, settings.hideInlineMetricButtons)
            putString(KEY_TOP_BAR_ACTIONS_ORDERED, settings.visibleTopBarActions.joinToString(",") { it.id })
            putString(KEY_CALIBRATION_DOT_STYLE, settings.calibrationDotStyle.name)
            putString(KEY_CALIBRATION_DOT_COLOR, settings.calibrationDotColor.name)
            putString(KEY_AIM_DOT_STYLE, settings.aimDotStyle.name)
            putString(KEY_AIM_DOT_COLOR, settings.aimDotColor.name)
            putString(KEY_SHOT_DOT_STYLE, settings.shotDotStyle.name)
            putString(KEY_SHOT_DOT_COLOR, settings.shotDotColor.name)
            putString(KEY_MOA_DOT_STYLE, settings.moaDotStyle.name)
            putString(KEY_MOA_DOT_COLOR, settings.moaDotColor.name)
            putString(KEY_MARKER_STYLE, settings.impactMarkerStyle.name)
            putString(KEY_MARKER_COLOR, settings.impactMarkerColor.name)
            putBoolean(KEY_SHOW_NUMBERS, settings.showImpactNumbersOnCanvas)
            putBoolean(KEY_HAPTIC, settings.hapticFeedbackEnabled)
            putBoolean(KEY_AUTO_MAGNIFIER, settings.autoMagnifierEnabled)
        }
    }

    override suspend fun resetToDefaults() {
        withContext(ioDispatcher) {
            prefs.edit {clear().putBoolean(KEY_INITIALIZED, true)}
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

private inline fun <reified T : Enum<T>> SharedPreferences.getEnum(key: String, defaultValue: T): T {
    val rawName = getString(key, null) ?: return defaultValue
    return try {
        enumValueOf<T>(rawName)
    } catch (e: IllegalArgumentException) {
        defaultValue
    }
}


