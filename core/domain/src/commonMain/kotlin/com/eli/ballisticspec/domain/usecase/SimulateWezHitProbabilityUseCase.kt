package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.TargetDimensions
import com.eli.ballisticspec.core.model.WezSimulationResult
import com.eli.ballisticspec.core.model.WezUncertainties
import com.eli.ballisticspec.domain.util.MonteCarloWezSimulator
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import dev.zacsweers.metro.Inject
import com.eli.ballisticspec.domain.di.DefaultDispatcher

/**
 * Runs 1,000-pass Monte Carlo WEZ hit probability simulation on background dispatcher.
 */
@Inject
class SimulateWezHitProbabilityUseCase(
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend operator fun invoke(
        nominalSolution: SniperFiringSolution,
        targetDistanceMeters: Float,
        targetDimensions: TargetDimensions,
        uncertainties: WezUncertainties = WezUncertainties()
    ): WezSimulationResult = withContext(defaultDispatcher) {
        val context = currentCoroutineContext()
        val checkActive: () -> Unit = { context.ensureActive() }
        MonteCarloWezSimulator.simulateCancellable(
            nominalSolution = nominalSolution,
            targetDistanceMeters = targetDistanceMeters,
            targetDimensions = targetDimensions,
            uncertainties = uncertainties,
            checkActive = checkActive
        )
    }
}
