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
    fun startScannerEdit_initializesQuadAndEnablesScannerMode() {
        scannerManager.startScannerEdit(
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            bitmapWidth = 800,
            bitmapHeight = 800,
            currentImageUri = "file:///test/image.jpg"
        )

        assertTrue(scannerManager.isScannerMode.value)
        assertNotNull(scannerManager.scannerQuad.value)
        assertEquals("file:///test/image.jpg", scannerManager.originalTargetImageUri.value)
    }

    @Test
    fun updateCorner_updatesSpecifiedCornerInQuad() {
        scannerManager.startScannerEdit(
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            bitmapWidth = 800,
            bitmapHeight = 800,
            currentImageUri = "file:///test/image.jpg"
        )

        val newTopLeft = Offset(150f, 150f)
        scannerManager.updateCorner(0, newTopLeft)

        assertEquals(newTopLeft, scannerManager.scannerQuad.value?.topLeft)
    }

    @Test
    fun toggleMagicColor_togglesState() {
        assertFalse(scannerManager.isMagicColorEnabled.value)
        scannerManager.toggleMagicColor()
        assertTrue(scannerManager.isMagicColorEnabled.value)
        scannerManager.toggleMagicColor()
        assertFalse(scannerManager.isMagicColorEnabled.value)
    }

    @Test
    fun discardScannerState_resetsState() {
        scannerManager.startScannerEdit(
            canvasWidth = 1000f,
            canvasHeight = 1000f,
            bitmapWidth = 800,
            bitmapHeight = 800,
            currentImageUri = "file:///test/image.jpg"
        )

        scannerManager.discardScannerState()

        assertFalse(scannerManager.isScannerMode.value)
        assertNull(scannerManager.scannerQuad.value)
        assertNull(scannerManager.originalTargetImageUri.value)
        assertFalse(scannerManager.isScannerProcessing.value)
    }
}
