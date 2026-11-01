package com.eli.ballisticspec.core.designsystem.ui.preview

import java.util.Locale

object BallisticUnitFieldPresets {
    val velocityMps: (Float) -> Float = { mps -> mps * 3.28084f }
    val velocityFps: (Float) -> Float = { fps -> fps / 3.28084f }
    val formatVelocity: (Float) -> String = { v -> String.format(Locale.US, "%.0f", v) }
    val validatePositive: (String, Float?, Boolean) -> String? = { _, value, _ ->
        if (value == null || value <= 0f) "Must be positive" else null
    }
}
