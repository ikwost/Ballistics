package com.eli.testai.domain.usecase

import app.cash.turbine.test
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.util.PerspectiveQuad
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeObserveScannerEngine : DocumentScannerEngine {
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
class ObserveScannerStateUseCaseTest {

    private lateinit var scannerManager: TargetScannerManager
    private lateinit var useCase: ObserveScannerStateUseCase

    @Before
    fun setUp() {
        scannerManager = TargetScannerManager(FakeObserveScannerEngine())
        useCase = ObserveScannerStateUseCase(scannerManager)
    }

    @Test
    fun invoke_observes_scanner_state_flow() = runTest {
        useCase().test {
            val initial = awaitItem()
            assertFalse(initial.isScannerMode)

            scannerManager.startScannerEdit(1000f, 800f, 1000, 800, "file:///image.jpg")
            val active = awaitItem()
            assertTrue(active.isScannerMode)
            assertEquals("file:///image.jpg", active.originalTargetImageUri)

            scannerManager.discardScannerState()
            val reset = awaitItem()
            assertFalse(reset.isScannerMode)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
