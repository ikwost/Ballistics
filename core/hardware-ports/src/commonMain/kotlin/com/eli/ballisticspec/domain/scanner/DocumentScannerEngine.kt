package com.eli.ballisticspec.domain.scanner

/**
 * Clean domain abstraction for document paper scanning, perspective warping, and image filtering.
 * Decouples domain logic from Android Context and Bitmap operations.
 */
interface DocumentScannerEngine {
    suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float = 0f,
        applyMagicColor: Boolean
    ): String
}
