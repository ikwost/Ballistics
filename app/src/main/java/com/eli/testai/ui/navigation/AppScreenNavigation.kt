package com.eli.testai.ui.navigation

import android.content.Intent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.ui.ballistics.BallisticTableRoute
import com.eli.testai.ui.ballistics.BallisticTableViewModel
import com.eli.testai.ui.components.navigation.AppNavigationDrawer
import com.eli.testai.ui.favorites.AddProfileScreen
import com.eli.testai.ui.favorites.FavoritesRoute
import com.eli.testai.ui.settings.SettingsRoute
import com.eli.testai.ui.target.TargetAnalysisUiAction
import com.eli.testai.ui.target.TargetAnalysisUiState
import com.eli.testai.ui.target.TargetAnalysisViewModel
import com.eli.testai.ui.target.util.rememberTargetImageLaunchers
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import com.eli.testai.ui.target.TargetAnalysisRoute as TargetAnalysisScreenRoute

/**
 * App Navigation Route Destinations and Deep-Link Intent Resolver.
 */
object AppDestinations {
    @Serializable
    data object TargetAnalysis : NavKey
    @Serializable
    data object BallisticTable : NavKey
    @Serializable
    data object Favorites : NavKey
    @Serializable
    data object AddProfile : NavKey
    @Serializable
    data object Settings : NavKey

    /**
     * Resolves external Intent / Deep-Link URI to target destination route.
     */
    fun fromIntent(intent: Intent?): NavKey {
        val data = intent?.dataString ?: return TargetAnalysis
        return if (data.contains("ballistics")) BallisticTable else TargetAnalysis
    }
}

/**
 * Top-Level App Screen Orchestrator leveraging Jetpack Navigation 3
 * with full backstack state management, system back gesture support, and Gmail-style side menu drawer.
 */
