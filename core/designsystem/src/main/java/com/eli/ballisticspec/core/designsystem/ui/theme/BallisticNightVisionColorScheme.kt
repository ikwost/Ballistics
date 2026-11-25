package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

enum class BallisticNightVisionPalette {
    RED,
    GREEN,
    AMBER,
    CYAN
}

/**
 * Builds an OLED-black, hue-stepped Night Vision [ColorScheme] for the selected [palette].
 * Every palette keeps `#000000` background / lowest container and monochromatic low-glare tokens.
 */
fun ballisticNightVisionColorScheme(
    palette: BallisticNightVisionPalette = BallisticNightVisionPalette.RED
): ColorScheme = when (palette) {
    BallisticNightVisionPalette.RED -> darkColorScheme(
        primary = Color(0xFFFF1744),
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF3E000C),
        onPrimaryContainer = Color(0xFFFFCDD2),
        inversePrimary = Color(0xFFFF5252),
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
        surfaceTint = Color(0xFFFF1744),
        inverseSurface = Color(0xFF2B000C),
        inverseOnSurface = Color(0xFFFFCDD2),
        surfaceBright = Color(0xFF33000E),
        surfaceDim = Color(0xFF060001),
        surfaceContainer = Color(0xFF140005),
        surfaceContainerHigh = Color(0xFF200008),
        surfaceContainerHighest = Color(0xFF2B000C),
        surfaceContainerLow = Color(0xFF0F0004),
        surfaceContainerLowest = Color.Black,
        outline = Color(0xFFB71C1C),
        outlineVariant = Color(0xFF5C000B),
        scrim = Color.Black,
        error = Color(0xFFFF1744),
        onError = Color.Black,
        errorContainer = Color(0xFF4A000F),
        onErrorContainer = Color(0xFFFFCDD2),
        background = Color.Black,
        onBackground = Color(0xFFFF8A80)
    )

    BallisticNightVisionPalette.GREEN -> darkColorScheme(
        primary = Color(0xFF00E676),
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF003314),
        onPrimaryContainer = Color(0xFFB9F6CA),
        inversePrimary = Color(0xFF69F0AE),
        secondary = Color(0xFF69F0AE),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF003D1A),
        onSecondaryContainer = Color(0xFFB9F6CA),
        tertiary = Color(0xFF00E676),
        onTertiary = Color.Black,
        tertiaryContainer = Color(0xFF003314),
        onTertiaryContainer = Color(0xFFB9F6CA),
        surface = Color(0xFF000A03),
        onSurface = Color(0xFF69F0AE),
        surfaceVariant = Color(0xFF001F0A),
        onSurfaceVariant = Color(0xFFA5D6A7),
        surfaceTint = Color(0xFF00E676),
        inverseSurface = Color(0xFF002B0F),
        inverseOnSurface = Color(0xFFB9F6CA),
        surfaceBright = Color(0xFF003314),
        surfaceDim = Color(0xFF000602),
        surfaceContainer = Color(0xFF001407),
        surfaceContainerHigh = Color(0xFF00200B),
        surfaceContainerHighest = Color(0xFF002B0F),
        surfaceContainerLow = Color(0xFF000F05),
        surfaceContainerLowest = Color.Black,
        outline = Color(0xFF1B5E20),
        outlineVariant = Color(0xFF004D1C),
        scrim = Color.Black,
        error = Color(0xFF76FF03),
        onError = Color.Black,
        errorContainer = Color(0xFF003D1A),
        onErrorContainer = Color(0xFFB9F6CA),
        background = Color.Black,
        onBackground = Color(0xFF69F0AE)
    )

    BallisticNightVisionPalette.AMBER -> darkColorScheme(
        primary = Color(0xFFFFB300),
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF3A2200),
        onPrimaryContainer = Color(0xFFFFE082),
        inversePrimary = Color(0xFFFFCA28),
        secondary = Color(0xFFFFCA28),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF472A00),
        onSecondaryContainer = Color(0xFFFFE082),
        tertiary = Color(0xFFFFB300),
        onTertiary = Color.Black,
        tertiaryContainer = Color(0xFF3A2200),
        onTertiaryContainer = Color(0xFFFFE082),
        surface = Color(0xFF0A0600),
        onSurface = Color(0xFFFFCC80),
        surfaceVariant = Color(0xFF1F1400),
        onSurfaceVariant = Color(0xFFFFE0B2),
        surfaceTint = Color(0xFFFFB300),
        inverseSurface = Color(0xFF2B1C00),
        inverseOnSurface = Color(0xFFFFE082),
        surfaceBright = Color(0xFF332100),
        surfaceDim = Color(0xFF060400),
        surfaceContainer = Color(0xFF140D00),
        surfaceContainerHigh = Color(0xFF201500),
        surfaceContainerHighest = Color(0xFF2B1C00),
        surfaceContainerLow = Color(0xFF0F0A00),
        surfaceContainerLowest = Color.Black,
        outline = Color(0xFFE65100),
        outlineVariant = Color(0xFF5C3300),
        scrim = Color.Black,
        error = Color(0xFFFF6D00),
        onError = Color.Black,
        errorContainer = Color(0xFF472A00),
        onErrorContainer = Color(0xFFFFE082),
        background = Color.Black,
        onBackground = Color(0xFFFFCC80)
    )

    BallisticNightVisionPalette.CYAN -> darkColorScheme(
        primary = Color(0xFF00E5FF),
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF00323A),
        onPrimaryContainer = Color(0xFFB2EBF2),
        inversePrimary = Color(0xFF84FFFF),
        secondary = Color(0xFF84FFFF),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF003D47),
        onSecondaryContainer = Color(0xFFB2EBF2),
        tertiary = Color(0xFF00E5FF),
        onTertiary = Color.Black,
        tertiaryContainer = Color(0xFF00323A),
        onTertiaryContainer = Color(0xFFB2EBF2),
        surface = Color(0xFF00090A),
        onSurface = Color(0xFF80DEEA),
        surfaceVariant = Color(0xFF001C1F),
        onSurfaceVariant = Color(0xFFB2EBF2),
        surfaceTint = Color(0xFF00E5FF),
        inverseSurface = Color(0xFF00282E),
        inverseOnSurface = Color(0xFFB2EBF2),
        surfaceBright = Color(0xFF00323A),
        surfaceDim = Color(0xFF000506),
        surfaceContainer = Color(0xFF001316),
        surfaceContainerHigh = Color(0xFF001E22),
        surfaceContainerHighest = Color(0xFF00282E),
        surfaceContainerLow = Color(0xFF000E10),
        surfaceContainerLowest = Color.Black,
        outline = Color(0xFF00838F),
        outlineVariant = Color(0xFF004D56),
        scrim = Color.Black,
        error = Color(0xFF40C4FF),
        onError = Color.Black,
        errorContainer = Color(0xFF003D47),
        onErrorContainer = Color(0xFFB2EBF2),
        background = Color.Black,
        onBackground = Color(0xFF80DEEA)
    )
}

fun ballisticNightVisionGradientColors(
    palette: BallisticNightVisionPalette = BallisticNightVisionPalette.RED
): GradientColors = when (palette) {
    BallisticNightVisionPalette.RED -> GradientColors(
        top = Color.Black,
        bottom = Color(0xFF0A0002),
        container = Color(0xFF140005)
    )
    BallisticNightVisionPalette.GREEN -> GradientColors(
        top = Color.Black,
        bottom = Color(0xFF000A03),
        container = Color(0xFF001407)
    )
    BallisticNightVisionPalette.AMBER -> GradientColors(
        top = Color.Black,
        bottom = Color(0xFF0A0600),
        container = Color(0xFF140D00)
    )
    BallisticNightVisionPalette.CYAN -> GradientColors(
        top = Color.Black,
        bottom = Color(0xFF00090A),
        container = Color(0xFF001316)
    )
}

/** Default red-phosphor Night Vision palette preserved for compatibility. */
val BallisticNightVisionColorScheme: ColorScheme =
    ballisticNightVisionColorScheme(BallisticNightVisionPalette.RED)
