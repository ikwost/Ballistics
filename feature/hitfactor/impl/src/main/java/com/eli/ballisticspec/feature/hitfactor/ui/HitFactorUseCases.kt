package com.eli.ballisticspec.feature.hitfactor.ui

import com.eli.ballisticspec.domain.usecase.CalculateHitFactorUseCase
import com.eli.ballisticspec.domain.usecase.CalculateTacticalBreakEvenUseCase
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@SingleIn(AppScope::class)
@Inject
data class HitFactorUseCases(
    val calculateHitFactor: CalculateHitFactorUseCase,
    val calculateTacticalBreakEven: CalculateTacticalBreakEvenUseCase
)
