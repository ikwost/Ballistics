package com.eli.testai.domain.usecase

import com.eli.testai.domain.repository.ImageFileRepository

/**
 * Cleans up temporary profile photo files from disk via ImageFileRepository.
 */
class CleanUpTempImageUseCase(
    private val imageFileRepository: ImageFileRepository
) {
    suspend operator fun invoke(uriString: String?) {
        imageFileRepository.deleteTempImage(uriString)
    }
}
