package com.eli.testai.domain.scanner

import androidx.compose.ui.geometry.Offset
import com.eli.testai.ui.target.TargetScannerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeDocumentScannerEngine : DocumentScannerEngine {
    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        applyMagicColor: Boolean
    ): String = "file:///scanned/test.jpg"
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TargetScannerManagerTest {

    private lateinit var scannerManager: TargetScannerManager

    @Before
    fun setUp() {
        scannerManager = TargetScannerManager(FakeDocumentScannerEngine())
    }

    @Test
    fun initial_scanner_state_is_inactive() {
        val state = scannerManager.scannerState.value
        assertFalse(state.isScannerMode)
        assertNull(state.scannerQuad)
        assertFalse(state.isMagicColorEnabled)
        assertNull(state.originalTargetImageUri)
        assertFalse(state.isScannerProcessing)
    }

    @Test
    fun startScannerEdit_activates_scanner_mode_and_sets_default_quad() {
        val imageUri = "file:///test/target.jpg"
        scannerManager.startScannerEdit(
            canvasWidth = 1000f,
            canvasHeight = 800f,
            bitmapWidth = 1000,
            bitmapHeight = 800,
            currentImageUri = imageUri
        )

        val state = scannerManager.scannerState.value
        assertTrue(state.isScannerMode)
        assertNotNull(state.scannerQuad)
        assertEquals(imageUri, state.originalTargetImageUri)
    }

    @Test
    fun updateCorner_updates_specified_quad_corner() {
        scannerManager.startScannerEdit(1000f, 800f, 1000, 800, "file:///test.jpg")
        val newTopLeft = Offset(50f, 50f)

        scannerManager.updateCorner(0, newTopLeft)

        val updatedQuad = scannerManager.scannerState.value.scannerQuad
        assertNotNull(updatedQuad)
        assertEquals(newTopLeft, updatedQuad?.topLeft)
    }

    @Test
    fun toggleMagicColor_toggles_boolean_flag() {
        assertFalse(scannerManager.scannerState.value.isMagicColorEnabled)
        scannerManager.toggleMagicColor()
        assertTrue(scannerManager.scannerState.value.isMagicColorEnabled)
        scannerManager.toggleMagicColor()
        assertFalse(scannerManager.scannerState.value.isMagicColorEnabled)
    }

    @Test
    fun discardScannerState_resets_scanner_state_to_defaults() {
        scannerManager.startScannerEdit(1000f, 800f, 1000, 800, "file:///test.jpg")
        scannerManager.toggleMagicColor()

        scannerManager.discardScannerState()

        val state = scannerManager.scannerState.value
        assertFalse(state.isScannerMode)
        assertNull(state.scannerQuad)
        assertFalse(state.isScannerProcessing)
        assertNull(state.originalTargetImageUri)
    }
}
