package com.eli.ballisticspec.ui.navigation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import com.eli.ballisticspec.core.navigation.AppDestination

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.eli.ballisticspec.core.designsystem.ui.components.BallisticSnackbarHost
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticNightVisionColorScheme
import com.eli.ballisticspec.core.model.AppStartScreen
import com.eli.ballisticspec.core.model.TargetEntry
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.core.ui.ObserveUserMessages
import com.eli.ballisticspec.feature.hitfactor.ui.HitFactorScreen
import com.eli.ballisticspec.feature.sniper.ui.SniperHudRoute
import com.eli.ballisticspec.shottimer.ui.ShotTimerRoute
import com.eli.ballisticspec.shottimer.ui.history.ShotTimerHistoryRoute
import com.eli.ballisticspec.ui.ballistics.BallisticTableRoute
import com.eli.ballisticspec.ui.ballistics.BallisticTableViewModel
import com.eli.ballisticspec.ui.components.navigation.AppNavigationDrawer
import com.eli.ballisticspec.ui.favorites.AddProfileScreen
import com.eli.ballisticspec.ui.favorites.FavoritesRoute
import com.eli.ballisticspec.ui.settings.SettingsRoute
import com.eli.ballisticspec.ui.target.TargetAnalysisUiAction
import com.eli.ballisticspec.ui.target.TargetAnalysisUiState
import com.eli.ballisticspec.ui.target.TargetAnalysisViewModel
import com.eli.ballisticspec.ui.target.util.rememberTargetImageLaunchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import com.eli.ballisticspec.ui.target.TargetAnalysisRoute as TargetAnalysisScreenRoute

/**
 * App Navigation Route Destinations and Deep-Link Intent Resolver.
 */
object AppDestinations {
    @Serializable
    data object TargetAnalysis : NavKey, AppDestination
    @Serializable
    data object BallisticTable : NavKey, AppDestination
    @Serializable
    data object Favorites : NavKey, AppDestination
    @Serializable
    data class AddProfile(val profileId: String? = null) : NavKey, AppDestination
    @Serializable
    data object Settings : NavKey, AppDestination
    @Serializable
    data object ShotTimer : NavKey, AppDestination
    @Serializable
    data object ShotTimerHistory : NavKey, AppDestination
    @Serializable
    data class HitFactor(
        val initialTimeSeconds: Double = 0.0,
        val initialShotsCount: Int = 0,
        val sessionId: String? = null
    ) : NavKey, AppDestination
    @Serializable
    data object SniperMode : NavKey, AppDestination
    @Serializable
    data object MatchManagement : NavKey, AppDestination

    fun fromIntent(intent: Intent?, fallback: NavKey = TargetAnalysis): NavKey {
        return fromIntentOrNull(intent) ?: fallback
    }

    fun fromIntentOrNull(intent: Intent?): NavKey? {
        val data = intent?.dataString ?: return null
        return when (data) {
            "app://ballistics", "app://ballistics/" -> BallisticTable
            "app://hitfactor", "app://hitfactor/", "app://scoring", "app://scoring/" -> HitFactor()
            "app://shottimer", "app://shottimer/", "app://timer", "app://timer/" -> ShotTimer
            "app://sniper", "app://sniper/" -> SniperMode
            "app://matches", "app://matches/", "app://match", "app://match/" -> MatchManagement
            "app://favorites", "app://favorites/", "app://profiles", "app://profiles/" -> Favorites
            "app://settings", "app://settings/" -> Settings
            "app://target", "app://target/" -> TargetAnalysis
            else -> null
        }
    }
}

@Composable
fun <T : Any> rememberViewModelStoreNavEntryDecorator(
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current) {
        "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
    }
): NavEntryDecorator<T> = remember(viewModelStoreOwner) {
    NavEntryDecorator { entry ->
        CompositionLocalProvider(LocalViewModelStoreOwner provides viewModelStoreOwner) {
            entry.Content()
        }
    }
}

fun AppStartScreen.toNavKey(): NavKey = when (this) {
    AppStartScreen.TARGET_ANALYSIS -> AppDestinations.TargetAnalysis
    AppStartScreen.BALLISTIC_TABLE -> AppDestinations.BallisticTable
    AppStartScreen.SHOT_TIMER -> AppDestinations.ShotTimer
    AppStartScreen.HIT_FACTOR -> AppDestinations.HitFactor()
    AppStartScreen.SNIPER_MODE -> AppDestinations.SniperMode
    AppStartScreen.MATCH_MANAGEMENT -> AppDestinations.MatchManagement
    AppStartScreen.FAVORITES -> AppDestinations.Favorites
}

/**
 * Top-Level App Screen Orchestrator leveraging Jetpack Navigation 3
 * with full backstack state management, system back gesture support, and Gmail-style side menu drawer.
 */
