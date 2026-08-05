package com.eli.testai.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object TargetImageFileHelper {

    /**
     * Safely copies content from a source Uri to a local cache image file on Dispatchers.IO.
     */
    suspend fun copyUriToCacheFile(
        context: Context,
        sourceUri: Uri,
        prefix: String = "target_photo_"
    ): Uri = withContext(Dispatchers.IO) {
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
     * Creates a new temporary cache file and FileProvider Uri for camera photo capture.
     */
    fun createCameraTempUri(context: Context): Pair<File, Uri>? {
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
}
