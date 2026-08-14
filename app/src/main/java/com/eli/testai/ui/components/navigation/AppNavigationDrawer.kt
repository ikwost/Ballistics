package com.eli.testai.ui.components.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eli.testai.R
import com.eli.testai.domain.model.GunTypePreset
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.ui.navigation.AppDestinations
import kotlinx.coroutines.launch

/**
 * Gmail-style Modal Side Navigation Drawer component with expandable "Add target picture" dropdown menu.
 */
@Composable
fun AppNavigationDrawer(
    drawerState: DrawerState,
    currentRoute: String?,
    activeProfile: ShootingProfile? = null,
    targetImageUri: String? = null,
    showGroupRow: Boolean = false,
    showTargetGrid: Boolean = false,
    onNavigateToRoute: (String) -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onLaunchMlKitScanner: () -> Unit,
    onClearTargetImage: () -> Unit,
    onToggleGroupRow: (() -> Unit)? = null,
    onToggleTargetGrid: (() -> Unit)? = null,
    onShareTable: () -> Unit,
    onResetCalibration: () -> Unit,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isAddPhotoExpanded by remember { mutableStateOf(false) }

    val isGestureEnabled = currentRoute in listOf(
        AppDestinations.TARGET_ANALYSIS,
        AppDestinations.BALLISTIC_TABLE,
        AppDestinations.FAVORITES,
        AppDestinations.SETTINGS
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isGestureEnabled,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier.width(320.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // --- Header: App Branding & Active Profile Summary Card ---
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Adjust,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ballistics & Group Analysis",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Active Profile Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch { drawerState.close() }
                                onNavigateToRoute(AppDestinations.FAVORITES)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!activeProfile?.imageUri.isNullOrBlank()) {
                                AsyncImage(
                                    model = activeProfile.imageUri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeProfile?.title ?: "Default Profile",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subText = if (activeProfile != null) {
                                    val gunTypePreset = GunTypePreset.entries.find { it.name == activeProfile.gunTypeName }
                                    val gunTypeName = (gunTypePreset?.displayName ?: activeProfile.gunTypeName).substringBefore(" / ")
                                    val caliberLabel = activeProfile.caliberName.substringBefore(" / ").substringBefore(" (")
                                    "$gunTypeName · $caliberLabel"
                                } else {
                                    "Tap to select profile"
                                }
                                Text(
                                    text = subText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // --- Section 1: Main Destinations ---
                    Text(
                        text = "Navigation",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )

                    DrawerItem(
                        label = "Target Analysis",
                        icon = Icons.Default.Analytics,
                        selected = currentRoute == AppDestinations.TARGET_ANALYSIS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToRoute(AppDestinations.TARGET_ANALYSIS)
                        }
                    )

                    DrawerItem(
                        label = stringResource(R.string.ballistic_table_title),
                        icon = Icons.Default.TableChart,
                        selected = currentRoute == AppDestinations.BALLISTIC_TABLE,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToRoute(AppDestinations.BALLISTIC_TABLE)
                        }
                    )

                    DrawerItem(
                        label = stringResource(R.string.favorites_title),
                        icon = Icons.Default.Favorite,
                        selected = currentRoute == AppDestinations.FAVORITES,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToRoute(AppDestinations.FAVORITES)
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // --- Section 2: Session & Ballistic Actions ---
                    Text(
                        text = "Session Tools",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )

                    if (onToggleGroupRow != null) {
                        DrawerItem(
                            label = stringResource(R.string.toggle_group_row_cd),
                            icon = Icons.Default.Layers,
                            selected = showGroupRow,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onToggleGroupRow()
                            }
                        )
                    }

                    if (onToggleTargetGrid != null) {
                        DrawerItem(
                            label = stringResource(R.string.toggle_grid_cd),
                            icon = Icons.Default.GridOn,
                            selected = showTargetGrid,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onToggleTargetGrid()
                            }
                        )
                    }

                    // --- Expandable "Add Target Picture" Dropdown Group ---
                    DrawerExpandableGroupItem(
                        label = "Add target picture",
                        icon = Icons.Default.AddAPhoto,
                        isExpanded = isAddPhotoExpanded,
                        onToggleExpand = { isAddPhotoExpanded = !isAddPhotoExpanded }
                    )

                    AnimatedVisibility(
                        visible = isAddPhotoExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(start = 16.dp)) {
                            DrawerItem(
                                label = stringResource(R.string.scan_target_mlkit),
                                icon = Icons.Default.DocumentScanner,
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onLaunchMlKitScanner()
                                }
                            )

                            DrawerItem(
                                label = stringResource(R.string.take_photo_camera),
                                icon = Icons.Default.PhotoCamera,
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onTakeCameraPhoto()
                                }
                            )

                            DrawerItem(
                                label = stringResource(R.string.pick_photo_gallery),
                                icon = Icons.Default.PhotoLibrary,
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    onPickGalleryPhoto()
                                }
                            )

                            if (targetImageUri != null) {
                                DrawerItem(
                                    label = stringResource(R.string.remove_target_photo),
                                    icon = Icons.Default.RemoveCircleOutline,
                                    selected = false,
                                    isDestructive = true,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        onClearTargetImage()
                                    }
                                )
                            }
                        }
                    }

                    DrawerItem(
                        label = stringResource(R.string.share_table),
                        icon = Icons.Default.Share,
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onShareTable()
                        }
                    )

                    DrawerItem(
                        label = stringResource(R.string.reset_calibration),
                        icon = Icons.Default.Refresh,
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onResetCalibration()
                        }
                    )

                    DrawerItem(
                        label = stringResource(R.string.settings_title),
                        icon = Icons.Default.Settings,
                        selected = currentRoute == AppDestinations.SETTINGS,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onNavigateToRoute(AppDestinations.SETTINGS)
                        }
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- Footer: App Version Info ---
                    Text(
                        text = "v1.0.0 · Test AI Ballistics",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
                    )
                }
            }
        },
        content = content
    )
}

@Composable
private fun DrawerExpandableGroupItem(
    label: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        },
        badge = {
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        },
        selected = false,
        onClick = onToggleExpand,
        shape = RoundedCornerShape(12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    )
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val iconColor = when {
        isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textColor = when {
        isDestructive -> MaterialTheme.colorScheme.error
        selected -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface
    }

    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(22.dp)
            )
        },
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            unselectedContainerColor = androidx.compose.ui.graphics.Color.Transparent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    )
}
