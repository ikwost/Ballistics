package com.eli.ballisticspec.data.repository

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStore
import androidx.datastore.migrations.SharedPreferencesMigration
import androidx.datastore.migrations.SharedPreferencesView
import com.eli.ballisticspec.core.model.AimDotStyle
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.CalibrationDotStyle
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.DotColorPreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.MoaDotStyle
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

object UserSettingsSerializer : Serializer<UserSettings> {
    private val settingsJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        isLenient = true
    }

    override val defaultValue: UserSettings
        get() {
            val country = Locale.getDefault().country.uppercase()
            val isMetric = country !in listOf("US", "LR", "MM")
            val system = if (isMetric) MeasurementUnitSystem.METRIC else MeasurementUnitSystem.IMPERIAL
            val scaleUnit = if (isMetric) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
            val distanceUnit = if (isMetric) DistanceUnit.METERS else DistanceUnit.YARDS
            val turretIncrement = if (isMetric) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER
            val velocityUnit = if (isMetric) VelocityUnit.METERS_PER_SECOND else VelocityUnit.FEET_PER_SECOND
            return UserSettings(
                unitSystem = system,
                scaleUnit = scaleUnit,
                distanceUnit = distanceUnit,
                turretIncrement = turretIncrement,
                velocityUnit = velocityUnit
            )
        }

    override suspend fun readFrom(input: InputStream): UserSettings {
        return try {
            settingsJson.decodeFromString(
                UserSettings.serializer(), input.readBytes().decodeToString()
            )
        } catch (e: Exception) {
            throw CorruptionException("Cannot read UserSettings payload from disk", e)
        }
    }

    override suspend fun writeTo(t: UserSettings, output: OutputStream) {
        withContext(Dispatchers.IO) {
            output.write(
                settingsJson.encodeToString(UserSettings.serializer(), t).encodeToByteArray()
            )
        }
    }
}

private const val PREFS_NAME = "ballistic_user_settings_prefs"
private const val DATA_STORE_FILE_NAME = "user_settings.json"

