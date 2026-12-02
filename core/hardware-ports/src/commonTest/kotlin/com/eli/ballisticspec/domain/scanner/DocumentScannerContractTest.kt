package com.eli.ballisticspec.domain.scanner

import com.eli.ballisticspec.core.model.PointF
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class DocumentScannerContractTest {
    @Test
    fun passesDocumentCornersInOrderWithTheDefaultRotation() = runTest {
        val quad = PerspectiveQuad(
            topLeft = PointF(0.1f, 0.2f),
            topRight = PointF(0.8f, 0.1f),
            bottomRight = PointF(0.9f, 0.8f),
            bottomLeft = PointF(0.2f, 0.9f),
        )
        val engine: DocumentScannerEngine = object : DocumentScannerEngine {
            override suspend fun applyDocumentScan(
                sourceImageUri: String,
                quad: PerspectiveQuad,
                canvasWidth: Float,
                canvasHeight: Float,
                imageRotationDegrees: Float,
                applyMagicColor: Boolean,
            ): String {
                val (topLeft, topRight, bottomRight, bottomLeft) = quad
                assertEquals(PointF(0.1f, 0.2f), topLeft)
                assertEquals(PointF(0.8f, 0.1f), topRight)
                assertEquals(PointF(0.9f, 0.8f), bottomRight)
                assertEquals(PointF(0.2f, 0.9f), bottomLeft)
                assertEquals("content://fixture/input", sourceImageUri)
                assertEquals(400f, canvasWidth)
                assertEquals(600f, canvasHeight)
                assertEquals(0f, imageRotationDegrees)
                assertEquals(false, applyMagicColor)
                return "content://fixture/document"
            }
        }

        assertEquals(
            "content://fixture/document",
            engine.applyDocumentScan("content://fixture/input", quad, 400f, 600f, applyMagicColor = false),
        )
    }
}
