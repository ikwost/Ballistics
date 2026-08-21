package com.eli.testai.data.repository

import android.net.Uri
import com.eli.testai.domain.repository.ImageFileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File

class AndroidImageFileRepository(
    private val ioDispatcher: CoroutineDispatcher
) : ImageFileRepository {

    override suspend fun deleteTempImage(uriString: String?) {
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
