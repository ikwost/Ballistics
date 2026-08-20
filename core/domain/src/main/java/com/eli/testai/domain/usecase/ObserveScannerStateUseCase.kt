package com.eli.testai.domain.usecase

import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.scanner.TargetScannerState
import kotlinx.coroutines.flow.StateFlow

/**
 * Observes the target scanner state as a reactive StateFlow.
 */
class ObserveScannerStateUseCase(
    private val scannerManager: TargetScannerManager
) {
    operator fun invoke(): StateFlow<TargetScannerState> = scannerManager.scannerState
}
