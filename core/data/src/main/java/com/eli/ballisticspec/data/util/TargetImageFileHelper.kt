package com.eli.ballisticspec.data.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class TargetImageFileHelper (
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher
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
            var bytesCopied = 0L
            val inputStream = try {
                context.contentResolver.openInputStream(sourceUri)
            } catch (_: Exception) {
                null
            } ?: try {
                context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                    java.io.FileInputStream(pfd.fileDescriptor)
                }
            } catch (_: Exception) {
                null
            } ?: try {
                context.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.createInputStream()
            } catch (_: Exception) {
                null
            } ?: run {
                val srcFile = extractFileFromUriString(sourceUri.toString())
                if (srcFile != null && srcFile.exists()) java.io.FileInputStream(srcFile) else null
            }

            inputStream?.buffered()?.use { input ->
                FileOutputStream(file).buffered().use { output ->
                    bytesCopied = input.copyTo(output, bufferSize = 8192)
                }
            }

            if (bytesCopied > 0L && file.exists() && file.length() > 0L) {
                Uri.fromFile(file)
            } else {
                if (file.exists()) {
                    file.delete()
                }
                sourceUri
            }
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
                val file = extractFileFromUriString(uriStr)
                if (file != null && file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun extractFileFromUriString(uriString: String): File? {
        if (!uriString.startsWith("file:", ignoreCase = true)) return null
        return try {
            val decoded = Uri.decode(uriString)
            val rawPath = decoded.substring(5).trimStart('/')
            val finalPath = if (rawPath.length >= 2 && rawPath[0].isLetter() && rawPath[1] == ':') {
                rawPath
            } else {
                "/$rawPath"
            }
            File(finalPath.replace('/', File.separatorChar))
        } catch (_: Exception) {
            null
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
        context(ctx: Context)
        suspend fun copyUriToCacheFile(
            sourceUri: Uri,
            prefix: String = "target_photo_"
        ): Uri = TargetImageFileHelper(ctx, kotlinx.coroutines.Dispatchers.IO).copyUriToCacheFile(sourceUri, prefix)

        context(ctx: Context)
        fun createCameraTempUri(): Pair<File, Uri>? =
            TargetImageFileHelper(ctx, kotlinx.coroutines.Dispatchers.IO).createCameraTempUri()
    }
}


