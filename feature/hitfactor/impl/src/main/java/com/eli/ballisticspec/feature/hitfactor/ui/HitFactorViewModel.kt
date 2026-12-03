package com.eli.ballisticspec.feature.hitfactor.ui

import androidx.lifecycle.ViewModel
import com.eli.ballisticspec.core.model.HitFactorScore
import com.eli.ballisticspec.core.model.ScoringPowerFactor
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.roundToLong

private fun roundToTwoDecimals(value: Double): Double {
    return (value * 100.0).roundToLong() / 100.0
}

private fun Int.incrementScoreCounter(): Int = if (this == Int.MAX_VALUE) this else this + 1

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class HitFactorViewModel(
    private val useCases: HitFactorUseCases
) : ViewModel() {

    private val _uiState = MutableStateFlow<HitFactorUiState>(HitFactorUiState.Loading)
    val uiState: StateFlow<HitFactorUiState> = _uiState.asStateFlow()

    fun initialize(
        initialTimeSeconds: Double = 0.0,
        initialShotsCount: Int = 0,
        sessionId: String? = null
    ) {
        val timerTime = initialTimeSeconds.takeIf { it.isFinite() && it > 0.0 }
        val normalizedTime = timerTime?.let { roundToTwoDecimals(it.coerceIn(0.01, 999.99)) } ?: 5.00
        val expectedInitialTimerSeconds = timerTime?.let { normalizedTime }
        val currentState = _uiState.value
        if (currentState is HitFactorUiState.Ready &&
            currentState.initialTimerSeconds == expectedInitialTimerSeconds &&
            currentState.initialShotsCount == initialShotsCount &&
            currentState.sessionId == sessionId
        ) {
            return
        }

        val initialScore = useCases.calculateHitFactor(
            powerFactor = ScoringPowerFactor.MINOR,
            aHits = initialShotsCount,
            cHits = 0,
            dHits = 0,
            misses = 0,
            noShoots = 0,
            procedurals = 0,
            stageTimeSeconds = normalizedTime
        )
        val tactical = useCases.calculateTacticalBreakEven(initialScore)

        _uiState.value = HitFactorUiState.Ready(
            score = initialScore,
            rawTimeString = String.format(Locale.US, "%.2f", normalizedTime),
            initialShotsCount = initialShotsCount,
            initialTimerSeconds = expectedInitialTimerSeconds,
            sessionId = sessionId,
            tacticalAnalysis = tactical,
            isTacticalExpanded = false
        )
    }

    fun onAction(action: HitFactorUiAction) {
        val currentState = _uiState.value as? HitFactorUiState.Ready ?: return

        when (action) {
            is HitFactorUiAction.SetPowerFactor -> {
                updateScore(currentState, currentState.score.copy(powerFactor = action.powerFactor))
            }
            is HitFactorUiAction.SetStageTime -> {
                if (!action.timeSeconds.isFinite()) return
                val clamped = roundToTwoDecimals(action.timeSeconds.coerceIn(0.01, 999.99))
                val recalculated = recalculateScore(currentState.score.copy(stageTimeSeconds = clamped))
                _uiState.update {
                    currentState.copy(
                        score = recalculated,
                        rawTimeString = String.format(Locale.US, "%.2f", clamped),
                        tacticalAnalysis = useCases.calculateTacticalBreakEven(recalculated)
                    )
                }
            }
            is HitFactorUiAction.SetRawTimeString -> {
                val parsed = action.rawString.replace(',', '.').toDoubleOrNull()
                val updatedTime = if (parsed != null && parsed.isFinite() && parsed >= 0.0) {
                    if (parsed > 0.0) roundToTwoDecimals(parsed.coerceIn(0.01, 999.99)) else 0.0
                } else {
                    currentState.score.stageTimeSeconds
                }
                val recalculated = recalculateScore(currentState.score.copy(stageTimeSeconds = updatedTime))
                _uiState.update {
                    currentState.copy(
                        score = recalculated,
                        rawTimeString = action.rawString,
                        tacticalAnalysis = useCases.calculateTacticalBreakEven(recalculated)
                    )
                }
            }
            is HitFactorUiAction.IncrementA -> {
                updateScore(currentState, currentState.score.copy(aHits = currentState.score.aHits.incrementScoreCounter()))
            }
            is HitFactorUiAction.DecrementA -> {
                if (currentState.score.aHits > 0) {
                    updateScore(currentState, currentState.score.copy(aHits = currentState.score.aHits - 1))
                }
            }
            is HitFactorUiAction.IncrementC -> {
                updateScore(currentState, currentState.score.copy(cHits = currentState.score.cHits.incrementScoreCounter()))
            }
            is HitFactorUiAction.DecrementC -> {
                if (currentState.score.cHits > 0) {
                    updateScore(currentState, currentState.score.copy(cHits = currentState.score.cHits - 1))
                }
            }
            is HitFactorUiAction.IncrementD -> {
                updateScore(currentState, currentState.score.copy(dHits = currentState.score.dHits.incrementScoreCounter()))
            }
            is HitFactorUiAction.DecrementD -> {
                if (currentState.score.dHits > 0) {
                    updateScore(currentState, currentState.score.copy(dHits = currentState.score.dHits - 1))
                }
            }
            is HitFactorUiAction.IncrementMiss -> {
                updateScore(currentState, currentState.score.copy(misses = currentState.score.misses.incrementScoreCounter()))
            }
            is HitFactorUiAction.DecrementMiss -> {
                if (currentState.score.misses > 0) {
                    updateScore(currentState, currentState.score.copy(misses = currentState.score.misses - 1))
                }
            }
            is HitFactorUiAction.IncrementNoShoot -> {
                updateScore(currentState, currentState.score.copy(noShoots = currentState.score.noShoots.incrementScoreCounter()))
            }
            is HitFactorUiAction.DecrementNoShoot -> {
                if (currentState.score.noShoots > 0) {
                    updateScore(currentState, currentState.score.copy(noShoots = currentState.score.noShoots - 1))
                }
            }
            is HitFactorUiAction.IncrementProcedural -> {
                updateScore(currentState, currentState.score.copy(procedurals = currentState.score.procedurals.incrementScoreCounter()))
            }
            is HitFactorUiAction.DecrementProcedural -> {
                if (currentState.score.procedurals > 0) {
                    updateScore(currentState, currentState.score.copy(procedurals = currentState.score.procedurals - 1))
                }
            }
            is HitFactorUiAction.ResetScores -> {
                updateScore(
                    currentState,
                    currentState.score.copy(
                        aHits = 0,
                        cHits = 0,
                        dHits = 0,
                        misses = 0,
                        noShoots = 0,
                        procedurals = 0
                    )
                )
            }
            is HitFactorUiAction.ResetToInitialTimer -> {
                val initialTime = currentState.initialTimerSeconds ?: return
                onAction(HitFactorUiAction.SetStageTime(initialTime))
            }
            is HitFactorUiAction.ToggleTacticalExpand -> {
                _uiState.update { currentState.copy(isTacticalExpanded = !currentState.isTacticalExpanded) }
            }
        }
    }

    private fun updateScore(currentState: HitFactorUiState.Ready, newScore: HitFactorScore) {
        val recalculated = recalculateScore(newScore)
        val tactical = useCases.calculateTacticalBreakEven(recalculated)
        _uiState.update {
            currentState.copy(
                score = recalculated,
                tacticalAnalysis = tactical
            )
        }
    }

    private fun recalculateScore(score: HitFactorScore): HitFactorScore {
        return useCases.calculateHitFactor(
            powerFactor = score.powerFactor,
            aHits = score.aHits,
            cHits = score.cHits,
            dHits = score.dHits,
            misses = score.misses,
            noShoots = score.noShoots,
            procedurals = score.procedurals,
            stageTimeSeconds = score.stageTimeSeconds
        )
    }
}
