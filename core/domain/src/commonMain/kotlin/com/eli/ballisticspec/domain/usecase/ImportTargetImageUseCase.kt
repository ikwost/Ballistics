package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import dev.zacsweers.metro.Inject
import com.eli.ballisticspec.domain.di.IoDispatcher

/**
 * Domain Use Case to safely import and cache a target photo from a URI (gallery, camera, or scanner).
 * Guarantees main-safety by executing on [ioDispatcher].
 */
@Inject
class ImportTargetImageUseCase(
    private val imageFileRepository: ImageFileRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(
        sourceUriString: String?,
        prefix: String = "target_photo_"
    ): Result<String, DataError.LocalDatabase> = withContext(ioDispatcher) {
        if (sourceUriString.isNullOrBlank()) {
            return@withContext Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
        imageFileRepository.copyUriToCache(sourceUriString, prefix)
    }
}
