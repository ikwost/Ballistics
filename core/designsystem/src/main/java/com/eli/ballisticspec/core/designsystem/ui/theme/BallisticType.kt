package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Presentation aliases for existing feature readouts; the Material typography stays unchanged. */
object BallisticType {
    val targetMetric: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)

    val targetMetricLabel: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)

    val targetStatus: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black)

    val hitFactorHero: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.headlineLarge.copy(
            fontSize = 38.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace
        )

    val summaryBadge: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)

    val summaryTime: TextStyle
        @Composable @ReadOnlyComposable get() = summaryBadge.copy(fontFamily = FontFamily.Monospace)

    val timerValue: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.displayLarge.copy(
            fontSize = 64.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace
        )

    val timerHighVisibilityValue: TextStyle
        @Composable @ReadOnlyComposable get() = timerValue.copy(fontSize = 76.sp)

    val timerMetric: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace
        )

    val timerMetricLabel: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)

    val statMetric: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)

    val statUnit: TextStyle
        @Composable @ReadOnlyComposable get() = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
}
