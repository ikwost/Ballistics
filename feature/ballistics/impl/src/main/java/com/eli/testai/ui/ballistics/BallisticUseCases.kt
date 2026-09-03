package com.eli.testai.ui.ballistics

import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase

/**
 * Aggregates all Use Cases required by [BallisticTableViewModel].
 */
data class BallisticUseCases(
    val calculateBallisticTrajectory: CalculateBallisticTrajectoryUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val observeActiveCalibration: ObserveActiveCalibrationUseCase,
    val resolveBallisticTrajectoryParams: com.eli.testai.domain.usecase.ResolveBallisticTrajectoryParamsUseCase = com.eli.testai.domain.usecase.ResolveBallisticTrajectoryParamsUseCase()
)
