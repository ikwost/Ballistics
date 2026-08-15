package com.eli.testai.data.scanner

import android.content.Context
import com.eli.testai.di.IoDispatcher
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.util.PerspectiveQuad
import com.eli.testai.domain.util.PerspectiveWarpUtil
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidDocumentScannerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : DocumentScannerEngine {

    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        applyMagicColor: Boolean
    ): String = withContext(ioDispatcher) {
        val resultUri = PerspectiveWarpUtil.applyDocumentScan(
            context = context,
            sourceImageUri = sourceImageUri,
            quad = quad,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight,
            applyMagicColor = applyMagicColor
        )
        resultUri.toString()
    }
}
