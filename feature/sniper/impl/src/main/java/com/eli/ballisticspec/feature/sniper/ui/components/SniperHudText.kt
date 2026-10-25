package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.eli.ballisticspec.core.common.R
import java.util.Locale

/** Formats localized HUD wrappers around already formatted canonical numeric displays. */
@Composable
internal fun sniperHudText(@StringRes key: Int, vararg args: Any): String =
    String.format(Locale.US, stringResource(key), *args)

/** Direction tokens belong to the solution; click signs do not determine dial direction. */
@Composable
internal fun sniperElevationDirection(direction: String): String = when (direction) {
    "UP" -> stringResource(R.string.direction_up)
    "DOWN" -> stringResource(R.string.direction_down)
    else -> direction
}

@Composable
internal fun sniperWindDirection(direction: String): String = when (direction) {
    "L" -> stringResource(R.string.sniper_direction_left_short)
    "R" -> stringResource(R.string.sniper_direction_right_short)
    else -> direction
}
