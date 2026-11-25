package com.eli.ballisticspec.core.designsystem.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    onError = md_theme_light_onError,
    errorContainer = md_theme_light_errorContainer,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    surfaceContainerLowest = md_theme_light_surfaceContainerLowest,
    surfaceContainerLow = md_theme_light_surfaceContainerLow,
    surfaceContainer = md_theme_light_surfaceContainer,
    surfaceContainerHigh = md_theme_light_surfaceContainerHigh,
    surfaceContainerHighest = md_theme_light_surfaceContainerHighest,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    onPrimary = OnNeonGreen,
    primaryContainer = NeonGreenContainer,
    onPrimaryContainer = OnNeonGreenContainer,
    secondary = ElectricBlue,
    onSecondary = OnElectricBlue,
    secondaryContainer = ElectricBlueContainer,
    onSecondaryContainer = OnElectricBlueContainer,
    tertiary = AmberGold,
    onTertiary = OnAmberGold,
    tertiaryContainer = AmberGoldContainer,
    onTertiaryContainer = OnAmberGoldContainer,
    background = SurfaceDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceContainerDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = CrimsonRed,
    onError = OnCrimsonRed,
    errorContainer = CrimsonRedContainer,
    onErrorContainer = OnCrimsonRedContainer
)

private val LightGradientColors = GradientColors(
    top = md_theme_light_surfaceContainerLowest,
    bottom = md_theme_light_surfaceContainerLow,
    container = md_theme_light_surfaceContainer
)

private val DarkGradientColors = GradientColors(
    top = SurfaceContainerLowestDark,
    bottom = SurfaceDark,
    container = SurfaceContainerDark
)

val LocalNightVisionActive = staticCompositionLocalOf { false }

/**
 * BallisticSpec Master Theme following Now in Android (NiA) design system patterns.
 * Defaults to curated tactical high-contrast palettes for maximum shooting range visibility.
 */
@Composable
fun BallisticSpecTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    nightVision: Boolean = false,
    nightVisionPalette: BallisticNightVisionPalette = BallisticNightVisionPalette.RED,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        nightVision -> ballisticNightVisionColorScheme(nightVisionPalette)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val backgroundTheme = remember(colorScheme) {
        BackgroundTheme(
            color = colorScheme.surface,
            tonalElevation = 2.dp
        )
    }

    val gradientColors = remember(darkTheme, nightVision, nightVisionPalette) {
        when {
            nightVision -> ballisticNightVisionGradientColors(nightVisionPalette)
            darkTheme -> DarkGradientColors
            else -> LightGradientColors
        }
    }

    val spacing = remember { Spacing() }

    CompositionLocalProvider(
        LocalBackgroundTheme provides backgroundTheme,
        LocalGradientColors provides gradientColors,
        LocalSpacing provides spacing,
        LocalNightVisionActive provides nightVision
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BallisticShapes,
            content = content
        )
    }
}