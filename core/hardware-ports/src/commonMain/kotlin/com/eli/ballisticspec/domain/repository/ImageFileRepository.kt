package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result

/**
 * Pure domain abstraction for managing image file cleanup and caching without Android framework dependencies.
 */
interface ImageFileRepository {
    suspend fun deleteTempImage(uriString: String?)
    suspend fun copyUriToCache(sourceUriString: String, prefix: String = "target_photo_"): Result<String, DataError.LocalDatabase>
}
