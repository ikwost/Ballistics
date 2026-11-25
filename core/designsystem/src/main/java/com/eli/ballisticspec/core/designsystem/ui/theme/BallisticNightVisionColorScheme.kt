package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

enum class BallisticNightVisionPalette(val primaryColor: Color) {
    RED(Color(0xFFFF1744)),
    CRIMSON(Color(0xFFFF3D57)),
    CORAL(Color(0xFFFF5252)),
    ORANGE(Color(0xFFFF6D00)),
    TANGERINE(Color(0xFFFF9100)),
    AMBER(Color(0xFFFFB300)),
    GOLD(Color(0xFFFFD600)),
    YELLOW(Color(0xFFFFEA00)),
    CHARTREUSE(Color(0xFFC6FF00)),
    LIME(Color(0xFF76FF03)),
    GREEN(Color(0xFF00E676)),
    EMERALD(Color(0xFF1DE9B6)),
    TEAL(Color(0xFF00BFA5)),
    CYAN(Color(0xFF00E5FF)),
    SKY(Color(0xFF40C4FF)),
    BLUE(Color(0xFF5C9DFF)),
    INDIGO(Color(0xFF8C7BFF)),
    VIOLET(Color(0xFFBA68FF)),
    MAGENTA(Color(0xFFE040FB)),
    ROSE(Color(0xFFFF4081)),
    WARM_WHITE(Color(0xFFFFF3E0)),
    WHITE_PHOSPHOR(Color(0xFFE2F1F8))
}

/**
 * Exact integer-channel sRGB blend avoiding Oklab hue drift or float quantization collisions
 * across adjacent dark Night Vision surface elevations.
 */
private fun blendSrgb(startArgb: Int, endArgb: Int, fraction: Float): Color {
    val r1 = (startArgb shr 16) and 0xFF
    val g1 = (startArgb shr 8) and 0xFF
    val b1 = startArgb and 0xFF
    val r2 = (endArgb shr 16) and 0xFF
    val g2 = (endArgb shr 8) and 0xFF
    val b2 = endArgb and 0xFF
    val r = (r1 + (r2 - r1) * fraction).roundToInt().coerceIn(0, 255)
    val g = (g1 + (g2 - g1) * fraction).roundToInt().coerceIn(0, 255)
    val b = (b1 + (b2 - b1) * fraction).roundToInt().coerceIn(0, 255)
    return Color(red = r, green = g, blue = b)
}

/**
 * Builds an OLED-black, hue-stepped Night Vision [ColorScheme] for the selected [palette].
 * Every palette keeps `#000000` background / lowest container and monochromatic low-glare tokens.
 */
fun ballisticNightVisionColorScheme(
    palette: BallisticNightVisionPalette = BallisticNightVisionPalette.RED
): ColorScheme {
    val primaryArgb = palette.primaryColor.toArgb()
    val blackArgb = 0xFF000000.toInt()
    val whiteArgb = 0xFFFFFFFF.toInt()

    val primaryContainer = blendSrgb(blackArgb, primaryArgb, 0.22f)
    val onPrimaryContainer = blendSrgb(primaryArgb, whiteArgb, 0.65f)
    val secondaryContainer = blendSrgb(blackArgb, primaryArgb, 0.27f)
    val onSurface = blendSrgb(primaryArgb, whiteArgb, 0.48f)
    val inverseSurface = blendSrgb(blackArgb, primaryArgb, 0.195f)

    return darkColorScheme(
        primary = palette.primaryColor,
        onPrimary = Color.Black,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = blendSrgb(primaryArgb, whiteArgb, 0.30f),
        secondary = blendSrgb(primaryArgb, whiteArgb, 0.25f),
        onSecondary = Color.Black,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onPrimaryContainer,
        tertiary = palette.primaryColor,
        onTertiary = Color.Black,
        tertiaryContainer = primaryContainer,
        onTertiaryContainer = onPrimaryContainer,
        surface = blendSrgb(blackArgb, primaryArgb, 0.075f),
        onSurface = onSurface,
        surfaceVariant = blendSrgb(blackArgb, primaryArgb, 0.145f),
        onSurfaceVariant = blendSrgb(primaryArgb, whiteArgb, 0.62f),
        surfaceTint = palette.primaryColor,
        inverseSurface = inverseSurface,
        inverseOnSurface = blendSrgb(primaryArgb, whiteArgb, 0.72f),
        surfaceBright = blendSrgb(blackArgb, primaryArgb, 0.23f),
        surfaceDim = blendSrgb(blackArgb, primaryArgb, 0.045f),
        surfaceContainer = blendSrgb(blackArgb, primaryArgb, 0.12f),
        surfaceContainerHigh = blendSrgb(blackArgb, primaryArgb, 0.16f),
        surfaceContainerHighest = inverseSurface,
        surfaceContainerLow = blendSrgb(blackArgb, primaryArgb, 0.095f),
        surfaceContainerLowest = Color.Black,
        outline = blendSrgb(blackArgb, primaryArgb, 0.62f),
        outlineVariant = blendSrgb(blackArgb, primaryArgb, 0.34f),
        scrim = Color.Black,
        error = palette.primaryColor,
        onError = Color.Black,
        errorContainer = secondaryContainer,
        onErrorContainer = onPrimaryContainer,
        background = Color.Black,
        onBackground = onSurface
    )
}

fun ballisticNightVisionGradientColors(
    palette: BallisticNightVisionPalette = BallisticNightVisionPalette.RED
): GradientColors {
    val primaryArgb = palette.primaryColor.toArgb()
    val blackArgb = 0xFF000000.toInt()
    return GradientColors(
        top = Color.Black,
        bottom = blendSrgb(blackArgb, primaryArgb, 0.075f),
        container = blendSrgb(blackArgb, primaryArgb, 0.12f)
    )
}

/** Default red-phosphor Night Vision palette preserved for compatibility. */
val BallisticNightVisionColorScheme: ColorScheme =
    ballisticNightVisionColorScheme(BallisticNightVisionPalette.RED)
