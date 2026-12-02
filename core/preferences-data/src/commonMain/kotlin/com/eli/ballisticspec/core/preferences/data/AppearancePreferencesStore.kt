package com.eli.ballisticspec.core.preferences.data

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.okio.OkioStorage
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

/**
 * Opens an appearance store using the caller's exact store-lifetime scope.
 *
 * Cancel and join that scope's job before reopening the same file. A screen's collection scope
 * can observe the returned repository independently of the store lifetime.
 */
fun createAppearancePreferencesRepository(
    absolutePath: String,
    ownerScope: CoroutineScope
): AppearancePreferencesRepository = createAppearancePreferencesRepository(
    absolutePath.toPath(normalize = true),
    ownerScope,
    appearanceFileSystem
)

internal expect val appearanceFileSystem: FileSystem

internal fun createAppearancePreferencesRepository(
    path: Path,
    ownerScope: CoroutineScope,
    fileSystem: FileSystem
): AppearancePreferencesRepository {
    require(path.isAbsolute) { "Appearance preferences require an absolute path" }
    require(ownerScope.coroutineContext[Job]?.isActive == true) { "Appearance store requires an active owner job" }
    val store = DataStoreFactory.create(
        storage = OkioStorage(fileSystem, AppearancePreferencesSerializer, producePath = { path }),
        scope = ownerScope
    )
    return DataStoreAppearancePreferencesRepository(store)
}
