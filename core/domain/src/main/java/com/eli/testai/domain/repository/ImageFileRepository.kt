package com.eli.testai.domain.repository

/**
 * Pure domain abstraction for managing image file cleanup without Android framework dependencies.
 */
interface ImageFileRepository {
    suspend fun deleteTempImage(uriString: String?)
}
