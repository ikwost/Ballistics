package com.eli.testai.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.eli.testai.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TargetImageFileHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {

    /**
     * Safely copies content from a source Uri to a local cache image file on ioDispatcher.
     */
    suspend fun copyUriToCacheFile(
        sourceUri: Uri,
        prefix: String = "target_photo_"
    ): Uri = withContext(ioDispatcher) {
        try {
            val file = File(context.cacheDir, "${prefix}${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(file)
        } catch (e: Exception) {
            e.printStackTrace()
            sourceUri
        }
    }

    /**
     * Safely deletes a list of cache files by URI string on ioDispatcher.
     */
    suspend fun deleteCacheFiles(uriStrings: List<String>) = withContext(ioDispatcher) {
        uriStrings.forEach { uriStr ->
            try {
                val uri = Uri.parse(uriStr)
                if (uri.scheme == "file") {
                    val file = File(uri.path ?: return@forEach)
                    if (file.exists()) {
                        file.delete()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Creates a new temporary cache file and FileProvider Uri for camera photo capture.
     */
    fun createCameraTempUri(): Pair<File, Uri>? {
        return try {
            val photoFile = File(context.cacheDir, "camera_target_${System.currentTimeMillis()}.jpg")
            val photoUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            Pair(photoFile, photoUri)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    companion object {
        suspend fun copyUriToCacheFile(
            context: Context,
            sourceUri: Uri,
            prefix: String = "target_photo_"
        ): Uri = TargetImageFileHelper(context, kotlinx.coroutines.Dispatchers.IO).copyUriToCacheFile(sourceUri, prefix)

        fun createCameraTempUri(context: Context): Pair<File, Uri>? =
            TargetImageFileHelper(context, kotlinx.coroutines.Dispatchers.IO).createCameraTempUri()
    }
}
