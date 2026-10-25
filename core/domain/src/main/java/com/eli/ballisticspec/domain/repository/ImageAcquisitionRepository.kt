package com.eli.ballisticspec.domain.repository

/** Image acquisition preserves the original URI when a cache copy cannot be made. */
interface ImageAcquisitionRepository {
    suspend fun copyUriToCache(sourceUriString: String, prefix: String = "target_photo_"): String
    fun createCameraTempImage(): CameraTempImage?
}

/** Separate local image identity and camera capture grant; neither transfers file ownership. */
data class CameraTempImage(val fileUriString: String, val captureUriString: String)
