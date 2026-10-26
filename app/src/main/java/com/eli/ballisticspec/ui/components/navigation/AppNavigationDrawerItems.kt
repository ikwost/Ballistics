package com.eli.ballisticspec.ui.components.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDrawerExpandableItem
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSpecDrawerItem
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.ui.navigation.AppDestinations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun ColumnScope.AppNavigationDrawerMenuSections(
    currentRoute: Any?,
    onNavigateToRoute: (Any) -> Unit,
    drawerState: DrawerState,
    scope: CoroutineScope,
    showGroupRow: Boolean,
    onToggleGroupRow: (() -> Unit)?,
    showTargetGrid: Boolean,
    onToggleTargetGrid: (() -> Unit)?,
    targetImageUri: String?,
    onLaunchMlKitScanner: () -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onClearTargetImage: () -> Unit,
    onResetCalibration: () -> Unit
) {
    var isAddPhotoExpanded by remember { mutableStateOf(false) }

    val navigateAndClose: (Any) -> Unit = { target ->
        if (currentRoute != target) onNavigateToRoute(target)
        scope.launch { drawerState.close() }
    }
    val closeAndRun: (() -> Unit) -> Unit = { action ->
        scope.launch {
            drawerState.close()
            action()
        }
    }

    // --- Section 1: Main Destinations ---
    Text(
        text = stringResource(R.string.menu_navigation),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
    )

    BallisticSpecDrawerItem(
        label = stringResource(R.string.menu_target_analysis),
        icon = BallisticIcons.Analytics,
        selected = currentRoute == AppDestinations.TargetAnalysis,
        onClick = { navigateAndClose(AppDestinations.TargetAnalysis) }
    )
    BallisticSpecDrawerItem(
        label = stringResource(R.string.ballistic_table_title),
        icon = BallisticIcons.TableChart,
        selected = currentRoute == AppDestinations.BallisticTable,
        onClick = { navigateAndClose(AppDestinations.BallisticTable) }
    )
    BallisticSpecDrawerItem(
        label = stringResource(R.string.menu_sniper_mode),
        icon = BallisticIcons.Adjust,
        selected = currentRoute == AppDestinations.SniperMode,
        onClick = { navigateAndClose(AppDestinations.SniperMode) }
    )
    BallisticSpecDrawerItem(
        label = stringResource(R.string.menu_match_management),
        icon = BallisticIcons.Layers,
        selected = currentRoute == AppDestinations.MatchManagement,
        onClick = { navigateAndClose(AppDestinations.MatchManagement) }
    )
    BallisticSpecDrawerItem(
        label = stringResource(R.string.favorites_title),
        icon = BallisticIcons.Favorite,
        selected = currentRoute == AppDestinations.Favorites,
        onClick = { navigateAndClose(AppDestinations.Favorites) }
    )
    BallisticSpecDrawerItem(
        label = stringResource(R.string.menu_shot_timer),
        icon = BallisticIcons.Analytics,
        selected = currentRoute == AppDestinations.ShotTimer,
        onClick = { navigateAndClose(AppDestinations.ShotTimer) }
    )
    BallisticSpecDrawerItem(
        label = stringResource(R.string.menu_hit_factor),
        icon = BallisticIcons.Balance,
        selected = currentRoute is AppDestinations.HitFactor,
        onClick = {
            if (currentRoute !is AppDestinations.HitFactor) onNavigateToRoute(AppDestinations.HitFactor())
            scope.launch { drawerState.close() }
        }
    )

    Spacer(modifier = Modifier.height(12.dp))
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    Spacer(modifier = Modifier.height(12.dp))

    // --- Section 2: Session & Ballistic Actions ---
    Text(
        text = stringResource(R.string.menu_session_tools),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
    )

    if (onToggleGroupRow != null) {
        BallisticSpecDrawerItem(
            label = stringResource(R.string.toggle_group_row_cd),
            icon = BallisticIcons.Layers,
            selected = showGroupRow,
            onClick = { closeAndRun(onToggleGroupRow) }
        )
    }

    if (onToggleTargetGrid != null) {
        BallisticSpecDrawerItem(
            label = stringResource(R.string.toggle_grid_cd),
            icon = BallisticIcons.GridOn,
            selected = showTargetGrid,
            onClick = { closeAndRun(onToggleTargetGrid) }
        )
    }

    // --- Expandable "Add Target Picture" Dropdown Group ---
    BallisticSpecDrawerExpandableItem(
        label = stringResource(R.string.menu_add_target_photo),
        icon = BallisticIcons.AddPhoto,
        isExpanded = isAddPhotoExpanded,
        onToggleExpand = { isAddPhotoExpanded = !isAddPhotoExpanded }
    )

    AnimatedVisibility(
        visible = isAddPhotoExpanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut()
    ) {
        Column(modifier = Modifier.padding(start = 16.dp)) {
            BallisticSpecDrawerItem(
                label = stringResource(R.string.scan_target_mlkit),
                icon = BallisticIcons.DocumentScanner,
                selected = false,
                onClick = { closeAndRun(onLaunchMlKitScanner) }
            )
            BallisticSpecDrawerItem(
                label = stringResource(R.string.take_photo_camera),
                icon = BallisticIcons.PhotoCamera,
                selected = false,
                onClick = { closeAndRun(onTakeCameraPhoto) }
            )
            BallisticSpecDrawerItem(
                label = stringResource(R.string.pick_photo_gallery),
                icon = BallisticIcons.PhotoLibrary,
                selected = false,
                onClick = { closeAndRun(onPickGalleryPhoto) }
            )
            if (targetImageUri != null) {
                BallisticSpecDrawerItem(
                    label = stringResource(R.string.remove_target_photo),
                    icon = BallisticIcons.RemoveCircle,
                    selected = false,
                    isDestructive = true,
                    onClick = { closeAndRun(onClearTargetImage) }
                )
            }
        }
    }

    BallisticSpecDrawerItem(
        label = stringResource(R.string.reset_calibration),
        icon = BallisticIcons.Refresh,
        selected = false,
        onClick = { closeAndRun(onResetCalibration) }
    )
    BallisticSpecDrawerItem(
        label = stringResource(R.string.settings_title),
        icon = BallisticIcons.Settings,
        selected = currentRoute == AppDestinations.Settings,
        onClick = { navigateAndClose(AppDestinations.Settings) }
    )

    Spacer(modifier = Modifier.weight(1f))
    Spacer(modifier = Modifier.height(16.dp))

    // --- Footer: App Version Info ---
    Text(
        text = stringResource(R.string.drawer_footer_format, "1.0.0"),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
    )
}
