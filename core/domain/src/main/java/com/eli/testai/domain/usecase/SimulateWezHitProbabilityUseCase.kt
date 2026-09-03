package com.eli.testai.domain.usecase

import com.eli.testai.core.model.SniperFiringSolution
import com.eli.testai.core.model.TargetDimensions
import com.eli.testai.core.model.WezSimulationResult
import com.eli.testai.core.model.WezUncertainties
import com.eli.testai.domain.util.MonteCarloWezSimulator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Runs 1,000-pass Monte Carlo WEZ hit probability simulation on background dispatcher.
 */
class SimulateWezHitProbabilityUseCase(
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend operator fun invoke(
        nominalSolution: SniperFiringSolution,
        targetDistanceMeters: Float,
        targetDimensions: TargetDimensions,
        uncertainties: WezUncertainties = WezUncertainties()
    ): WezSimulationResult = withContext(defaultDispatcher) {
        MonteCarloWezSimulator.simulate(
            nominalSolution = nominalSolution,
            targetDistanceMeters = targetDistanceMeters,
            targetDimensions = targetDimensions,
            uncertainties = uncertainties
        )
    }
}
