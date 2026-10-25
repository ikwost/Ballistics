package com.eli.ballisticspec.data.scanner

import android.content.Context
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.CoroutineDispatcher

class AndroidDocumentScannerEngine (
    private val context: Context,
    @Suppress("UNUSED_PARAMETER") ioDispatcher: CoroutineDispatcher
) : DocumentScannerEngine {

    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float,
        applyMagicColor: Boolean
    ): String {
        // The utility owns its IO/Default dispatch and JPEG until the caller receives the URI.
        // A second dispatcher return here could drop that URI on cancellation after publication.
        val resultUri = PerspectiveWarpUtil.applyDocumentScan(
            context = context,
            sourceImageUri = sourceImageUri,
            quad = quad,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            imageRotationDegrees = imageRotationDegrees,
            applyMagicColor = applyMagicColor
        )
        return resultUri.toString()
    }
}
