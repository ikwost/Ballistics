package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.WezDistanceCurvePoint
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.domain.util.MonteCarloWezSimulator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Compatibility entry point for the currently unavailable distance-dependent WEZ curve.
 */
class CalculateWezDistanceCurveUseCase(
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend operator fun invoke(
        nominalSolution: SniperFiringSolution,
        targetDimensions: TargetDimensions,
        uncertainties: WezUncertainties = WezUncertainties()
    ): List<WezDistanceCurvePoint> = withContext(defaultDispatcher) {
        MonteCarloWezSimulator.calculateDistanceCurve(
            nominalSolution = nominalSolution,
            targetDimensions = targetDimensions,
            uncertainties = uncertainties
        )
    }
}
