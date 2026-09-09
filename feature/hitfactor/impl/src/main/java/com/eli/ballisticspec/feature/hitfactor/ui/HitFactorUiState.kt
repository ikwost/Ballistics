package com.eli.ballisticspec.feature.hitfactor.ui

import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import com.eli.ballisticspec.domain.usecase.TacticalBreakEvenAnalysis

sealed interface HitFactorUiState {
    data object Loading : HitFactorUiState

    data class Ready(
        val score: HitFactorScore = HitFactorScore(),
        val rawTimeString: String = "0.00",
        val initialShotsCount: Int = 0,
        val initialTimerSeconds: Double? = null,
        val sessionId: String? = null,
        val tacticalAnalysis: TacticalBreakEvenAnalysis? = null,
        val isTacticalExpanded: Boolean = false
    ) : HitFactorUiState
}

sealed interface HitFactorUiAction {
    data class SetPowerFactor(val powerFactor: ScoringPowerFactor) : HitFactorUiAction
    data class SetStageTime(val timeSeconds: Double) : HitFactorUiAction
    data class SetRawTimeString(val rawString: String) : HitFactorUiAction
    data object IncrementA : HitFactorUiAction
    data object DecrementA : HitFactorUiAction
    data object IncrementC : HitFactorUiAction
    data object DecrementC : HitFactorUiAction
    data object IncrementD : HitFactorUiAction
    data object DecrementD : HitFactorUiAction
    data object IncrementMiss : HitFactorUiAction
    data object DecrementMiss : HitFactorUiAction
    data object IncrementNoShoot : HitFactorUiAction
    data object DecrementNoShoot : HitFactorUiAction
    data object IncrementProcedural : HitFactorUiAction
    data object DecrementProcedural : HitFactorUiAction
    data object ResetScores : HitFactorUiAction
    data object ResetToInitialTimer : HitFactorUiAction
    data object ToggleTacticalExpand : HitFactorUiAction
}
