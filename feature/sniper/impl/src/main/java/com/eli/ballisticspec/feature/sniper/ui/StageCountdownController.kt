package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.domain.sniper.StageCountdownState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/** Exact paused duration and monotonic running deadline for the independent 90-second HUD timer. */
internal class StageCountdownController(
    private val scope: CoroutineScope,
    private val clock: StageCountdownClock,
    private val publish: (seconds: Int, running: Boolean) -> Unit
) {
    private val lock = Any()
    private var state = StageCountdownState()
    private var generation = 0L
    private var job: Job? = null

    fun toggle() = synchronized(lock) {
        val currentGeneration = ++generation
        job?.cancel()
        job = null
        // Capture at the action, before coroutine dispatch can be delayed.
        state = state.toggle(clock.elapsedRealtimeMillis())
        publish(state.displaySeconds, state.isRunning)
        if (state.isRunning) {
            job = scope.launch {
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val waitMillis = synchronized(lock) {
                        if (generation != currentGeneration || !state.isRunning) return@launch
                        state = state.tick(clock.elapsedRealtimeMillis())
                        publish(state.displaySeconds, state.isRunning)
                        // Wake exactly when ceiling seconds should next change.
                        state.nextTickDelayMillis() ?: return@launch
                    }
                    delay(waitMillis)
                }
            }
        }
    }

    fun reset() = synchronized(lock) {
        ++generation
        job?.cancel()
        job = null
        state = state.reset()
        publish(state.displaySeconds, state.isRunning)
    }
}
