package com.eli.testai.domain.repository

import com.eli.testai.core.model.DataError
import com.eli.testai.core.model.Result

/**
 * Pure domain abstraction for managing image file cleanup and caching without Android framework dependencies.
 */
interface ImageFileRepository {
    suspend fun deleteTempImage(uriString: String?)
    suspend fun copyUriToCache(sourceUriString: String, prefix: String = "target_photo_"): Result<String, DataError.LocalDatabase>
}
