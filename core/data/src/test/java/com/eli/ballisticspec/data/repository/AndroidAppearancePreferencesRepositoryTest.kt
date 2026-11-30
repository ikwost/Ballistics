package com.eli.ballisticspec.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import app.cash.turbine.test
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TopBarAction
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidAppearancePreferencesRepositoryTest {
    @get:Rule
    val fixtures = TemporaryFolder()

    @Test
    fun languageEditPreservesNightVisionAndConcurrentFullRecordEdit() = runTest {
        val file = File(fixtures.root, "user_settings.json")
        val ordered = listOf(TopBarAction.FAVORITES, TopBarAction.GRID_TOGGLE)
        val color = NightVisionColor.entries.first { it != NightVisionColor.RED }
        useStore(file) { store, original, appearance ->
            val initial = store.updateData { it.copy(themeMode = ThemeMode.NIGHT_VISION, nightVisionColor = color) }
            appearance.appearancePreferences.test {
                assertEquals(AppearancePreferences(AppearanceTheme.PlatformSpecific), awaitItem())

                val writerHasRecord = CompletableDeferred<Unit>()
                val finishWriter = CompletableDeferred<Unit>()
                coroutineScope {
                    val fullEdit = async {
                        store.updateData { current ->
                            writerHasRecord.complete(Unit)
                            finishWriter.await()
                            current.copy(keepScreenOn = true, visibleTopBarActions = ordered)
                        }
                    }
                    writerHasRecord.await()
                    val languageEdit = async(start = CoroutineStart.UNDISPATCHED) {
                        appearance.apply(AppearancePreferenceChange.SelectLanguage(AppLanguage.ENGLISH_UK))
                    }
                    finishWriter.complete(Unit)
                    fullEdit.await()
                    languageEdit.await()
                }
                assertEquals(AppearancePreferences(AppearanceTheme.PlatformSpecific, AppLanguage.ENGLISH_UK),
                    awaitItem())
                expectNoEvents()
            }
            assertEquals(initial.copy(
                language = AppLanguage.ENGLISH_UK, keepScreenOn = true, visibleTopBarActions = ordered
            ), original.userSettings.first())
        }
        useStore(file) { _, original, appearance ->
            assertEquals(color, original.userSettings.first().nightVisionColor)
            assertEquals(ordered, original.userSettings.first().visibleTopBarActions)
            assertEquals(AppearancePreferences(AppearanceTheme.PlatformSpecific, AppLanguage.ENGLISH_UK),
                appearance.appearancePreferences.first())
        }
    }

    @Test
    fun originalThemeEditFlowsToAppearanceAndPortableThemeEditFlowsBack() = runTest {
        useStore(File(fixtures.root, "user_settings.json")) { _, original, appearance ->
            appearance.appearancePreferences.test {
                assertEquals(AppearancePreferences(), awaitItem())
                original.updateSettings { it.copy(keepScreenOn = true) }
                original.updateSettings { it.copy(themeMode = ThemeMode.DARK) }
                assertEquals(AppearancePreferences(AppearanceTheme.Dark), awaitItem())
                appearance.apply(AppearancePreferenceChange.SelectTheme(ThemeChoice.Light))
                assertEquals(AppearancePreferences(AppearanceTheme.Light), awaitItem())
                val settings = original.userSettings.first()
                assertEquals(ThemeMode.LIGHT, settings.themeMode)
                assertEquals(true, settings.keepScreenOn)
            }
        }
    }

    @Test
    fun failedOrCancelledTransactionDoesNotCommitAndStoreRemainsWritable() = runTest {
        val file = File(fixtures.root, "user_settings.json")
        useStore(file) { store, original, appearance ->
            val initial = original.userSettings.first()
            val failure = IOException("Fixture transaction failed")
            val faulting = object : DataStore<UserSettings> by store {
                override suspend fun updateData(transform: suspend (UserSettings) -> UserSettings): UserSettings =
                    store.updateData { current ->
                        transform(current)
                        throw failure
                    }
            }
            val failingAppearance = AndroidAppearancePreferencesRepository(
                OfflineFirstUserSettingsRepository(faulting, Dispatchers.IO)
            )
            val selectLight = AppearancePreferenceChange.SelectTheme(ThemeChoice.Light)
            val thrown = runCatching { failingAppearance.apply(selectLight) }.exceptionOrNull()
            assertTrue(thrown is IOException)
            assertEquals(failure.message, thrown?.message)
            assertEquals(initial, original.userSettings.first())
            val queued = CompletableDeferred<Unit>()
            val blocking = object : DataStore<UserSettings> by store {
                override suspend fun updateData(transform: suspend (UserSettings) -> UserSettings): UserSettings =
                    store.updateData { current ->
                        queued.complete(Unit)
                        CompletableDeferred<Unit>().await()
                        transform(current)
                    }
            }
            val waitingAppearance = AndroidAppearancePreferencesRepository(
                OfflineFirstUserSettingsRepository(blocking, Dispatchers.IO)
            )
            coroutineScope {
                val cancelled = async { waitingAppearance.apply(selectLight) }
                queued.await()
                cancelled.cancelAndJoin()
            }
            assertEquals(initial, original.userSettings.first())
            appearance.apply(selectLight)
        }
        useStore(file) { _, original, _ -> assertEquals(ThemeMode.LIGHT, original.userSettings.first().themeMode) }
    }

    private suspend fun useStore(
        file: File,
        block: suspend (DataStore<UserSettings>, OfflineFirstUserSettingsRepository,
            AndroidAppearancePreferencesRepository) -> Unit
    ) {
        val job = SupervisorJob()
        val store = DataStoreFactory.create(
            serializer = UserSettingsSerializer,
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { file }
        )
        val original = OfflineFirstUserSettingsRepository(store, Dispatchers.IO)
        try {
            block(store, original, AndroidAppearancePreferencesRepository(original))
        } finally {
            withContext(NonCancellable) { job.cancelAndJoin() }
        }
    }
}
