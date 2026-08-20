package com.eli.testai.domain.usecase

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.util.PerspectiveQuad
import kotlinx.coroutines.test.runTest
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

private class FakeScannerEngine : DocumentScannerEngine {
    override suspend fun applyDocumentScan(
        sourceImageUri: String,
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        applyMagicColor: Boolean
    ): String = "file:///scanned/result.jpg"
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ManageScannerUseCaseTest {

    private lateinit var scannerManager: TargetScannerManager
    private lateinit var useCase: ManageScannerUseCase

    @Before
    fun setUp() {
        scannerManager = TargetScannerManager(FakeScannerEngine())
        useCase = ManageScannerUseCase(scannerManager)
    }

    @Test
    fun startScannerEdit_initializes_scanner_state() {
        useCase.startScannerEdit(
            canvasWidth = 1000f,
            canvasHeight = 800f,
            bitmapWidth = 1000,
            bitmapHeight = 800,
            currentImageUri = "file:///test.jpg"
        )

        val state = scannerManager.scannerState.value
        assertTrue(state.isScannerMode)
        assertNotNull(state.scannerQuad)
        assertEquals("file:///test.jpg", state.originalTargetImageUri)
    }

    @Test
    fun updateCorner_updates_corner_position() {
        useCase.startScannerEdit(1000f, 800f, 1000, 800, "file:///test.jpg")
        val newOffset = Offset(100f, 150f)

        useCase.updateCorner(0, newOffset)

        assertEquals(newOffset, scannerManager.scannerState.value.scannerQuad?.topLeft)
    }

    @Test
    fun toggleMagicColor_toggles_flag() {
        assertFalse(scannerManager.scannerState.value.isMagicColorEnabled)
        useCase.toggleMagicColor()
        assertTrue(scannerManager.scannerState.value.isMagicColorEnabled)
        useCase.toggleMagicColor()
        assertFalse(scannerManager.scannerState.value.isMagicColorEnabled)
    }

    @Test
    fun applyScannerCrop_invokes_engine_and_returns_success() = runTest {
        useCase.startScannerEdit(1000f, 800f, 1000, 800, "file:///test.jpg")

        val result = useCase.applyScannerCrop(1000f, 800f, "file:///test.jpg")

        assertTrue(result.isSuccess)
        assertEquals("file:///scanned/result.jpg", result.getOrNull())
    }

    @Test
    fun discardScannerState_resets_state() {
        useCase.startScannerEdit(1000f, 800f, 1000, 800, "file:///test.jpg")
        useCase.toggleMagicColor()

        useCase.discardScannerState()

        val state = scannerManager.scannerState.value
        assertFalse(state.isScannerMode)
        assertNull(state.scannerQuad)
        assertFalse(state.isScannerProcessing)
    }
}
