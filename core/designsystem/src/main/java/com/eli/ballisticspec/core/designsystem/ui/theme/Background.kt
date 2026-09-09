package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalAbsoluteTonalElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Background theme token holding background color and tonal elevation for Now in Android pattern.
 */
@Immutable
data class BackgroundTheme(
    val color: Color = Color.Unspecified,
    val tonalElevation: Dp = Dp.Unspecified
)

val LocalBackgroundTheme = staticCompositionLocalOf { BackgroundTheme() }

/**
 * Top-level screen background wrapper ensuring consistent surface color,
 * tonal elevation, and edge-to-edge rendering across all feature destinations.
 */
@Composable
fun BallisticBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val color = LocalBackgroundTheme.current.color.takeIf { it != Color.Unspecified }
        ?: MaterialTheme.colorScheme.background
    val tonalElevation = LocalBackgroundTheme.current.tonalElevation.takeIf { it != Dp.Unspecified }
        ?: 0.dp

    Surface(
        color = color,
        tonalElevation = tonalElevation,
        modifier = modifier.fillMaxSize()
    ) {
        CompositionLocalProvider(LocalAbsoluteTonalElevation provides 0.dp) {
            content()
        }
    }
}
