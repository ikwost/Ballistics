package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * High-Contrast Monochromatic Night Vision Color Scheme (Zero blue/green bleed).
 * Optimized for tactical low-light/NVG red phosphor preservation.
 */
val SniperNightVisionColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFF1744),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3E000C),
    onPrimaryContainer = Color(0xFFFFCDD2),
    secondary = Color(0xFFFF5252),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF4A000F),
    onSecondaryContainer = Color(0xFFFFCDD2),
    tertiary = Color(0xFFFF1744),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF3E000C),
    onTertiaryContainer = Color(0xFFFFCDD2),
    surface = Color(0xFF0A0002),
    onSurface = Color(0xFFFF8A80),
    surfaceVariant = Color(0xFF1F0008),
    onSurfaceVariant = Color(0xFFFFB4AB),
    surfaceContainer = Color(0xFF140005),
    surfaceContainerHigh = Color(0xFF200008),
    surfaceContainerHighest = Color(0xFF2B000C),
    surfaceContainerLow = Color(0xFF0F0004),
    surfaceContainerLowest = Color.Black,
    outline = Color(0xFFB71C1C),
    outlineVariant = Color(0xFF5C000B),
    error = Color(0xFFFF1744),
    onError = Color.Black,
    background = Color.Black,
    onBackground = Color(0xFFFF8A80)
)
