package com.eli.ballisticspec.data.scanner

import android.content.Context
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class AndroidDocumentScannerEngine (
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher
) : DocumentScannerEngine {

    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        imageRotationDegrees: Float,
        applyMagicColor: Boolean
    ): String = withContext(ioDispatcher) {
        val resultUri = PerspectiveWarpUtil.applyDocumentScan(
            context = context,
            sourceImageUri = sourceImageUri,
            quad = quad,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            imageRotationDegrees = imageRotationDegrees,
            applyMagicColor = applyMagicColor
        )
        resultUri.toString()
    }
}
