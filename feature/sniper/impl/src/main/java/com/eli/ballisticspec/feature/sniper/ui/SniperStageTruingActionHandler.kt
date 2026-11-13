package com.eli.ballisticspec.feature.sniper.ui

import androidx.lifecycle.viewModelScope
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.model.velocityUnit
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal interface MovingTargetClock {
    fun wallTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
}

internal object AndroidMovingTargetClock : MovingTargetClock {
    override fun wallTimeMillis() = System.currentTimeMillis()
    override fun elapsedRealtimeMillis() = android.os.SystemClock.elapsedRealtime()
}

internal fun SniperViewModel.validRange(distanceMeters: Float): Boolean = distanceMeters.isFinite() && distanceMeters > 0f

internal fun SniperViewModel.validTarget(distanceMeters: Float, incline: Float, azimuth: Float): Boolean =
    validRange(distanceMeters) && incline.isFinite() && azimuth.isFinite()

internal fun SniperViewModel.elapsedStopwatchMillis(now: Long): Long {
    val delta = now - stopwatchAnchorMillis
    return if (delta < 0L || stopwatchPausedMillis < 0L || delta > Long.MAX_VALUE - stopwatchPausedMillis) -1L
    else stopwatchPausedMillis + delta
}

internal fun SniperViewModel.representedStopwatchSeconds(elapsedMillis: Long): Float =
    if (elapsedMillis < 0L) Float.NaN else (elapsedMillis / 1000.0).toFloat()

internal fun SniperViewModel.movingTargetSpeed(state: SniperUiState, elapsedMillis: Long): Float {
    val range = state.targetInput.distanceMeters
    val angle = state.stopwatchSubtensionValue
    if (!range.isFinite() || range <= 0f || !angle.isFinite() || angle <= 0f || elapsedMillis <= 50L) return Float.NaN
    val divisor = when (state.selectedReticle?.unit) {
        com.eli.ballisticspec.core.model.AngularCorrectionUnit.MIL -> 1000.0
        com.eli.ballisticspec.core.model.AngularCorrectionUnit.MOA -> 3437.75
        else -> return Float.NaN
    }
    val speed = (range.toDouble() * angle.toDouble() / divisor / (elapsedMillis / 1000.0)).toFloat()
    return if (speed.isFinite() && speed > 0f) speed else Float.NaN
}

internal inline fun SniperViewModel.updateStopwatchInputs(crossinline transform: (SniperUiState) -> SniperUiState) {
    _uiState.update { current ->
        val updated = transform(current)
        val elapsed = stopwatchElapsedMillis
        if (elapsed == 0L) updated else updated.copy(estimatedTargetSpeedMps = movingTargetSpeed(updated, elapsed))
    }
}

