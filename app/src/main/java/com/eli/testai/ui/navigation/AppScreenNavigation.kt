package com.eli.testai.ui.navigation

import android.content.Intent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.ui.ballistics.BallisticTableExporter
import com.eli.testai.ui.ballistics.BallisticTableRoute
import com.eli.testai.ui.ballistics.BallisticTableViewModel
import com.eli.testai.ui.components.navigation.AppNavigationDrawer
import com.eli.testai.ui.favorites.AddProfileScreen
import com.eli.testai.ui.favorites.FavoritesRoute
import com.eli.testai.ui.settings.SettingsRoute
import com.eli.testai.ui.target.TargetAnalysisRoute
import com.eli.testai.ui.target.TargetAnalysisUiAction
import com.eli.testai.ui.target.TargetAnalysisUiState
import com.eli.testai.ui.target.TargetAnalysisViewModel
import com.eli.testai.ui.target.util.rememberTargetImageLaunchers
import kotlinx.coroutines.launch

/**
 * App Navigation Route Destinations and Deep-Link Intent Resolver.
 */
object AppDestinations {
    const val TARGET_ANALYSIS = "target_analysis"
    const val BALLISTIC_TABLE = "ballistic_table"
    const val FAVORITES = "favorites"
    const val ADD_PROFILE = "add_profile"
    const val SETTINGS = "settings"

    /**
     * Resolves external Intent / Deep-Link URI to target destination route.
     */
    fun fromIntent(intent: Intent?): String {
        val data = intent?.dataString ?: return TARGET_ANALYSIS
        return if (data.contains("ballistics")) BALLISTIC_TABLE else TARGET_ANALYSIS
    }
}

/**
 * Top-Level App Screen Orchestrator leveraging Jetpack Compose Navigation (NavHost)
 * with full backstack state management, system back gesture support, and Gmail-style side menu drawer.
 */
@Composable
fun AppScreenNavigation(
    initialIntent: Intent? = null,
    targetViewModel: TargetAnalysisViewModel = hiltViewModel(),
    tableViewModel: BallisticTableViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val startDestination = AppDestinations.fromIntent(initialIntent)
    var activeEditingProfile by remember { mutableStateOf<ShootingProfile?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: startDestination

    val targetUiState by targetViewModel.uiState.collectAsStateWithLifecycle()
    val tableUiState by tableViewModel.uiState.collectAsStateWithLifecycle()
    val activeProfile by targetViewModel.activeProfile.collectAsStateWithLifecycle()

    val settingsViewModel: com.eli.testai.ui.settings.SettingsViewModel = hiltViewModel()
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
                navController.navigate(destinationRoute) {
                    popUpTo(AppDestinations.TARGET_ANALYSIS) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
        onTakeCameraPhoto = {
            if (currentRoute != AppDestinations.TARGET_ANALYSIS) {
                navController.navigate(AppDestinations.TARGET_ANALYSIS) { launchSingleTop = true }
            }
            launcherHolder.onTakeCameraPhoto()
        },
        onPickGalleryPhoto = {
            if (currentRoute != AppDestinations.TARGET_ANALYSIS) {
                navController.navigate(AppDestinations.TARGET_ANALYSIS) { launchSingleTop = true }
            }
            launcherHolder.onPickGalleryPhoto()
        },
        onLaunchMlKitScanner = {
            if (currentRoute != AppDestinations.TARGET_ANALYSIS) {
                navController.navigate(AppDestinations.TARGET_ANALYSIS) { launchSingleTop = true }
            }
            launcherHolder.onLaunchMlKitScanner()
        },
        onClearTargetImage = {
            targetViewModel.onAction(TargetAnalysisUiAction.ClearTargetImage)
        },
        onShareTable = {
            val successTableState = tableUiState as? com.eli.testai.ui.ballistics.BallisticTableUiState.Success
            if (successTableState != null) {
                BallisticTableExporter.shareTableAsImage(context, successTableState)
            } else {
                navController.navigate(AppDestinations.BALLISTIC_TABLE) { launchSingleTop = true }
            }
        },
        onResetCalibration = {
            targetViewModel.onAction(TargetAnalysisUiAction.ResetCalibration)
            if (currentRoute != AppDestinations.TARGET_ANALYSIS) {
                navController.navigate(AppDestinations.TARGET_ANALYSIS) { launchSingleTop = true }
            }
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { slideInHorizontally { width -> width } + fadeIn() },
            exitTransition = { slideOutHorizontally { width -> -width / 3 } + fadeOut() },
            popEnterTransition = { slideInHorizontally { width -> -width / 3 } + fadeIn() },
            popExitTransition = { slideOutHorizontally { width -> width } + fadeOut() }
        ) {
            composable(AppDestinations.TARGET_ANALYSIS) {
                TargetAnalysisRoute(
                    visibleTopBarActions = settingsState.userSettings.visibleTopBarActions,
                    hideInlineMetricButtons = settingsState.userSettings.hideInlineMetricButtons,
                    onOpenDrawer = {
                        scope.launch { drawerState.open() }
                    },
                    onNavigateToFavorites = {
                        navController.navigate(AppDestinations.FAVORITES) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToAddProfile = {
                        activeEditingProfile = null
                        navController.navigate(AppDestinations.ADD_PROFILE) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToBallisticTable = {
                        navController.navigate(AppDestinations.BALLISTIC_TABLE) {
                            launchSingleTop = true
                        }
                    },
                    viewModel = targetViewModel
                )
            }
            composable(AppDestinations.BALLISTIC_TABLE) {
                BallisticTableRoute(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onOpenDrawer = {
                        scope.launch { drawerState.open() }
                    },
                    viewModel = tableViewModel
                )
            }
            composable(AppDestinations.FAVORITES) {
                FavoritesRoute(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onOpenDrawer = {
                        scope.launch { drawerState.open() }
                    },
                    onNavigateToAddProfile = {
                        activeEditingProfile = null
                        navController.navigate(AppDestinations.ADD_PROFILE)
                    },
                    onNavigateToEditProfile = { profile ->
                        activeEditingProfile = profile
                        navController.navigate(AppDestinations.ADD_PROFILE)
                    },
                    onProfileApplied = {
                        navController.popBackStack(AppDestinations.TARGET_ANALYSIS, inclusive = false)
                    }
                )
            }
            composable(AppDestinations.ADD_PROFILE) {
                AddProfileScreen(
                    editingProfile = activeEditingProfile,
                    onNavigateBack = {
                        val previousRoute = navController.previousBackStackEntry?.destination?.route
                        if (previousRoute == AppDestinations.FAVORITES) {
                            navController.popBackStack()
                        } else {
                            navController.popBackStack(AppDestinations.TARGET_ANALYSIS, inclusive = false)
                        }
                    },
                    onProfileSaved = {
                        activeEditingProfile = null
                        navController.popBackStack()
                    }
                )
            }
            composable(AppDestinations.SETTINGS) {
                SettingsRoute(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    viewModel = settingsViewModel
                )
            }
        }
    }
}
