package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalAbsoluteTonalElevation
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Visual-only app environment shared by main and debug preview callers. */
@Composable
fun BallisticPreviewEnvironment(
    darkTheme: Boolean = isSystemInDarkTheme(),
    nightVision: Boolean = false,
    nightVisionPalette: BallisticNightVisionPalette = BallisticNightVisionPalette.RED,
    modifier: Modifier = Modifier,
    fullScreen: Boolean = true,
    content: @Composable () -> Unit
) {
    BallisticSpecTheme(
        darkTheme = darkTheme,
        nightVision = nightVision,
        nightVisionPalette = nightVisionPalette,
        dynamicColor = false
    ) {
        if (fullScreen) {
            BallisticBackground(modifier = modifier, content = content)
        } else {
            val background = LocalBackgroundTheme.current
            Surface(
                modifier = modifier,
                color = background.color,
                tonalElevation = background.tonalElevation
            ) {
                CompositionLocalProvider(LocalAbsoluteTonalElevation provides 0.dp) {
                    content()
                }
            }
        }
    }
}
