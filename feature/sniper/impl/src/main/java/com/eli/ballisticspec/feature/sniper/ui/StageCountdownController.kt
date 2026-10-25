package com.eli.ballisticspec.feature.sniper.ui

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
    private var remainingMillis = 90_000L
    private var deadlineMillis = 0L
    private var running = false
    private var generation = 0L
    private var job: Job? = null

    fun toggle() = synchronized(lock) {
        val currentGeneration = ++generation
        job?.cancel()
        job = null
        if (running) {
            remainingMillis = remainingAt(clock.elapsedRealtimeMillis())
            running = false
            publish(seconds(remainingMillis), false)
        } else if (remainingMillis == 0L) {
            publish(0, false)
        } else {
            // Capture at the action, before coroutine dispatch can be delayed.
            deadlineMillis = clock.elapsedRealtimeMillis() + remainingMillis
            running = true
            publish(seconds(remainingMillis), true)
            job = scope.launch {
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val waitMillis = synchronized(lock) {
                        if (generation != currentGeneration || !running) return@launch
                        remainingMillis = remainingAt(clock.elapsedRealtimeMillis())
                        running = remainingMillis > 0L
                        publish(seconds(remainingMillis), running)
                        if (!running) return@launch
                        // Wake exactly when ceiling seconds should next change.
                        (remainingMillis - 1L) % 1000L + 1L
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
        running = false
        remainingMillis = 90_000L
        publish(90, false)
    }

    private fun remainingAt(nowMillis: Long): Long =
        (deadlineMillis - nowMillis).coerceIn(0L, 90_000L)

    private fun seconds(millis: Long): Int = ((millis + 999L) / 1000L).toInt()
}
