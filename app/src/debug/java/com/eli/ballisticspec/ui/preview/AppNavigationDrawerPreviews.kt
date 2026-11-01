package com.eli.ballisticspec.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import com.eli.ballisticspec.core.designsystem.ui.preview.BallisticThemePreviews
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticPreviewEnvironment
import com.eli.ballisticspec.ui.components.navigation.AppNavigationDrawer

@BallisticThemePreviews
@Composable
private fun AppNavigationDrawer_Full_Preview(
    @PreviewParameter(AppNavigationDrawerStateProvider::class) state: DrawerPreviewState
) {
    BallisticPreviewEnvironment(darkTheme = false) {
        val drawerState = remember { DrawerState(DrawerValue.Open) }
        AppNavigationDrawer(
            drawerState = drawerState,
            currentRoute = state.currentRoute,
            onNavigateToRoute = {},
            onTakeCameraPhoto = {},
            onPickGalleryPhoto = {},
            onLaunchMlKitScanner = {},
            onClearTargetImage = {},
            onToggleGroupRow = {},
            onToggleTargetGrid = {},
            onResetCalibration = {},
            content = {
                Box(modifier = Modifier.fillMaxSize()) {
                    Text("App Content Workspace")
                }
            }
        )
    }
}
