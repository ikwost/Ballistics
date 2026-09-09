package com.eli.ballisticspec.ui.ballistics

import com.eli.ballisticspec.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase

/**
 * Aggregates all Use Cases required by [BallisticTableViewModel].
 */
data class BallisticUseCases(
    val calculateBallisticTrajectory: CalculateBallisticTrajectoryUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val observeActiveCalibration: ObserveActiveCalibrationUseCase,
    val resolveBallisticTrajectoryParams: com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase = com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase()
)
