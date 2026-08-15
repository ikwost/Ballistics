package com.eli.testai.domain.scanner

import com.eli.testai.domain.util.PerspectiveQuad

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
        applyMagicColor: Boolean
    ): String
}
