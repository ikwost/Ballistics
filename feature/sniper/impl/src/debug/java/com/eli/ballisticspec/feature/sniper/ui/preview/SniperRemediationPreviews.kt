package com.eli.ballisticspec.feature.sniper.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.core.model.RangeCardTarget
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.components.RangeInputBottomSheet
import com.eli.ballisticspec.feature.sniper.ui.components.WindSetupBottomSheet
import com.eli.ballisticspec.feature.sniper.ui.components.WindRoseDial

@Preview(widthDp = 320, heightDp = 640, fontScale = 2f)
@Composable
private fun SniperExpandedLargeFontPreview() = SniperVisualScreen(
    SniperVisualFixtures.solved.copy(isViewerExpanded = true)
)

@Preview(widthDp = 840, heightDp = 480, locale = "de")
@Composable
private fun SniperWideGermanPreview() = SniperVisualScreen(SniperVisualFixtures.solved, dark = true)

@Preview(widthDp = 360, heightDp = 800, locale = "ar")
@Composable
private fun SniperArabicNightPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        SniperVisualScreen(
            SniperVisualFixtures.solved.copy(themeMode = com.eli.ballisticspec.core.model.ThemeMode.NIGHT_VISION),
            dark = true,
            nightVision = true
        )
    }
}

@Preview(widthDp = 320, heightDp = 640, fontScale = 2f)
@Composable
private fun SniperPopulatedRangeLargeFontPreview() = SniperVisualScreen(
    SniperVisualFixtures.solved.copy(displayMode = ReticleDisplayMode.RANGE_CARD_VIEW, isViewerExpanded = true,
        rangeCardTargets = listOf(RangeCardTarget("one", "Long target label", 500f, solution = SniperVisualFixtures.solved.solution)))
)

@Preview(widthDp = 320, heightDp = 640, fontScale = 2f)
@Composable
private fun SniperTurretLargeFontPreview() = SniperVisualScreen(
    SniperVisualFixtures.solved.copy(displayMode = ReticleDisplayMode.LARGE_DIAL_VIEW, isViewerExpanded = true)
)

@Preview(widthDp = 320, heightDp = 480, fontScale = 2f)
@Composable
private fun SniperRangeSheetLargeFontPreview() {
    BallisticPreviewEnvironment { RangeInputBottomSheet(500f, true, {}, {}) }
}

@Preview(widthDp = 320, heightDp = 480, fontScale = 2f, locale = "de")
@Composable
private fun SniperWindSheetLargeFontPreview() {
    val state = SniperVisualFixtures.solved
    BallisticPreviewEnvironment {
        WindSetupBottomSheet(state.windBracket, state.windSpeedUnit, state.windReferenceMode,
            state.isWindDirectionLocked, state.aerodynamicJumpMil, {}, { _, _ -> }, {}, {}, {}, {})
    }
}

@Preview(widthDp = 288, heightDp = 1400, fontScale = 2f, locale = "de")
@Composable
private fun SniperWindDialLargeFontPreview() {
    val state = SniperVisualFixtures.solved
    BallisticPreviewEnvironment {
        WindRoseDial(state.windBracket, state.windSpeedUnit, {}, onWindSpeedChanged = { _, _ -> })
    }
}
