package com.eli.ballisticspec.data.repository

import android.content.Context
import android.net.Uri
import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class AndroidImageFileRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher
) : ImageFileRepository {

    private val helper = TargetImageFileHelper(context, ioDispatcher)

    override suspend fun deleteTempImage(uriString: String?) {
        if (uriString == null) return
        withContext(ioDispatcher) {
            try {
                val file = helper.extractFileFromUriString(uriString)
                if (file != null && file.exists() && (file.name.startsWith("profile_photo_") || file.name.startsWith("camera_target_"))) {
                    file.delete()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {}
        }
    }

    override suspend fun copyUriToCache(
        sourceUriString: String,
        prefix: String
    ): Result<String, DataError.LocalDatabase> = withContext(ioDispatcher) {
        try {
            val cachedUri = helper.copyUriToCacheFileOrNull(Uri.parse(sourceUriString), prefix)
            if (cachedUri != null) {
                Result.Success(cachedUri.toString())
            } else {
                Result.Error(DataError.LocalDatabase.WRITE_FAILED)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
    }
}
