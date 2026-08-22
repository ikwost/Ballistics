package com.eli.testai.ui.ballistics

import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase

/**
 * Aggregates all Use Cases required by [BallisticTableViewModel].
 */
data class BallisticUseCases(
    val calculateBallisticTrajectory: CalculateBallisticTrajectoryUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val updateUserSettings: UpdateUserSettingsUseCase,
    val observeActiveCalibration: ObserveActiveCalibrationUseCase
)

