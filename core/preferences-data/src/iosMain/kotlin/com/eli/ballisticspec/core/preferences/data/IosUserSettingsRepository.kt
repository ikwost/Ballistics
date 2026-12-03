package com.eli.ballisticspec.core.preferences.data

import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** Creates the settings writer for the supplied store lifetime. */
@OptIn(ExperimentalForeignApi::class)
fun createIosUserSettingsRepository(ownerScope: CoroutineScope): UserSettingsRepository {
    val applicationSupportPath = checkNotNull(
        NSFileManager.defaultManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        )?.path
    ) { "Could not open the iOS Application Support directory" }
    val settingsPath = applicationSupportPath.toPath() / "user_settings.json"
    return createPortableUserSettingsRepository(settingsPath.toString(), ownerScope)
}
