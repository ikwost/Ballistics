package com.eli.testai.ui.ballistics

import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase

/**
 * Aggregates all Use Cases required by [BallisticTableViewModel].
 */
data class BallisticUseCases(
    val calculateBallisticTrajectory: CalculateBallisticTrajectoryUseCase,
    val observeActiveProfile: ObserveActiveProfileUseCase
)