private val Context.settingsDataStore: DataStore<UserSettings> by dataStore(
    fileName = DATA_STORE_FILE_NAME,
    serializer = UserSettingsSerializer,
    corruptionHandler = ReplaceFileCorruptionHandler {
        UserSettingsSerializer.defaultValue
    },
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = PREFS_NAME,
                keysToMigrate = setOf(
                    "is_initialized",
                    "theme_mode",
                    "language",
                    "unit_system",
                    "scale_unit",
                    "distance_unit",
                    "turret_increment",
                    "velocity_unit",
                    "hide_inline_metric",
                    "top_bar_actions",
                    "top_bar_actions_ordered",
                    "calibration_dot_style",
                    "calibration_dot_color",
                    "aim_dot_style",
                    "aim_dot_color",
                    "shot_dot_style",
                    "shot_dot_color",
                    "moa_dot_style",
                    "moa_dot_color",
                    "show_numbers",
                    "haptic",
                    "auto_magnifier"
                )
            ) { sharedPrefs: SharedPreferencesView, currentData: UserSettings ->
                // Only migrate if SharedPreferences was initialized
                if (!sharedPrefs.getBoolean("is_initialized", false)) {
                    return@SharedPreferencesMigration currentData
                }

                val themeMode = sharedPrefs.getEnum("theme_mode", ThemeMode.SYSTEM)
                val language = sharedPrefs.getEnum("language", AppLanguage.SYSTEM)

                val defaultSystem = sharedPrefs.getEnum("unit_system", currentData.unitSystem)
                
                val defaultScaleUnit = if (defaultSystem == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
                val defaultDistanceUnit = if (defaultSystem == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
                val defaultTurret = if (defaultSystem == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER
                val defaultVelocity = if (defaultSystem == MeasurementUnitSystem.METRIC) VelocityUnit.METERS_PER_SECOND else VelocityUnit.FEET_PER_SECOND
        
                val scaleUnit = sharedPrefs.getEnum("scale_unit", defaultScaleUnit)
                val distanceUnit = sharedPrefs.getEnum("distance_unit", defaultDistanceUnit)
                val turretIncrement = sharedPrefs.getEnum("turret_increment", defaultTurret)
                val velocityUnit = sharedPrefs.getEnum("velocity_unit", defaultVelocity)

                val hideInline = sharedPrefs.getBoolean("hide_inline_metric", true)

                val topBarOrderedString = sharedPrefs.getString("top_bar_actions_ordered", null)
                val visibleTopBar = if (topBarOrderedString != null) {
                    topBarOrderedString.split(",")
                        .mapNotNull { id -> TopBarAction.entries.find { it.id == id } }
                } else {
                    val topBarRaw = sharedPrefs.getStringSet("top_bar_actions", null)
                    topBarRaw?.mapNotNull { id -> TopBarAction.entries.find { it.id == id } }
                        ?: listOf(TopBarAction.PHOTO_DROPDOWN, TopBarAction.BALLISTIC_TABLE, TopBarAction.GRID_TOGGLE)
                }

                val calibrationStyle = sharedPrefs.getEnum("calibration_dot_style", CalibrationDotStyle.CALIPER_ARROW)
                val calibrationColor = sharedPrefs.getEnum("calibration_dot_color", DotColorPreset.ELECTRIC_BLUE)
                val aimStyle = sharedPrefs.getEnum("aim_dot_style", AimDotStyle.SCOPE_DIAMOND)
                val aimColor = sharedPrefs.getEnum("aim_dot_color", DotColorPreset.AMBER_GOLD)
                val shotStyle = sharedPrefs.getEnum("shot_dot_style", ShotDotStyle.RING_WITH_DOT)
                val shotColor = sharedPrefs.getEnum("shot_dot_color", DotColorPreset.NEON_GREEN)
                val moaStyle = sharedPrefs.getEnum("moa_dot_style", MoaDotStyle.MPI_CROSSHAIR_RING)
                val moaColor = sharedPrefs.getEnum("moa_dot_color", DotColorPreset.CRIMSON_RED)

                val showNumbers = sharedPrefs.getBoolean("show_numbers", true)
                val haptic = sharedPrefs.getBoolean("haptic", true)
                val autoMagnifier = sharedPrefs.getBoolean("auto_magnifier", true)

                currentData.copy(
                    themeMode = themeMode,
                    language = language,
                    unitSystem = defaultSystem,
                    scaleUnit = scaleUnit,
                    distanceUnit = distanceUnit,
                    turretIncrement = turretIncrement,
                    velocityUnit = velocityUnit,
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
                    showImpactNumbersOnCanvas = showNumbers,
                    hapticFeedbackEnabled = haptic,
                    autoMagnifierEnabled = autoMagnifier
                )
            }
        )
    }
)

private inline fun <reified T : Enum<T>> SharedPreferencesView.getEnum(key: String, defaultValue: T): T {
    val rawName = getString(key, null) ?: return defaultValue
    return try {
        enumValueOf<T>(rawName)
    } catch (e: IllegalArgumentException) {
        defaultValue
    }
}

class OfflineFirstUserSettingsRepository internal constructor(
    private val dataStore: DataStore<UserSettings>,
    private val ioDispatcher: CoroutineDispatcher
) : UserSettingsRepository {
    constructor(context: Context, ioDispatcher: CoroutineDispatcher) :
        this(context.settingsDataStore, ioDispatcher)

    override val userSettings: kotlinx.coroutines.flow.Flow<UserSettings> = dataStore.data

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        withContext(ioDispatcher) {
            dataStore.updateData { current ->
                transform(current)
            }
        }
    }

    override suspend fun resetToDefaults() {
        withContext(ioDispatcher) {
            dataStore.updateData { UserSettingsSerializer.defaultValue }
        }
    }
}
