package com.eli.testai.ui.target

import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveTargetSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase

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
    val updateUserSettings: UpdateUserSettingsUseCase,
    val observeActiveCalibration: ObserveActiveCalibrationUseCase,
    val updateActiveCalibration: UpdateActiveCalibrationUseCase,
    val resetActiveCalibration: ResetActiveCalibrationUseCase
)

