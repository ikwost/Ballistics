package com.eli.ballisticspec.core.ui.qr

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrCodeGeneratorTest {

    @Test
    fun `generateQrMatrix generates valid non-empty 2D square matrix`() {
        val content = "BSPEC1:test-payload"
        val matrix = QrCodeGenerator.generateQrMatrix(content)

        assertNotNull(matrix)
        assertTrue(matrix.isNotEmpty())
        val height = matrix.size
        val width = matrix[0].size
        assertTrue(height > 0)
        assertTrue(width == height)

        // Top-left finder pattern check: with margin=1, finder pattern starts at (1,1)
        val margin = 1
        assertTrue(matrix[margin][margin])
        assertTrue(matrix[margin][margin + 6])
        assertTrue(matrix[margin + 6][margin])
        assertTrue(matrix[margin + 6][margin + 6])
    }
}
