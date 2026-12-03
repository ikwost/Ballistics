package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import dev.zacsweers.metro.Inject
import com.eli.ballisticspec.domain.di.IoDispatcher

/**
 * Domain Use Case to execute document scanner perspective cropping on a target paper image.
 * The production scanner engine performs IO and rendering on its own dispatchers.
 * Returning directly preserves its ownership of an output URI through final delivery.
 */
@Inject
class CropTargetDocumentUseCase(
    private val scannerEngine: DocumentScannerEngine,
    @Suppress("UNUSED_PARAMETER") @IoDispatcher ioDispatcher: CoroutineDispatcher
) {
    suspend operator fun invoke(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float = 0f,
        applyMagicColor: Boolean
    ): Result<String, DataError.LocalDatabase> {
        try {
            val croppedUri = scannerEngine.applyDocumentScan(
                sourceImageUri = sourceImageUri,
                quad = quad,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                imageRotationDegrees = imageRotationDegrees,
                applyMagicColor = applyMagicColor
            )
            return Result.Success(croppedUri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
    }
}
