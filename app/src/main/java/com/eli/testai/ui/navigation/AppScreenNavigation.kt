package com.eli.testai.ui.navigation

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.eli.testai.core.designsystem.ui.components.BallisticSnackbarHost
import com.eli.testai.core.designsystem.ui.theme.BallisticMotion
import com.eli.testai.core.ui.AppSnackbarManager
import com.eli.testai.core.ui.ObserveUserMessages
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
import org.koin.compose.koinInject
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
    data class AddProfile(val profileId: String? = null) : NavKey
    @Serializable
    data object Settings : NavKey

    fun fromIntent(intent: Intent?): NavKey {
        val data = intent?.dataString ?: return TargetAnalysis
        return if (data.contains("ballistics")) {
            BallisticTable
        } else {
            TargetAnalysis
        }
    }
}

/**
 * Top-Level App Screen Orchestrator leveraging Jetpack Navigation 3
 * with full backstack state management, system back gesture support, and Gmail-style side menu drawer.
 */
@Composable
fun AppScreenNavigation(
    modifier: Modifier = Modifier,
    startDestination: NavKey = AppDestinations.TargetAnalysis,
    targetViewModel: TargetAnalysisViewModel = koinViewModel(),
    tableViewModel: BallisticTableViewModel = koinViewModel(),
    appSnackbarManager: AppSnackbarManager = koinInject()
) {
    val backStack = rememberNavBackStack(startDestination)

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val currentRoute = backStack.lastOrNull() ?: startDestination

    val targetUiState by targetViewModel.uiState.collectAsStateWithLifecycle()
    val activeProfile by targetViewModel.activeProfile.collectAsStateWithLifecycle()

    val globalMessages by appSnackbarManager.messages.collectAsStateWithLifecycle()
    val globalSnackbarHostState = remember { SnackbarHostState() }

    ObserveUserMessages(
        messages = globalMessages,
        snackbarHostState = globalSnackbarHostState,
        onMessageConsumed = appSnackbarManager::onMessageConsumed
    )

    var isDrawerNavigation by remember { mutableStateOf(false) }

    val successTargetState = targetUiState as? TargetAnalysisUiState.Success
    val targetImageUri = successTargetState?.targetImageUri
    val showGroupRow = successTargetState?.showGroupRow ?: false
    val showTargetGrid = successTargetState?.showTargetGrid ?: false

    val launcherHolder = rememberTargetImageLaunchers(
        onAction = targetViewModel::onAction,
        appSnackbarManager = appSnackbarManager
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
                isDrawerNavigation = true
                // Clear backstack back to start destination if it's not the current
                val idx = backStack.indexOf(AppDestinations.TargetAnalysis)
                if (idx != -1) {
                    while (backStack.size > idx + 1) {
                        backStack.removeAt(backStack.lastIndex)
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
            isDrawerNavigation = false
            if (currentRoute != AppDestinations.TargetAnalysis) {
                backStack.add(AppDestinations.TargetAnalysis)
            }
            launcherHolder.onTakeCameraPhoto()
        },
        onPickGalleryPhoto = {
            isDrawerNavigation = false
            if (currentRoute != AppDestinations.TargetAnalysis) {
                backStack.add(AppDestinations.TargetAnalysis)
            }
            launcherHolder.onPickGalleryPhoto()
        },
        onLaunchMlKitScanner = {
            isDrawerNavigation = false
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
                isDrawerNavigation = false
                backStack.add(AppDestinations.TargetAnalysis)
            }
        }
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            NavDisplay(
                backStack = backStack,
                onBack = {
                    isDrawerNavigation = false
                    backStack.removeLastOrNull()
                },
                transitionSpec = {
                    if (isDrawerNavigation) {
                        BallisticMotion.drawerCurtainReveal(isRtl = isRtl)
                    } else {
                        BallisticMotion.slideForward()
                    }
                },
                popTransitionSpec = {
                    if (isDrawerNavigation) {
                        BallisticMotion.drawerCurtainReveal(isRtl = isRtl)
                    } else {
                        BallisticMotion.slideBack()
                    }
                },
                predictivePopTransitionSpec = { BallisticMotion.slideBack() },
                entryProvider = entryProvider {
                    entry<AppDestinations.TargetAnalysis> {
                        TargetAnalysisScreenRoute(
                            onOpenDrawer = {
                                scope.launch { drawerState.open() }
                            },
                            onNavigateToFavorites = {
                                isDrawerNavigation = false
                                backStack.add(AppDestinations.Favorites)
                            },
                            onNavigateToAddProfile = {
                                isDrawerNavigation = false
                                backStack.add(AppDestinations.AddProfile())
                            },
                            onNavigateToBallisticTable = {
                                isDrawerNavigation = false
                                backStack.add(AppDestinations.BallisticTable)
                            },
                            viewModel = targetViewModel
                        )
                    }
                    entry<AppDestinations.BallisticTable> {
                        BallisticTableRoute(
                            onNavigateBack = {
                                isDrawerNavigation = false
                                backStack.removeLastOrNull()
                            },
                            viewModel = tableViewModel
                        )
                    }
                    entry<AppDestinations.Favorites> {
                        FavoritesRoute(
                            onNavigateBack = {
                                isDrawerNavigation = false
                                backStack.removeLastOrNull()
                            },
                            onNavigateToAddProfile = {
                                isDrawerNavigation = false
                                backStack.add(AppDestinations.AddProfile())
                            },
                            onNavigateToEditProfile = { profile ->
                                isDrawerNavigation = false
                                backStack.add(AppDestinations.AddProfile(profileId = profile.id))
                            },
                            onProfileApplied = {
                                isDrawerNavigation = false
                                while (backStack.lastOrNull() != AppDestinations.TargetAnalysis && backStack.size > 1) {
                                    backStack.removeLastOrNull()
                                }
                            }
                        )
                    }
                    entry<AppDestinations.AddProfile>(
                        metadata = metadata {
                            put(NavDisplay.TransitionKey) {
                                BallisticMotion.slideUpOverlay()
                            }
                            put(NavDisplay.PopTransitionKey) {
                                BallisticMotion.slideDownOverlay()
                            }
                            put(NavDisplay.PredictivePopTransitionKey) {
                                BallisticMotion.slideDownOverlay()
                            }
                        }
                    ) { navKey ->
                        AddProfileScreen(
                            profileId = navKey.profileId,
                            onNavigateBack = {
                                isDrawerNavigation = false
                                backStack.removeLastOrNull()
                            },
                            onProfileSaved = {
                                isDrawerNavigation = false
                                backStack.removeLastOrNull()
                            }
                        )
                    }
                    entry<AppDestinations.Settings> {
                        SettingsRoute(
                            onNavigateBack = {
                                isDrawerNavigation = false
                                backStack.removeLastOrNull()
                            }
                        )
                    }
                }
            )
        }
        BallisticSnackbarHost(
            hostState = globalSnackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
}