internal fun SniperViewModel.handleStageTruingAction(action: SniperUiAction): Boolean {
    when (action) {
        is SniperUiAction.AddRangeCardTarget -> {
            if (!validRange(action.distanceMeters) || !action.lookAngleDegrees.isFinite()) return true
            val newTarget = RangeCardTarget(
                id = java.util.UUID.randomUUID().toString(),
                name = action.name,
                distanceMeters = action.distanceMeters,
                lookAngleDegrees = action.lookAngleDegrees
            )
            _uiState.update { it.copy(rangeCardTargets = (it.rangeCardTargets + newTarget).toImmutableList()) }
            recalculateSolution()
            return true
        }
        is SniperUiAction.SelectRangeCardTarget -> {
            val candidate = _uiState.value.rangeCardTargets.find { it.id == action.targetId }
            if (candidate != null && !validTarget(candidate.distanceMeters, candidate.lookAngleDegrees, candidate.azimuthDegrees)) return true
            if (action.targetId == _uiState.value.activeTargetId) {
                // Deselect active blue row, restoring global defaults
                updateStopwatchInputs {
                    it.copy(activeTargetId = null, windBracket = globalWindForHeading(it))
                }
                recalculateSolution()
            } else {
                val target = _uiState.value.rangeCardTargets.find { it.id == action.targetId }
                if (target != null) {
                    updateStopwatchInputs {
                        it.copy(
                            activeTargetId = target.id,
                            targetInput = it.targetInput.copy(
                                distanceMeters = target.distanceMeters,
                                lookAngleDegrees = target.lookAngleDegrees,
                                azimuthHeadingDegrees = target.azimuthDegrees
                            ),
                            windBracket = windForCard(it, target, globalWindBracket)
                        )
                    }
                    recalculateSolution()
                }
            }
            return true
        }
        is SniperUiAction.DeleteRangeCardTarget -> {
            _uiState.update {
                val updated = it.rangeCardTargets.filterNot { t -> t.id == action.targetId }.toImmutableList()
                val deletedActive = it.activeTargetId == action.targetId
                it.copy(
                    rangeCardTargets = updated,
                    activeTargetId = if (deletedActive) null else it.activeTargetId,
                    windBracket = if (deletedActive) globalWindForHeading(it) else it.windBracket
                )
            }
            recalculateSolution()
            return true
        }
        is SniperUiAction.LoadMatchStageTargets -> {
            if (action.targets.any { !validTarget(it.distanceMeters, it.inclinationDegrees, it.azimuthDegrees) }) return true
            if (_uiState.value.activeTargetId == null) globalWindBracket = _uiState.value.windBracket
            val rangeTargets = action.targets.map { entry ->
                RangeCardTarget(
                    id = entry.id,
                    name = entry.label,
                    distanceMeters = entry.distanceMeters,
                    lookAngleDegrees = entry.inclinationDegrees,
                    azimuthDegrees = entry.azimuthDegrees,
                    windSpeedMps = entry.windSpeedMps
                )
            }.toImmutableList()
            updateStopwatchInputs { current ->
                val first = rangeTargets.firstOrNull()
                current.copy(
                    rangeCardTargets = rangeTargets,
                    activeTargetId = first?.id,
                    targetInput = first?.let { target -> current.targetInput.copy(
                        distanceMeters = target.distanceMeters,
                        lookAngleDegrees = target.lookAngleDegrees,
                        azimuthHeadingDegrees = target.azimuthDegrees
                    ) } ?: current.targetInput,
                    windBracket = first?.let { windForCard(current, it, globalWindBracket) }
                        ?: globalWindForHeading(current)
                )
            }
            recalculateSolution()
            return true
        }
        is SniperUiAction.AdjustDistanceStep -> {
            val current = _uiState.value.targetInput.distanceMeters
            if (!current.isFinite() || !action.deltaMeters.isFinite()) return true
            val newDist = (current + action.deltaMeters).coerceIn(10.0f, 3000.0f)
            val activeId = _uiState.value.activeTargetId
            if (activeId != null) {
                updateStopwatchInputs { state ->
                    val updated = state.rangeCardTargets.map {
                        if (it.id == activeId) it.copy(distanceMeters = newDist) else it
                    }.toImmutableList()
                    state.copy(
                        rangeCardTargets = updated,
                        targetInput = state.targetInput.copy(distanceMeters = newDist)
                    )
                }
            } else {
                updateStopwatchInputs { it.copy(targetInput = it.targetInput.copy(distanceMeters = newDist)) }
            }
            recalculateSolution()
            return true
        }
        is SniperUiAction.RunWezSimulation -> {
            val snapshot = _uiState.value
            val currentSolution = snapshot.solution ?: return true
            val targetDistance = snapshot.targetInput.distanceMeters
            val solutionGeneration = calculationGeneration
            val requestGeneration = ++wezGeneration
            wezJob?.cancel()
            _uiState.update { current ->
                if (current.solution === currentSolution && hasSameCalculationInputs(current, snapshot)) {
                    current.copy(wezSimulationResult = null)
                } else current
            }
            wezJob = viewModelScope.launch(defaultDispatcher) {
                val result = try { simulateWezHitProbabilityUseCase(
                    nominalSolution = currentSolution,
                    targetDistanceMeters = targetDistance,
                    targetDimensions = action.targetDimensions,
                    uncertainties = action.uncertainties
                ) } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // The current request was already marked unavailable at launch.
                    // Failure must not clear a newer success or the valid trajectory.
                    return@launch
                }
                currentCoroutineContext().ensureActive()
                _uiState.update { current ->
                    if (requestGeneration == wezGeneration && solutionGeneration == calculationGeneration &&
                        current.solution === currentSolution && hasSameCalculationInputs(current, snapshot)
                    ) current.copy(wezSimulationResult = result) else current
                }
            }
            return true
        }
        is SniperUiAction.SelectStageTarget -> {
            val target = _uiState.value.stageTargets.find { it.id == action.targetId }
            if (target != null && !validTarget(target.distanceMeters, target.lookAngleDegrees, target.azimuthHeadingDegrees)) return true
            if (target != null) {
                updateStopwatchInputs {
                    it.copy(
                        activeStageTargetId = target.id,
                        activeTargetId = null,
                        targetInput = it.targetInput.copy(
                            distanceMeters = target.distanceMeters,
                            lookAngleDegrees = target.lookAngleDegrees,
                            azimuthHeadingDegrees = target.azimuthHeadingDegrees
                        )
                    )
                }
                recalculateSolution()
            }
            return true
        }
        is SniperUiAction.AddStageTarget -> {
            if (!validTarget(action.target.distanceMeters, action.target.lookAngleDegrees, action.target.azimuthHeadingDegrees)) return true
            _uiState.update { it.copy(stageTargets = (it.stageTargets + action.target).toImmutableList()) }
            return true
        }
        is SniperUiAction.ApplyTruedVelocity -> {
            if (!action.truedVelocityFps.isFinite() || action.truedVelocityFps <= 0f) return true
            val activeProf = _uiState.value.activeProfile
            if (activeProf != null) {
                val rawVelocity = if (activeProf.velocityUnit == VelocityUnit.METERS_PER_SECOND) {
                    (action.truedVelocityFps * 0.3048f).toString()
                } else {
                    kotlin.math.round(action.truedVelocityFps).toInt().toString()
                }
                val updatedProfile = activeProf.copy(velocityFps = rawVelocity)
                _uiState.update { it.copy(activeProfile = updatedProfile) }
                truingProfileSave.apply(updatedProfile, action.saveToProfile)
            }
            recalculateSolution()
            return true
        }
        is SniperUiAction.ApplyTruedBc -> {
            if (!action.truedBc.isFinite() || action.truedBc <= 0f) return true
            val activeProf = _uiState.value.activeProfile
            if (activeProf != null) {
                val updatedProfile = activeProf.copy(ballisticCoefficient = action.truedBc)
                _uiState.update { it.copy(activeProfile = updatedProfile) }
                truingProfileSave.apply(updatedProfile, action.saveToProfile)
            }
            recalculateSolution()
            return true
        }
        is SniperUiAction.TriggerShotSimulation -> {
            val snapshot = _uiState.value
            val sol = snapshot.displaySolution ?: return true
            val flightTimeSec = sol.flightTimeSeconds
            if (snapshot.isCalculatingSolution || snapshot.isSimulatingShotTof ||
                !flightTimeSec.isFinite() || flightTimeSec <= 0f
            ) return true
            // Claim synchronously: a second action must not queue another flight before launch runs.
            if (!_uiState.compareAndSet(snapshot, snapshot.copy(isSimulatingShotTof = true))) return true
            val simGeneration = shotSimulationGeneration.incrementAndGet()
            shotSimulationJob = viewModelScope.launch {
                val flightMs = (flightTimeSec.toDouble() * 1000).toLong().coerceAtLeast(100L)
                delay(flightMs)
                _uiState.update {
                    if (simGeneration == shotSimulationGeneration.get() &&
                        !it.isCalculatingSolution &&
                        it.displaySolution != null
                    ) {
                        it.copy(isSimulatingShotTof = false)
                    } else it
                }
            }
            return true
        }
        is SniperUiAction.ToggleStopwatch -> {
            synchronized(stopwatchLock) {
                val now = stopwatchClock.elapsedRealtimeMillis()
                stopwatchGeneration++
                stopwatchJob?.cancel()
                if (_uiState.value.isStopwatchRunning) {
                    val elapsed = elapsedStopwatchMillis(now)
                    stopwatchPausedMillis = elapsed
                    stopwatchElapsedMillis = elapsed
                    val repSec = representedStopwatchSeconds(elapsed)
                    _stopwatchElapsedSeconds.value = repSec
                    _uiState.update { current ->
                        current.copy(
                            isStopwatchRunning = false,
                            stopwatchElapsedSeconds = repSec,
                            estimatedTargetSpeedMps = movingTargetSpeed(current, elapsed)
                        )
                    }
                } else {
                    stopwatchAnchorMillis = now
                    val generation = stopwatchGeneration
                    _uiState.update { it.copy(isStopwatchRunning = true) }
                    stopwatchJob = viewModelScope.launch(defaultDispatcher) {
                        while (true) {
                            delay(50)
                            synchronized(stopwatchLock) {
                                val tickTime = stopwatchClock.elapsedRealtimeMillis()
                                if (generation == stopwatchGeneration && _uiState.value.isStopwatchRunning) {
                                    val elapsed = elapsedStopwatchMillis(tickTime)
                                    stopwatchElapsedMillis = elapsed
                                    val repSec = representedStopwatchSeconds(elapsed)
                                    _stopwatchElapsedSeconds.value = repSec
                                    if (representedStopwatchSeconds(elapsed) != _uiState.value.stopwatchElapsedSeconds ||
                                        movingTargetSpeed(_uiState.value, elapsed) != _uiState.value.estimatedTargetSpeedMps
                                    ) {
                                        _uiState.update { current ->
                                            if (generation == stopwatchGeneration && current.isStopwatchRunning) {
                                                current.copy(
                                                    stopwatchElapsedSeconds = repSec,
                                                    estimatedTargetSpeedMps = movingTargetSpeed(current, elapsed)
                                                )
                                            } else current
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return true
        }
        is SniperUiAction.ResetStopwatch -> {
            synchronized(stopwatchLock) {
                stopwatchGeneration++
                stopwatchJob?.cancel()
                stopwatchPausedMillis = 0L
                stopwatchElapsedMillis = 0L
                _stopwatchElapsedSeconds.value = 0f
                _uiState.update {
                    it.copy(isStopwatchRunning = false, stopwatchElapsedSeconds = 0f, estimatedTargetSpeedMps = 0f)
                }
            }
            return true
        }
        is SniperUiAction.UpdateStopwatchSubtension -> {
            updateStopwatchInputs { it.copy(stopwatchSubtensionValue = action.value) }
            return true
        }
        is SniperUiAction.ApplyEstimatedSpeedToTarget -> {
            var applied = false
            synchronized(stopwatchLock) {
                _uiState.update { current ->
                    val speed = movingTargetSpeed(current, stopwatchElapsedMillis)
                    applied = !current.isStopwatchRunning && speed.isFinite() && speed > 0.1f
                    if (applied) current.copy(
                        estimatedTargetSpeedMps = speed,
                        targetInput = current.targetInput.copy(targetSpeedMps = speed, targetHeadingDegrees = 90f),
                        showMovingTargetDialog = false
                    ) else current
                }
            }
            if (applied) recalculateSolution()
            return true
        }
        else -> return false
    }
}
