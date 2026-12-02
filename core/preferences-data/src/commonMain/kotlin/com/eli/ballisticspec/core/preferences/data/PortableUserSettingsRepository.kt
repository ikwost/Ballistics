package com.eli.ballisticspec.core.preferences.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioStorage
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.core.model.toAppearanceTheme
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

fun createUserSettingsDataStore(
    absolutePath: String,
    ownerScope: CoroutineScope
): DataStore<UserSettings> = createUserSettingsDataStore(
    path = absolutePath.toPath(normalize = true),
    ownerScope = ownerScope,
    fileSystem = appearanceFileSystem
)

internal fun createUserSettingsDataStore(
    path: Path,
    ownerScope: CoroutineScope,
    fileSystem: FileSystem
): DataStore<UserSettings> {
    require(path.isAbsolute) { "UserSettings store requires an absolute path" }
    require(ownerScope.coroutineContext[Job]?.isActive == true) { "UserSettings store requires an active owner job" }
    return DataStoreFactory.create(
        storage = OkioStorage(fileSystem, PortableUserSettingsSerializer, producePath = { path }),
        corruptionHandler = ReplaceFileCorruptionHandler { PortableUserSettingsCodec.defaultUserSettings() },
        scope = ownerScope
    )
}

fun createPortableUserSettingsRepository(
    absolutePath: String,
    ownerScope: CoroutineScope,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO
): UserSettingsRepository = PortableUserSettingsRepository(
    dataStore = createUserSettingsDataStore(absolutePath, ownerScope),
    ioDispatcher = ioDispatcher
)

class PortableUserSettingsRepository(
    private val dataStore: DataStore<UserSettings>,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : UserSettingsRepository {
    override val userSettings: Flow<UserSettings> = dataStore.data

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        withContext(ioDispatcher) {
            dataStore.updateData { current -> transform(current) }
        }
    }

    override suspend fun resetToDefaults() {
        withContext(ioDispatcher) {
            dataStore.updateData { PortableUserSettingsCodec.defaultUserSettings() }
        }
    }
}

class UserSettingsAppearancePreferencesAdapter(
    private val repository: UserSettingsRepository
) : AppearancePreferencesRepository {
    override val appearancePreferences: Flow<AppearancePreferences> = repository.userSettings.map { settings ->
        AppearancePreferences(
            theme = settings.themeMode.toAppearanceTheme(),
            language = settings.language
        )
    }.distinctUntilChanged()

    override suspend fun apply(change: AppearancePreferenceChange) {
        repository.updateSettings { current ->
            when (change) {
                is AppearancePreferenceChange.SelectLanguage -> current.copy(language = change.language)
                is AppearancePreferenceChange.SelectTheme -> current.copy(
                    themeMode = when (change.theme) {
                        ThemeChoice.System -> ThemeMode.SYSTEM
                        ThemeChoice.Light -> ThemeMode.LIGHT
                        ThemeChoice.Dark -> ThemeMode.DARK
                    }
                )
            }
        }
    }
}