@Composable
fun AppScreenNavigation(
    initialIntent: Intent? = null,
    targetViewModel: TargetAnalysisViewModel = koinViewModel(),
    tableViewModel: BallisticTableViewModel = koinViewModel()
) {
    val startDestination = AppDestinations.fromIntent(initialIntent)
    val backStack = remember { androidx.compose.runtime.mutableStateListOf<NavKey>(startDestination) }
    var activeEditingProfile by remember { mutableStateOf<ShootingProfile?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val currentRoute = backStack.lastOrNull() ?: startDestination

    val targetUiState by targetViewModel.uiState.collectAsStateWithLifecycle()
    val tableUiState by tableViewModel.uiState.collectAsStateWithLifecycle()
    val activeProfile by targetViewModel.activeProfile.collectAsStateWithLifecycle()

    val settingsViewModel: com.eli.testai.ui.settings.SettingsViewModel = koinViewModel()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    val successTargetState = targetUiState as? TargetAnalysisUiState.Success
    val targetImageUri = successTargetState?.targetImageUri
    val showGroupRow = successTargetState?.showGroupRow ?: false
    val showTargetGrid = successTargetState?.showTargetGrid ?: false

    val launcherHolder = rememberTargetImageLaunchers(
        onAction = targetViewModel::onAction,
        snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    )

    AppNavigationDrawer(
        drawerState = drawerState,
        currentRoute = currentRoute,
        activeProfile = activeProfile,
        targetImageUri = targetImageUri,
        showGroupRow = showGroupRow,
        showTargetGrid = showTargetGrid,
        onToggleGroupRow = { targetViewModel.onAction(TargetAnalysisUiAction.ToggleGroupRow) },
        onToggleTargetGrid = { targetViewModel.onAction(TargetAnalysisUiAction.ToggleTargetGrid) },
        onNavigateToRoute = { destinationRoute ->
            if (currentRoute != destinationRoute) {
                // Clear backstack back to start destination if it's not the current
                val idx = backStack.indexOf(AppDestinations.TargetAnalysis)
                if (idx != -1) {
                    while (backStack.size > idx + 1) {
                        backStack.removeLast()
                    }
                } else {
                    backStack.clear()
                    backStack.add(AppDestinations.TargetAnalysis)
                }
                
                if (destinationRoute != AppDestinations.TargetAnalysis) {
                    backStack.add(destinationRoute as NavKey)
                }
            }
        },
        onTakeCameraPhoto = {
            if (currentRoute != AppDestinations.TargetAnalysis) {
                backStack.add(AppDestinations.TargetAnalysis)
            }
            launcherHolder.onTakeCameraPhoto()
        },
        onPickGalleryPhoto = {
            if (currentRoute != AppDestinations.TargetAnalysis) {
                backStack.add(AppDestinations.TargetAnalysis)
            }
            launcherHolder.onPickGalleryPhoto()
        },
        onLaunchMlKitScanner = {
            if (currentRoute != AppDestinations.TargetAnalysis) {
                backStack.add(AppDestinations.TargetAnalysis)
            }
            launcherHolder.onLaunchMlKitScanner()
        },
        onClearTargetImage = {
            targetViewModel.onAction(TargetAnalysisUiAction.ClearTargetImage)
        },
        onResetCalibration = {
            targetViewModel.onAction(TargetAnalysisUiAction.ResetCalibration)
            if (currentRoute != AppDestinations.TargetAnalysis) {
                backStack.add(AppDestinations.TargetAnalysis)
            }
        }
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            NavDisplay(
                backStack = backStack,
                onBack = { backStack.removeLastOrNull() },
                transitionSpec = {
                    (slideInHorizontally { width -> width } + fadeIn()) togetherWith 
                    (slideOutHorizontally { width -> -width / 3 } + fadeOut())
                },
                popTransitionSpec = {
                    (slideInHorizontally { width -> -width / 3 } + fadeIn()) togetherWith 
                    (slideOutHorizontally { width -> width } + fadeOut())
                },
                entryProvider = entryProvider {
                    entry<AppDestinations.TargetAnalysis> {
                        TargetAnalysisScreenRoute(
                            visibleTopBarActions = (settingsState as? com.eli.testai.ui.settings.SettingsUiState.Success)?.userSettings?.visibleTopBarActions ?: emptyList(),
                            hideInlineMetricButtons = (settingsState as? com.eli.testai.ui.settings.SettingsUiState.Success)?.userSettings?.hideInlineMetricButtons ?: false,
                            onOpenDrawer = {
                                scope.launch { drawerState.open() }
                            },
                            onNavigateToFavorites = {
                                backStack.add(AppDestinations.Favorites)
                            },
                            onNavigateToAddProfile = {
                                activeEditingProfile = null
                                backStack.add(AppDestinations.AddProfile)
                            },
                            onNavigateToBallisticTable = {
                                backStack.add(AppDestinations.BallisticTable)
                            },
                            viewModel = targetViewModel
                        )
                    }
                    entry<AppDestinations.BallisticTable> {
                        BallisticTableRoute(
                            onNavigateBack = {
                                backStack.removeLastOrNull()
                            },
                            viewModel = tableViewModel
                        )
                    }
                    entry<AppDestinations.Favorites> {
                        FavoritesRoute(
                            onNavigateBack = {
                                backStack.removeLastOrNull()
                            },
                            onNavigateToAddProfile = {
                                activeEditingProfile = null
                                backStack.add(AppDestinations.AddProfile)
                            },
                            onNavigateToEditProfile = { profile ->
                                activeEditingProfile = profile
                                backStack.add(AppDestinations.AddProfile)
                            },
                            onProfileApplied = {
                                while(backStack.lastOrNull() != AppDestinations.TargetAnalysis && backStack.size > 1) {
                                    backStack.removeLastOrNull()
                                }
                            }
                        )
                    }
                    entry<AppDestinations.AddProfile> {
                        AddProfileScreen(
                            editingProfile = activeEditingProfile,
                            onNavigateBack = {
                                backStack.removeLastOrNull()
                            },
                            onProfileSaved = {
                                activeEditingProfile = null
                                backStack.removeLastOrNull()
                            }
                        )
                    }
                    entry<AppDestinations.Settings> {
                        SettingsRoute(
                            onNavigateBack = {
                                backStack.removeLastOrNull()
                            },
                            viewModel = settingsViewModel
                        )
                    }
                }
            )
        }
    }
}

