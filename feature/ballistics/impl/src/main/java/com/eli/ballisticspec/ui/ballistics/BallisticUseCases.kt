package com.eli.ballisticspec.ui.ballistics

import com.eli.ballisticspec.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.ballisticspec.domain.usecase.ObserveActiveProfileUseCase
import com.eli.ballisticspec.domain.usecase.ObserveUserSettingsUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Aggregates all Use Cases required by [BallisticTableViewModel].
 */
@SingleIn(AppScope::class)
@Inject
data class BallisticUseCases(
    val calculateBallisticTrajectory: CalculateBallisticTrajectoryUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase,
    val observeUserSettings: ObserveUserSettingsUseCase,
    val observeActiveCalibration: ObserveActiveCalibrationUseCase,
    val resolveBallisticTrajectoryParams: com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase = com.eli.ballisticspec.domain.usecase.ResolveBallisticTrajectoryParamsUseCase()
)
