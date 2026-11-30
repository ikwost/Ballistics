package com.eli.ballisticspec.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.model.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption.CREATE_NEW
import java.nio.file.StandardOpenOption.WRITE
import java.security.MessageDigest
import java.util.HexFormat
import java.util.Locale

internal object ProductionSettingsMigrationFixtures {
    private const val STORE = "user_settings.json"
    private const val LEGACY = "ballistic_user_settings_prefs"
    private const val LEGACY_FILE = "$LEGACY.xml"
    private const val UNKNOWN_KEY = "fixture_unlisted_key"
    private const val UNKNOWN_VALUE = "retain me"
    private const val SPARSE = """{"themeMode":"DARK","language":"ENGLISH","keepScreenOn":true}"""
    private val kept = mapOf(UNKNOWN_KEY to UNKNOWN_VALUE)
    val newLanguage = AppLanguage.ENGLISH_UK
    val ordered = listOf(TopBarAction.FAVORITES, TopBarAction.GRID_TOGGLE)

    fun context(): Context = ApplicationProvider.getApplicationContext()

    fun seedLegacy(context: Context, initialized: Boolean, orderedActions: Boolean = true) {
        val editor = prefs(context).edit()
            .putBoolean("is_initialized", initialized)
            .putString("theme_mode", if (orderedActions) "NIGHT_VISION" else "unknown")
            .putString("language", if (orderedActions) "ENGLISH" else newLanguage.name)
            .putStringSet("top_bar_actions", setOf(TopBarAction.PHOTO_DROPDOWN.id, TopBarAction.GRID_TOGGLE.id))
            .putString(UNKNOWN_KEY, UNKNOWN_VALUE)
        if (orderedActions) {
            editor.putString("top_bar_actions_ordered", "${ordered[0].id},unknown,${ordered[1].id}")
        }
        assertTrue(editor.commit())
    }

    fun seedSparseTyped(context: Context) {
        val path = store(context)
        Files.createDirectories(path.parentFile.toPath())
        Files.writeString(path.toPath(), SPARSE, CREATE_NEW, WRITE)
    }

    fun assertCleanedLegacy(context: Context) {
        assertEquals(kept, prefs(context).all)
    }

    fun assertStoreMissing(context: Context) {
        assertFalse(store(context).exists())
    }

    fun readUsingProductionDelegate(context: Context) =
        OfflineFirstUserSettingsRepository(context, Dispatchers.IO)

    fun fixtureScenario(): Boolean = when (System.getenv("KMP_MIGRATION_INITIALIZED")) {
        "true" -> true
        "false" -> false
        else -> error("Set KMP_MIGRATION_INITIALIZED explicitly to true or false")
    }

    fun assertConflictingSettings(actual: UserSettings, initialized: Boolean, edited: Boolean) {
        val typed = UserSettings(
            themeMode = ThemeMode.DARK,
            language = AppLanguage.ENGLISH_US,
            keepScreenOn = true
        )
        val migrated = if (initialized) typed.copy(
            themeMode = ThemeMode.NIGHT_VISION,
            language = AppLanguage.SYSTEM,
            visibleTopBarActions = ordered
        ) else typed
        assertEquals(MeasurementUnitSystem.IMPERIAL, actual.unitSystem)
        assertEquals(if (edited) migrated.copy(language = newLanguage) else migrated, actual)
    }

    fun snapshot(context: Context, initialized: Boolean) {
        val directory = fixtureDirectory()
        Files.createDirectories(directory.toPath())
        val storeBytes = store(context).readBytes()
        val prefsBytes = legacyFile(context).readBytes()
        Files.write(File(directory, STORE).toPath(), storeBytes, CREATE_NEW, WRITE)
        Files.write(File(directory, LEGACY_FILE).toPath(), prefsBytes, CREATE_NEW, WRITE)
        File(directory, "snapshot.txt").writeNew(
            listOf(ProcessHandle.current().pid(), initialized, sha256(storeBytes), sha256(prefsBytes))
                .joinToString("\n")
        )
        println("Migration first-open PID: ${ProcessHandle.current().pid()}")
    }

    fun restoreSnapshot(context: Context, initialized: Boolean) {
        val directory = fixtureDirectory()
        val (pid, scenario, storeSha, legacySha) = File(directory, "snapshot.txt").readLines()
        assertNotEquals("Reopen must use a different JVM", pid.toLong(), ProcessHandle.current().pid())
        assertEquals(initialized.toString(), scenario)
        val storeBytes = File(directory, STORE).readBytes()
        val prefsBytes = File(directory, LEGACY_FILE).readBytes()
        assertEquals(storeSha, sha256(storeBytes))
        assertEquals(legacySha, sha256(prefsBytes))

        val settings = store(context)
        val legacy = legacyFile(context)
        Files.createDirectories(settings.parentFile.toPath())
        Files.createDirectories(legacy.parentFile.toPath())
        Files.write(settings.toPath(), storeBytes, CREATE_NEW, WRITE)
        Files.write(legacy.toPath(), prefsBytes, CREATE_NEW, WRITE)
        println("Migration second-open PID: ${ProcessHandle.current().pid()}")
    }

    suspend fun inMetricLocale(block: suspend () -> Unit) {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.FRANCE)
            block()
        } finally {
            Locale.setDefault(before)
        }
    }

    suspend fun assertLegacyOnly(
        initialized: Boolean,
        orderedActions: Boolean,
        check: (UserSettings) -> Unit
    ) = inMetricLocale {
        val context = context()
        assertStoreMissing(context)
        seedLegacy(context, initialized, orderedActions)
        val original = readUsingProductionDelegate(context)
        val result = original.userSettings.first()
        assertEquals(MeasurementUnitSystem.METRIC, result.unitSystem)
        check(result)
        assertCleanedLegacy(context)
    }

    private fun fixtureDirectory(): File =
        File(checkNotNull(System.getProperty("kmp.migration.fixtureDir"))).absoluteFile

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(LEGACY, Context.MODE_PRIVATE)

    private fun store(context: Context): File = File(context.filesDir, "datastore/$STORE")

    private fun legacyFile(context: Context): File =
        File(context.applicationInfo.dataDir, "shared_prefs/$LEGACY_FILE")

    private fun sha256(bytes: ByteArray): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))

    private fun File.writeNew(value: String) {
        Files.writeString(toPath(), value, CREATE_NEW, WRITE)
    }
}
