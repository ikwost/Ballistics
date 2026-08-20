package com.eli.testai.domain.usecase

import android.net.Uri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cleans up temporary profile photo files from disk.
 * Executes on IoDispatcher for main-safety.
 */
class CleanUpTempImageUseCase(
    private val ioDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(uriString: String?) {
        if (uriString == null) return
        withContext(ioDispatcher) {
            try {
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file") {
                    val file = uri.path?.let { File(it) }
                    if (file != null && file.exists() && file.name.startsWith("profile_photo_")) {
                        file.delete()
                    }
                }
            } catch (_: Exception) {}
        }
    }
}