@Composable
fun AppScreenNavigation(
    modifier: Modifier = Modifier,
    startDestination: NavKey = AppDestinations.TargetAnalysis,
    rootDestination: NavKey = AppDestinations.TargetAnalysis,
    deepLinkEvents: Flow<NavKey>? = null,
    targetViewModel: TargetAnalysisViewModel = koinViewModel(),
    tableViewModel: BallisticTableViewModel? = null,
    appSnackbarManager: AppSnackbarManager = koinInject()
) {
    val backStack = rememberNavBackStack(startDestination)

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val currentRoute = backStack.lastOrNull() ?: startDestination
    val popBack: () -> Unit = {
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        }
    }
    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }

    if (deepLinkEvents != null) {
        androidx.compose.runtime.LaunchedEffect(deepLinkEvents) {
            deepLinkEvents.collect { dest ->
                val current = backStack.lastOrNull() ?: startDestination
                if (current != dest) {
                    navigateTopLevel(backStack, dest, rootDestination)
                }
            }
        }
    }

    val targetUiState by targetViewModel.uiState.collectAsStateWithLifecycle()
    val activeProfile by targetViewModel.activeProfile.collectAsStateWithLifecycle()

    val globalMessages by appSnackbarManager.messages.collectAsStateWithLifecycle()
    val globalSnackbarHostState = remember { SnackbarHostState() }

    ObserveUserMessages(
        messages = globalMessages,
        snackbarHostState = globalSnackbarHostState,
        onMessageConsumed = appSnackbarManager::onMessageConsumed
    )

    val successTargetState = targetUiState as? TargetAnalysisUiState.Success
    val targetImageUri = successTargetState?.targetImageUri
    val showGroupRow = successTargetState?.showGroupRow ?: false
    val showTargetGrid = successTargetState?.showTargetGrid ?: false

    val launcherHolder = rememberTargetImageLaunchers(
        onAction = targetViewModel::onAction,
        appSnackbarManager = appSnackbarManager
    )

    var isSniperNightVisionActive by remember { mutableStateOf(false) }
    var pendingMatchStageTargets by remember { mutableStateOf<List<TargetEntry>?>(null) }
    var pendingMatchStageRequestId by remember { mutableLongStateOf(0L) }
    val appColorScheme = if (currentRoute == AppDestinations.SniperMode && isSniperNightVisionActive) {
        BallisticNightVisionColorScheme
    } else {
        MaterialTheme.colorScheme
    }

    MaterialTheme(colorScheme = appColorScheme) {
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
            navigateDrawerRoute(backStack, currentRoute, destinationRoute as NavKey, rootDestination)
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
        Box(modifier = modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                NavDisplay(
                    backStack = backStack,
                    onBack = popBack,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator()
                    ),
                    transitionSpec = { BallisticMotion.slideForward() },
                    popTransitionSpec = { BallisticMotion.slideBack() },
                    predictivePopTransitionSpec = { BallisticMotion.slideBack() },
                    entryProvider = entryProvider {
                        entry<AppDestinations.TargetAnalysis> {
                            TargetAnalysisScreenRoute(
                                onOpenDrawer = openDrawer,
                                onNavigateToFavorites = {
                                    backStack.add(AppDestinations.Favorites)
                                },
                                onNavigateToAddProfile = {
                                    backStack.add(AppDestinations.AddProfile())
                                },
                                onNavigateToBallisticTable = {
                                    backStack.add(AppDestinations.BallisticTable)
                                },
                                onNavigateToShotTimer = {
                                    backStack.add(AppDestinations.ShotTimer)
                                },
                                viewModel = targetViewModel
                            )
                        }
                        entry<AppDestinations.BallisticTable> {
                            val resolvedTableViewModel = tableViewModel ?: koinViewModel()
                            BallisticTableRoute(
                                onNavigateBack = if (backStack.size > 1) popBack else null,
                                onNavigateToSniperMode = {
                                    backStack.add(AppDestinations.SniperMode)
                                },
                                onOpenDrawer = if (backStack.size <= 1) openDrawer else null,
                                viewModel = resolvedTableViewModel
                            )
                        }
                        entry<AppDestinations.Favorites> {
                            FavoritesRoute(
                                onNavigateBack = if (backStack.size > 1) popBack else null,
                                onNavigateToAddProfile = {
                                    backStack.add(AppDestinations.AddProfile())
                                },
                                onNavigateToEditProfile = { profile ->
                                    backStack.add(AppDestinations.AddProfile(profileId = profile.id))
                                },
                                onProfileApplied = { popBack() },
                                onOpenDrawer = if (backStack.size <= 1) openDrawer else null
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
                                onNavigateBack = popBack,
                                onProfileSaved = popBack
                            )
                        }
                        entry<AppDestinations.Settings> {
                            SettingsRoute(
                                onNavigateBack = popBack
                            )
                        }
                        entry<AppDestinations.ShotTimer> {
                            ShotTimerRoute(
                                onNavigateBack = if (backStack.size > 1) popBack else null,
                                onNavigateToHistory = {
                                    backStack.add(AppDestinations.ShotTimerHistory)
                                },
                                onNavigateToFavorites = {
                                    backStack.add(AppDestinations.Favorites)
                                },
                                onNavigateToHitFactor = { initialTime, initialShots, sessionId ->
                                    backStack.add(
                                        AppDestinations.HitFactor(
                                            initialTimeSeconds = initialTime,
                                            initialShotsCount = initialShots,
                                            sessionId = sessionId
                                        )
                                    )
                                },
                                onOpenDrawer = if (backStack.size <= 1) openDrawer else null
                            )
                        }

                        entry<AppDestinations.ShotTimerHistory> {
                            ShotTimerHistoryRoute(
                                onNavigateBack = popBack,
                                onNavigateToHitFactor = { initialTime, initialShots, sessionId ->
                                    backStack.add(
                                        AppDestinations.HitFactor(
                                            initialTimeSeconds = initialTime,
                                            initialShotsCount = initialShots,
                                            sessionId = sessionId
                                        )
                                    )
                                }
                            )
                        }

                        entry<AppDestinations.HitFactor> { navKey ->
                            HitFactorScreen(
                                initialTimeSeconds = navKey.initialTimeSeconds,
                                initialShotsCount = navKey.initialShotsCount,
                                sessionId = navKey.sessionId,
                                onNavigateBack = if (backStack.size > 1) popBack else null,
                                onOpenDrawer = if (backStack.size <= 1) openDrawer else null
                            )
                        }

                        entry<AppDestinations.SniperMode> {
                            SniperHudRoute(
                                onNavigateBack = if (backStack.size > 1) popBack else null,
                                onOpenDrawer = if (backStack.size <= 1) openDrawer else null,
                                isDrawerOpen = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open,
                                onNightVisionChanged = { isSniperNightVisionActive = it },
                                pendingStageTargets = pendingMatchStageTargets,
                                pendingStageRequestId = pendingMatchStageRequestId,
                                onPendingStageTargetsConsumed = { consumedId ->
                                    if (pendingMatchStageRequestId == consumedId) {
                                        pendingMatchStageTargets = null
                                    }
                                }
                            )
                        }

                        entry<AppDestinations.MatchManagement> {
                            com.eli.ballisticspec.feature.sniper.ui.match.MatchManagementScreen(
                                onNavigateBack = if (backStack.size > 1) popBack else null,
                                onLoadStageIntoSniperHud = { stageEntries ->
                                    pendingMatchStageTargets = stageEntries
                                    pendingMatchStageRequestId += 1L
                                    navigateMatchToSniperHud(backStack)
                                },
                                onOpenDrawer = if (backStack.size <= 1) openDrawer else null
                            )
                        }

                    }
                )
            }
        BallisticSnackbarHost(
            hostState = globalSnackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(
                    if (currentRoute == AppDestinations.SniperMode) {
                        Modifier.padding(bottom = 80.dp)
                    } else {
                        Modifier
                    }
                )
        )
    }
}
    }
}

