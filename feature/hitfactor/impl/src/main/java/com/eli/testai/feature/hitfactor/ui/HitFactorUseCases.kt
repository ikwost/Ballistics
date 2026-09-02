package com.eli.testai.feature.hitfactor.ui

import com.eli.testai.domain.usecase.CalculateHitFactorUseCase
import com.eli.testai.domain.usecase.CalculateTacticalBreakEvenUseCase

data class HitFactorUseCases(
    val calculateHitFactor: CalculateHitFactorUseCase,
    val calculateTacticalBreakEven: CalculateTacticalBreakEvenUseCase
)
