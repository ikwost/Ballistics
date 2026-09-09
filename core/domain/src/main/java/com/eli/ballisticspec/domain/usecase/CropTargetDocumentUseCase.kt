package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Domain Use Case to execute document scanner perspective cropping on a target paper image.
 * Guarantees main-safety by executing on [ioDispatcher].
 */
class CropTargetDocumentUseCase(
    private val scannerEngine: DocumentScannerEngine,
    private val ioDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float = 0f,
        applyMagicColor: Boolean
    ): Result<String, DataError.LocalDatabase> = withContext(ioDispatcher) {
        try {
            val croppedUri = scannerEngine.applyDocumentScan(
                sourceImageUri = sourceImageUri,
                quad = quad,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                imageRotationDegrees = imageRotationDegrees,
                applyMagicColor = applyMagicColor
            )
            Result.Success(croppedUri)
        } catch (e: Exception) {
            Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
    }
}
