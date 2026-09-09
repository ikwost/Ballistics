package com.eli.ballisticspec.feature.hitfactor.ui

import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase

data class HitFactorUseCases(
    val calculateHitFactor: CalculateHitFactorUseCase,
    val calculateTacticalBreakEven: CalculateTacticalBreakEvenUseCase
)
