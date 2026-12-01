package com.eli.ballisticspec.domain.util

import kotlin.math.PI
import kotlin.math.atan2

/** Physical clockwise wind origin: top=12, right=3, bottom=6, left=9. */
object WindClockMath {
    fun normalizeClockHour(clockHour: Float): Float? {
        if (!clockHour.isFinite()) return null
        val remainder = clockHour.toDouble() % 12.0
        val wrapped = if (remainder < 0.0) remainder + 12.0 else remainder
        val hour = wrapped.toFloat()
        // Float rounding can place a direction immediately below twelve at twelve.
        return if (hour == 0f || hour == 12f) 12f else hour
    }

    fun clockToDegrees(clockHour: Float): Float {
        val hour = normalizeClockHour(clockHour) ?: return Float.NaN
        return (hour % 12f) * 30f
    }

    fun clockHourFromPoint(x: Float, y: Float, centerX: Float, centerY: Float): Float? {
        if (!x.isFinite() || !y.isFinite() || !centerX.isFinite() || !centerY.isFinite()) return null
        val dx = x.toDouble() - centerX.toDouble()
        val dy = y.toDouble() - centerY.toDouble()
        if (dx == 0.0 && dy == 0.0) return null
        var degrees = (atan2(dy, dx) * 180.0 / PI) + 90.0
        if (degrees < 0.0) degrees += 360.0
        return normalizeClockHour((degrees / 30.0).toFloat())
    }
}
