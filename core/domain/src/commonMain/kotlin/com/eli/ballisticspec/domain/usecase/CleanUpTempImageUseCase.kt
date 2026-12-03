package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.domain.repository.ImageFileRepository
import dev.zacsweers.metro.Inject

/**
 * Cleans up temporary profile photo files from disk via ImageFileRepository.
 */
@Inject
class CleanUpTempImageUseCase(
    private val imageFileRepository: ImageFileRepository
) {
    suspend operator fun invoke(uriString: String?) {
        imageFileRepository.deleteTempImage(uriString)
    }
}
