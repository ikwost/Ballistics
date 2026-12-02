package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageFileRepositoryContractTest {
    @Test
    fun preservesDefaultPrefixTypedResultAndNullableCleanup() = runTest {
        val deletions = mutableListOf<String?>()
        val repository: ImageFileRepository = object : ImageFileRepository {
            override suspend fun deleteTempImage(uriString: String?) {
                deletions.add(uriString)
            }

            override suspend fun copyUriToCache(
                sourceUriString: String,
                prefix: String,
            ): Result<String, DataError.LocalDatabase> =
                if (sourceUriString == "content://fixture/document") {
                    Result.Success("file:///cache/${prefix}document")
                } else {
                    Result.Error(DataError.LocalDatabase.WRITE_FAILED)
                }
        }

        val defaultCopy = repository.copyUriToCache("content://fixture/document")
        assertEquals(Result.Success("file:///cache/target_photo_document"), defaultCopy)
        assertEquals(
            Result.Success("file:///cache/document_scan_document"),
            repository.copyUriToCache("content://fixture/document", prefix = "document_scan_"),
        )
        assertEquals(Result.Error(DataError.LocalDatabase.WRITE_FAILED), repository.copyUriToCache("missing"))
        repository.deleteTempImage(null)
        repository.deleteTempImage("file:///cache/target_photo_document")
        assertEquals(listOf(null, "file:///cache/target_photo_document"), deletions)
    }
}
