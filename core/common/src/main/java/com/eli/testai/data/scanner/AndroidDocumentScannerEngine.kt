package com.eli.testai.data.scanner

import android.content.Context
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.domain.util.PerspectiveWarpUtil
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
        applyMagicColor: Boolean
    ): String = withContext(ioDispatcher) {
        val resultUri = with(context) { 
            PerspectiveWarpUtil.applyDocumentScan(
                sourceImageUri = sourceImageUri,
                quad = quad,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                applyMagicColor = applyMagicColor
            )
        }
        resultUri.toString()
    }
}
