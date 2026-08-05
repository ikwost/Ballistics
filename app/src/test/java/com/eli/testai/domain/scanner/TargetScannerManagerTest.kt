package com.eli.testai.domain.scanner

import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TargetScannerManagerTest {

    private lateinit var scannerManager: TargetScannerManager

    @Before
    fun setUp() {
        scannerManager = TargetScannerManager(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun initial_scanner_state_is_inactive() {
        assertFalse(scannerManager.isScannerMode.value)
        assertNull(scannerManager.scannerQuad.value)
        assertFalse(scannerManager.isMagicColorEnabled.value)
        assertNull(scannerManager.originalTargetImageUri.value)
        assertFalse(scannerManager.isScannerProcessing.value)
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

        assertTrue(scannerManager.isScannerMode.value)
        assertNotNull(scannerManager.scannerQuad.value)
        assertEquals(imageUri, scannerManager.originalTargetImageUri.value)
    }

    @Test
    fun updateCorner_updates_specified_quad_corner() {
        scannerManager.startScannerEdit(1000f, 800f, 1000, 800, "file:///test.jpg")
        val newTopLeft = Offset(50f, 50f)

        scannerManager.updateCorner(0, newTopLeft)

        val updatedQuad = scannerManager.scannerQuad.value
        assertNotNull(updatedQuad)
        assertEquals(newTopLeft, updatedQuad?.topLeft)
    }

    @Test
    fun toggleMagicColor_toggles_boolean_flag() {
        assertFalse(scannerManager.isMagicColorEnabled.value)
        scannerManager.toggleMagicColor()
        assertTrue(scannerManager.isMagicColorEnabled.value)
        scannerManager.toggleMagicColor()
        assertFalse(scannerManager.isMagicColorEnabled.value)
    }

    @Test
    fun discardScannerState_resets_scanner_state_to_defaults() {
        scannerManager.startScannerEdit(1000f, 800f, 1000, 800, "file:///test.jpg")
        scannerManager.toggleMagicColor()

        scannerManager.discardScannerState()

        assertFalse(scannerManager.isScannerMode.value)
        assertNull(scannerManager.scannerQuad.value)
        assertFalse(scannerManager.isScannerProcessing.value)
        assertNull(scannerManager.originalTargetImageUri.value)
    }
}
