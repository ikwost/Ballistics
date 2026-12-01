package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.domain.util.WindClockMath as SharedWindClockMath

/** Physical clockwise wind origin: top=12, right=3, bottom=6, left=9. */
internal object WindClockMath {
    fun normalizeClockHour(clockHour: Float): Float? = SharedWindClockMath.normalizeClockHour(clockHour)

    fun clockToDegrees(clockHour: Float): Float = SharedWindClockMath.clockToDegrees(clockHour)

    fun clockHourFromPoint(x: Float, y: Float, centerX: Float, centerY: Float): Float? =
        SharedWindClockMath.clockHourFromPoint(x, y, centerX, centerY)
}
