package com.eli.ballisticspec.ui.components.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.icon.BallisticIcons
import com.eli.ballisticspec.core.designsystem.ui.modifier.bounceClick
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.ui.mapper.displayName
import com.eli.ballisticspec.ui.navigation.AppDestinations
import kotlinx.coroutines.launch

/**
 * Modern side navigation drawer component using BallisticSpec atomic drawer items and centralized icons.
 */
@Composable
fun AppNavigationDrawer(
    drawerState: DrawerState,
    currentRoute: Any?,
    modifier: Modifier = Modifier,
    activeProfile: ShootingProfile? = null,
    targetImageUri: String? = null,
    showGroupRow: Boolean = false,
    showTargetGrid: Boolean = false,
    onNavigateToRoute: (Any) -> Unit,
    onTakeCameraPhoto: () -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onLaunchMlKitScanner: () -> Unit,
    onClearTargetImage: () -> Unit,
    onToggleGroupRow: (() -> Unit)? = null,
    onToggleTargetGrid: (() -> Unit)? = null,
    onResetCalibration: () -> Unit,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()

    val isGestureEnabled = currentRoute in listOf(
        AppDestinations.TargetAnalysis,
        AppDestinations.BallisticTable,
        AppDestinations.Favorites,
        AppDestinations.ShotTimer,
        AppDestinations.Settings,
        AppDestinations.SniperMode,
        AppDestinations.MatchManagement
    ) || currentRoute is AppDestinations.HitFactor


    BackHandler(enabled = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = isGestureEnabled,
        modifier = modifier,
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
                                    imageVector = BallisticIcons.Adjust,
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
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Active Profile Card
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bounceClick(enabled = true) {
                                if (currentRoute != AppDestinations.Favorites) {
                                    onNavigateToRoute(AppDestinations.Favorites)
                                }
                                scope.launch { drawerState.close() }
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
                                            imageVector = BallisticIcons.Star,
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
                                    text = activeProfile?.title ?: stringResource(R.string.menu_default_profile),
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
                                    stringResource(R.string.menu_tap_select_profile)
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

                    AppNavigationDrawerMenuSections(
                        currentRoute = currentRoute,
                        onNavigateToRoute = onNavigateToRoute,
                        drawerState = drawerState,
                        scope = scope,
                        showGroupRow = showGroupRow,
                        onToggleGroupRow = onToggleGroupRow,
                        showTargetGrid = showTargetGrid,
                        onToggleTargetGrid = onToggleTargetGrid,
                        targetImageUri = targetImageUri,
                        onLaunchMlKitScanner = onLaunchMlKitScanner,
                        onTakeCameraPhoto = onTakeCameraPhoto,
                        onPickGalleryPhoto = onPickGalleryPhoto,
                        onClearTargetImage = onClearTargetImage,
                        onResetCalibration = onResetCalibration
                    )
                }
            }
        },
        content = content
    )
}
