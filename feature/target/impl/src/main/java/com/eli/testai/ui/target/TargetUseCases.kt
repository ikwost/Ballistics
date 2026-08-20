package com.eli.testai.ui.target

import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ManageScannerUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveScannerStateUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveTargetSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase

/**
 * Aggregates all Use Cases required by [TargetAnalysisViewModel].
 */
data class TargetUseCases(
    val calculateShotGroup: CalculateShotGroupUseCase,
    val rotateTargetImage: RotateTargetImageUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase,
    val getShootingProfiles: GetShootingProfilesUseCase,
    val selectActiveProfile: SelectActiveProfileUseCase,
    val saveTargetSession: SaveTargetSessionUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val observeScannerState: ObserveScannerStateUseCase,
    val manageScanner: ManageScannerUseCase
)
