package com.eli.testai.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import androidx.datastore.migrations.SharedPreferencesMigration
import androidx.datastore.migrations.SharedPreferencesView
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale

object UserSettingsSerializer : Serializer<UserSettings> {
    override val defaultValue: UserSettings
        get() {
            val country = Locale.getDefault().country.uppercase()
            val system = if (country in listOf("US", "LR", "MM")) MeasurementUnitSystem.IMPERIAL else MeasurementUnitSystem.METRIC
            val scaleUnit = if (system == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
            val distanceUnit = if (system == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
            val turretIncrement = if (system == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER
            return UserSettings(
                unitSystem = system,
                scaleUnit = scaleUnit,
                distanceUnit = distanceUnit,
                turretIncrement = turretIncrement
            )
        }

    override suspend fun readFrom(input: InputStream): UserSettings {
        return try {
            Json.decodeFromString(
                UserSettings.serializer(), input.readBytes().decodeToString()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            defaultValue
        }
    }

    override suspend fun writeTo(t: UserSettings, output: OutputStream) {
        output.write(
            Json.encodeToString(UserSettings.serializer(), t).encodeToByteArray()
        )
    }
}

private const val PREFS_NAME = "ballistic_user_settings_prefs"
private const val DATA_STORE_FILE_NAME = "user_settings.json"

private val Context.settingsDataStore: DataStore<UserSettings> by dataStore(
    fileName = DATA_STORE_FILE_NAME,
    serializer = UserSettingsSerializer,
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
                    "marker_style",
                    "marker_color",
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
        
                val scaleUnit = sharedPrefs.getEnum("scale_unit", defaultScaleUnit)
                val distanceUnit = sharedPrefs.getEnum("distance_unit", defaultDistanceUnit)
                val turretIncrement = sharedPrefs.getEnum("turret_increment", defaultTurret)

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

                val calibrationStyle = sharedPrefs.getEnum("calibration_dot_style", CalibrationDotStyle.PRECISION_RETICLE)
                val calibrationColor = sharedPrefs.getEnum("calibration_dot_color", DotColorPreset.ELECTRIC_BLUE)
                val aimStyle = sharedPrefs.getEnum("aim_dot_style", AimDotStyle.SCOPE_DIAMOND)
                val aimColor = sharedPrefs.getEnum("aim_dot_color", DotColorPreset.AMBER_GOLD)
                val shotStyle = sharedPrefs.getEnum("shot_dot_style", ShotDotStyle.RING_WITH_DOT)
                val shotColor = sharedPrefs.getEnum("shot_dot_color", DotColorPreset.NEON_GREEN)
                val moaStyle = sharedPrefs.getEnum("moa_dot_style", MoaDotStyle.MPI_CROSSHAIR_RING)
                val moaColor = sharedPrefs.getEnum("moa_dot_color", DotColorPreset.CRIMSON_RED)
                val markerStyle = sharedPrefs.getEnum("marker_style", ImpactMarkerStyle.RING_WITH_DOT)
                val markerColor = sharedPrefs.getEnum("marker_color", ImpactMarkerColor.NEON_GREEN)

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

class OfflineFirstUserSettingsRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
    private val repositoryScope: CoroutineScope
) : UserSettingsRepository {

    override val userSettings: StateFlow<UserSettings> = context.settingsDataStore.data
        .stateIn(
            scope = repositoryScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettingsSerializer.defaultValue
        )

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        withContext(ioDispatcher) {
            context.settingsDataStore.updateData { current ->
                val updated = transform(current)
                // if unit system changes, apply automatic metric/imperial scale conversions
                if (current.unitSystem != updated.unitSystem) {
                    val scaleUnit = if (updated.unitSystem == MeasurementUnitSystem.METRIC) MeasurementUnit.CENTIMETERS else MeasurementUnit.INCHES
                    val distanceUnit = if (updated.unitSystem == MeasurementUnitSystem.METRIC) DistanceUnit.METERS else DistanceUnit.YARDS
                    val turretIncrement = if (updated.unitSystem == MeasurementUnitSystem.METRIC) TurretIncrement.MIL_TENTH else TurretIncrement.MOA_QUARTER
                    updated.copy(
                        scaleUnit = scaleUnit,
                        distanceUnit = distanceUnit,
                        turretIncrement = turretIncrement,
                        hideInlineMetricButtons = true
                    )
                } else {
                    updated
                }
            }
        }
    }

    override suspend fun resetToDefaults() {
        withContext(ioDispatcher) {
            context.settingsDataStore.updateData { UserSettingsSerializer.defaultValue }
        }
    }
}
