package com.eli.ballisticspec.ui.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.eli.ballisticspec.ui.navigation.AppDestinations

data class DrawerPreviewState(val currentRoute: Any, val isCompact: Boolean)

class AppNavigationDrawerStateProvider : PreviewParameterProvider<DrawerPreviewState> {
    override val values: Sequence<DrawerPreviewState> = sequenceOf(
        // S1: Expanded Drawer (Phone Portrait)
        DrawerPreviewState(currentRoute = AppDestinations.TargetAnalysis, isCompact = false),
        // S2: Collapsed Navigation Rail (Tablet / Landscape HUD)
        DrawerPreviewState(currentRoute = AppDestinations.SniperMode, isCompact = true)
    )
}
