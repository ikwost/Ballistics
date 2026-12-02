package com.eli.ballisticspec.data.repository

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.eli.ballisticspec.core.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import java.util.Locale

/** Real typed JSON files and production repository/serializer with independently owned store scopes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineFirstUserSettingsPersistenceTest {
    private fun nondefaultSettings() = UserSettings(
        themeMode = ThemeMode.NIGHT_VISION, nightVisionColor = NightVisionColor.CYAN,
        language = AppLanguage.ARABIC_SOUTH_LEVANTINE,
        keepScreenOn = true, startScreen = AppStartScreen.SNIPER_MODE,
        unitSystem = MeasurementUnitSystem.METRIC, scaleUnit = MeasurementUnit.INCHES,
        distanceUnit = DistanceUnit.METERS, turretIncrement = TurretIncrement.MOA_EIGHTH,
        velocityUnit = VelocityUnit.METERS_PER_SECOND, bulletWeightUnit = BulletWeightUnit.GRAMS,
        temperatureUnit = TemperatureUnit.CELSIUS, pressureUnit = PressureUnit.POUNDS_PER_SQUARE_INCH,
        altitudeUnit = AltitudeUnit.METERS, windSpeedUnit = WindSpeedUnit.KNOTS,
        energyUnit = EnergyUnit.JOULES, bulletDimensionUnit = BulletDimensionUnit.MILLIMETERS,
        windReference = WindReferenceMode.CLOCK_FACE, targetDesignation = TargetDesignationMode.NUMERIC,
        holdIndicatorStyle = HoldIndicatorStyle.PLUS_MINUS, holdPrecision = HoldPrecision.ROUNDED,
        hideInlineMetricButtons = false,
        visibleTopBarActions = listOf(TopBarAction.SHOT_TIMER, TopBarAction.FAVORITES, TopBarAction.GROUP_ROW_TOGGLE, TopBarAction.GRID_TOGGLE),
        calibrationDotStyle = CalibrationDotStyle.OCTAGON_GRID, calibrationDotColor = DotColorPreset.HOT_PINK,
        aimDotStyle = AimDotStyle.HOLO_RING_CROSS, aimDotColor = DotColorPreset.BRIGHT_WHITE,
        shotDotStyle = ShotDotStyle.NUMBERED_BADGE, shotDotColor = DotColorPreset.SIGNAL_YELLOW,
        moaDotStyle = MoaDotStyle.QUAD_TICK_CIRCLE, moaDotColor = DotColorPreset.TANGERINE_ORANGE,
        showImpactNumbersOnCanvas = false, hapticFeedbackEnabled = false, autoMagnifierEnabled = false,
        defaultTimerSensitivity = 0.4375f, defaultEchoLockoutMs = 175,
        defaultStartDelayMode = StartDelayMode.FIXED_3S, defaultParTimeMillis = 12345,
        highVisRangeHudEnabled = true
    )

    private fun settingsFile(block: suspend (File) -> Unit) {
        val directory = Files.createTempDirectory("settings-persistence-").toFile()
        try { runBlocking { withTimeout(20_000) { block(File(directory, "user_settings.json")) } } }
        finally { directory.deleteRecursively() }
    }

    private suspend fun open(file: File, block: suspend (OfflineFirstUserSettingsRepository) -> Unit) {
        val job = SupervisorJob()
        val store = DataStoreFactory.create(
            serializer = UserSettingsSerializer,
            corruptionHandler = ReplaceFileCorruptionHandler { UserSettingsSerializer.defaultValue },
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { file }
        )
        try { block(OfflineFirstUserSettingsRepository(store, Dispatchers.IO)) }
        finally { withContext(NonCancellable) { job.cancelAndJoin() } } // Release the file owner even on timeout.
    }

    @Test fun completeSettingsIncludingOrderedActionsAndMixedUnitsSurviveRecreation() = settingsFile { file ->
        val expected = nondefaultSettings()
        open(file) { repo -> repo.updateSettings { expected }; assertEquals(expected, repo.userSettings.first()) }
        assertTrue(file.isFile); assertTrue(file.length() > 0)
        val json = Json.parseToJsonElement(file.readText(Charsets.UTF_8)).jsonObject
        assertEquals("METRIC", json.getValue("unitSystem").jsonPrimitive.content)
        assertEquals("INCHES", json.getValue("scaleUnit").jsonPrimitive.content)
        assertEquals("METERS_PER_SECOND", json.getValue("velocityUnit").jsonPrimitive.content)
        open(file) { repo -> assertEquals(expected, repo.userSettings.first()) }
    }

    @Test fun granularUpdatePreservesEveryOtherFieldAcrossSecondRecreation() = settingsFile { file ->
        val original = nondefaultSettings()
        open(file) { repo -> repo.updateSettings { original } }
        val expected = original.copy(pressureUnit = PressureUnit.MILLIMETERS_OF_MERCURY)
        open(file) { repo ->
            assertEquals(original, repo.userSettings.first())
            repo.updateSettings { it.copy(pressureUnit = PressureUnit.MILLIMETERS_OF_MERCURY) }
        }
        open(file) { repo -> assertEquals(expected, repo.userSettings.first()) }
    }

    @Test fun repositoryResetPersistsLocaleDependentSerializerDefaultsAfterRecreation() {
        val priorLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            settingsFile { file ->
                open(file) { repo -> repo.updateSettings { nondefaultSettings() } }
                open(file) { repo -> repo.resetToDefaults() }
                val expected = UserSettings(
                    unitSystem = MeasurementUnitSystem.METRIC, scaleUnit = MeasurementUnit.CENTIMETERS,
                    distanceUnit = DistanceUnit.METERS, turretIncrement = TurretIncrement.MIL_TENTH,
                    velocityUnit = VelocityUnit.METERS_PER_SECOND
                )
                open(file) { repo -> assertEquals(expected, repo.userSettings.first()) }
            }
        } finally { Locale.setDefault(priorLocale) }
    }

    @Test fun fullLegacyEnglishSettingsPreserveAdjacentFieldsAndWriteCanonicalLanguage() = settingsFile { file ->
        val expected = nondefaultSettings().copy(language = AppLanguage.ENGLISH_US)
        val canonical = checkNotNull(javaClass.getResource("/fixtures/english-us-reference-settings.json"))
            .readText(Charsets.UTF_8).trimEnd('\n', '\r')
        val legacy = canonical.replace("\"ENGLISH_US\"", "\"ENGLISH\"")
            .dropLast(1) + ",\"futurePreference\":true}"
        file.writeText(legacy, Charsets.UTF_8)

        val restored = file.inputStream().use { UserSettingsSerializer.readFrom(it) }
        assertEquals(expected, restored)
        val updated = restored.copy(themeMode = ThemeMode.LIGHT)
        file.outputStream().use { UserSettingsSerializer.writeTo(updated, it) }
        assertEquals(canonical.replace("\"NIGHT_VISION\"", "\"LIGHT\""), file.readText(Charsets.UTF_8))
        assertEquals(updated, file.inputStream().use { UserSettingsSerializer.readFrom(it) })
    }

    @Test fun sparseLiteralTaggedJsonAndLegacyEnglishAliasLoadDefaultsThenPersistUpdate() = settingsFile { file ->
        file.writeText(
            """{"language":"ENGLISH","unitSystem":"METRIC","scaleUnit":"INCHES","distanceUnit":"METERS","turretIncrement":"MIL_HALF_TENTH","velocityUnit":"FEET_PER_SECOND"}""",
            Charsets.UTF_8
        )
        val loaded = UserSettings(
            language = AppLanguage.ENGLISH_US, unitSystem = MeasurementUnitSystem.METRIC,
            scaleUnit = MeasurementUnit.INCHES, distanceUnit = DistanceUnit.METERS,
            turretIncrement = TurretIncrement.MIL_HALF_TENTH, velocityUnit = VelocityUnit.FEET_PER_SECOND
        )
        val updated = loaded.copy(themeMode = ThemeMode.LIGHT, defaultParTimeMillis = 2345)
        open(file) { repo ->
            assertEquals(loaded, repo.userSettings.first())
            repo.updateSettings { it.copy(themeMode = ThemeMode.LIGHT, defaultParTimeMillis = 2345) }
        }
        open(file) { repo -> assertEquals(updated, repo.userSettings.first()) }
    }

    @Test fun allNightVisionColorsAndThemeModesSurviveRecreation() = settingsFile { file ->
        for (color in NightVisionColor.entries) {
            open(file) { repo ->
                repo.updateSettings {
                    it.copy(themeMode = ThemeMode.NIGHT_VISION, nightVisionColor = color)
                }
            }
            open(file) { repo ->
                val loaded = repo.userSettings.first()
                assertEquals(ThemeMode.NIGHT_VISION, loaded.themeMode)
                assertEquals(color, loaded.nightVisionColor)
            }
        }
        for (mode in ThemeMode.entries) {
            open(file) { repo ->
                repo.updateSettings { it.copy(themeMode = mode) }
            }
            open(file) { repo ->
                assertEquals(mode, repo.userSettings.first().themeMode)
            }
        }
    }

    @Test fun keepScreenOnAndAllSevenStartScreensPersistAcrossRecreationAndResetToDefaults() = settingsFile { file ->
        open(file) { repo ->
            val initial = repo.userSettings.first()
            assertFalse(initial.keepScreenOn)
            assertEquals(AppStartScreen.TARGET_ANALYSIS, initial.startScreen)
        }

        AppStartScreen.entries.forEach { screen ->
            open(file) { repo ->
                repo.updateSettings { it.copy(keepScreenOn = true, startScreen = screen) }
            }
            open(file) { repo ->
                val loaded = repo.userSettings.first()
                assertTrue(loaded.keepScreenOn)
                assertEquals(screen, loaded.startScreen)
            }
        }

        open(file) { repo -> repo.resetToDefaults() }
        open(file) { repo ->
            val reset = repo.userSettings.first()
            assertFalse(reset.keepScreenOn)
            assertEquals(AppStartScreen.TARGET_ANALYSIS, reset.startScreen)
        }
    }

    @Test fun unknownStartScreenAndLegacyJsonWithoutNewKeysCoerceToDefaults() = settingsFile { file ->
        file.writeText(
            """{"themeMode":"DARK","startScreen":"LEGACY_UNKNOWN_SCREEN"}""",
            Charsets.UTF_8
        )
        open(file) { repo ->
            val loaded = repo.userSettings.first()
            assertEquals(ThemeMode.DARK, loaded.themeMode)
            assertFalse(loaded.keepScreenOn)
            assertEquals(AppStartScreen.TARGET_ANALYSIS, loaded.startScreen)
        }
    }
}