internal fun navigateDrawerRoute(
    backStack: MutableList<NavKey>,
    currentRoute: NavKey,
    destinationRoute: NavKey,
    rootDestination: NavKey = AppDestinations.TargetAnalysis
) {
    if (currentRoute != destinationRoute) {
        if (destinationRoute == AppDestinations.Favorites && currentRoute != rootDestination) {
            backStack.add(AppDestinations.Favorites)
        } else {
            navigateTopLevel(backStack, destinationRoute, rootDestination)
        }
    }
}

internal fun navigateMatchToSniperHud(backStack: MutableList<NavKey>) {
    val sniperIdx = backStack.indexOf(AppDestinations.SniperMode)
    if (sniperIdx != -1) {
        while (backStack.size > sniperIdx + 1) {
            backStack.removeLastOrNull()
        }
    } else {
        backStack.add(AppDestinations.SniperMode)
    }
}

private fun navigateTopLevel(
    backStack: MutableList<NavKey>,
    destinationRoute: NavKey,
    rootDestination: NavKey = AppDestinations.TargetAnalysis
) {
    val idx = backStack.indexOf(rootDestination)
    if (idx != -1) {
        while (backStack.size > idx + 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    } else {
        backStack.clear()
        backStack.add(rootDestination)
    }
    if (destinationRoute != rootDestination) {
        backStack.add(destinationRoute)
    }
}


