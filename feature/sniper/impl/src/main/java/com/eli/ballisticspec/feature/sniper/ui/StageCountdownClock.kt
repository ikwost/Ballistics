package com.eli.ballisticspec.feature.sniper.ui

/** Monotonic running time, including device sleep, for the independent HUD countdown. */
interface StageCountdownClock {
    fun elapsedRealtimeMillis(): Long
}

internal object AndroidStageCountdownClock : StageCountdownClock {
    override fun elapsedRealtimeMillis(): Long = android.os.SystemClock.elapsedRealtime()
}
