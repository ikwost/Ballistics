package com.eli.ballisticspec.core.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Provides whether global foreground keep-screen-on is active in the host Activity.
 * Routes with local keep-screen-on effects (such as SniperHudRoute) should preserve the
 * window flag on dispose when this is true.
 */
val LocalKeepScreenOnEnabled = staticCompositionLocalOf { false }
