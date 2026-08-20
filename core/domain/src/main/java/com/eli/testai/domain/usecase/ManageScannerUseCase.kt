package com.eli.testai.domain.usecase

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.scanner.TargetScannerManager

/**
 * Wraps all TargetScannerManager mutation operations for the target analysis workflow.
 * Groups related scanner operations to avoid excessive class proliferation.
 */
class ManageScannerUseCase(
    private val scannerManager: TargetScannerManager
) {
    fun startScannerEdit(
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
        currentImageUri: String?
    ) {
        scannerManager.startScannerEdit(canvasWidth, canvasHeight, bitmapWidth, bitmapHeight, currentImageUri)
    }

    fun updateCorner(cornerIndex: Int, offset: Offset) {
        scannerManager.updateCorner(cornerIndex, offset)
    }

    fun toggleMagicColor() {
        scannerManager.toggleMagicColor()
    }

    suspend fun applyScannerCrop(
        canvasWidth: Float,
        canvasHeight: Float,
        activeImageUri: String?
    ): kotlin.Result<String> {
        return scannerManager.applyScannerCrop(canvasWidth, canvasHeight, activeImageUri)
    }

    fun discardScannerState() {
        scannerManager.discardScannerState()
    }
}
