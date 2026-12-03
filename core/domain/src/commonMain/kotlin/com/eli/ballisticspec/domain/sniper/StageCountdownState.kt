package com.eli.ballisticspec.domain.sniper

/**
 * Pure, immutable state machine for the independent 90-second Sniper HUD stage countdown.
 * Preserves fractional millisecond pause budgets and monotonic ceiling-second transitions across
 * Android coroutine dispatch and iOS TCA `@Reducer` timing effects.
 */
data class StageCountdownState(
    val remainingMillis: Long = DEFAULT_DURATION_MILLIS,
    val deadlineMillis: Long = 0L,
    val isRunning: Boolean = false
) {
    val displaySeconds: Int
        get() = ceilingSeconds(remainingMillis)

    fun toggle(nowMillis: Long): StageCountdownState =
        if (isRunning) {
            copy(remainingMillis = remainingAt(nowMillis), isRunning = false)
        } else if (remainingMillis <= 0L) {
            copy(remainingMillis = 0L, isRunning = false)
        } else {
            copy(deadlineMillis = nowMillis + remainingMillis, isRunning = true)
        }

    fun tick(nowMillis: Long): StageCountdownState {
        if (!isRunning) return this
        val remaining = remainingAt(nowMillis)
        return copy(remainingMillis = remaining, isRunning = remaining > 0L)
    }

    fun nextTickDelayMillis(): Long? {
        if (!isRunning || remainingMillis <= 0L) return null
        return (remainingMillis - 1L) % 1_000L + 1L
    }

    fun reset(): StageCountdownState = StageCountdownState()

    fun remainingAt(nowMillis: Long): Long =
        (deadlineMillis - nowMillis).coerceIn(0L, DEFAULT_DURATION_MILLIS)

    companion object {
        const val DEFAULT_DURATION_MILLIS = 90_000L
        const val DEFAULT_DURATION_SECONDS = 90

        fun ceilingSeconds(millis: Long): Int = ((millis + 999L) / 1_000L).toInt()
    }
}
