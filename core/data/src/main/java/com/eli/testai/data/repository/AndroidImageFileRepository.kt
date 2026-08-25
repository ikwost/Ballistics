package com.eli.testai.data.repository

import android.content.Context
import android.net.Uri
import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result
import com.eli.testai.domain.repository.ImageFileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream

class AndroidImageFileRepository(
    private val context: Context,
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

    override suspend fun copyUriToCache(
        sourceUriString: String,
        prefix: String
    ): Result<String, DataError.LocalDatabase> = withContext(ioDispatcher) {
        try {
            val sourceUri = Uri.parse(sourceUriString)
            val file = File(context.cacheDir, "${prefix}${System.currentTimeMillis()}.jpg")
            var bytesCopied = 0L

            val inputStream: InputStream? = try {
                context.contentResolver.openInputStream(sourceUri)
            } catch (_: Exception) {
                null
            } ?: try {
                context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                    FileInputStream(pfd.fileDescriptor)
                }
            } catch (_: Exception) {
                null
            } ?: try {
                context.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.createInputStream()
            } catch (_: Exception) {
                null
            } ?: if (sourceUri.scheme == "file" && sourceUri.path != null) {
                try {
                    val srcFile = File(sourceUri.path!!)
                    if (srcFile.exists()) FileInputStream(srcFile) else null
                } catch (_: Exception) {
                    null
                }
            } else null

            inputStream?.use { input ->
                FileOutputStream(file).use { output ->
                    bytesCopied = input.copyTo(output)
                }
            }

            if (bytesCopied > 0L && file.exists() && file.length() > 0L) {
                Result.Success(Uri.fromFile(file).toString())
            } else {
                if (file.exists()) {
                    file.delete()
                }
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
    }
}
