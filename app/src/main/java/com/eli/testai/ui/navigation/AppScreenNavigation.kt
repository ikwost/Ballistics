package com.eli.testai.ui.navigation

import android.content.Intent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.eli.testai.data.entity.TargetAnalysisEntity
import com.eli.testai.ui.ballistics.BallisticTableRoute
import com.eli.testai.ui.favorites.AddProfileScreen
import com.eli.testai.ui.favorites.FavoritesRoute
import com.eli.testai.ui.target.TargetAnalysisRoute

/**
 * App Navigation Route Destinations and Deep-Link Intent Resolver.
 */
object AppDestinations {
    const val TARGET_ANALYSIS = "target_analysis"
    const val BALLISTIC_TABLE = "ballistic_table"
    const val FAVORITES = "favorites"
    const val ADD_PROFILE = "add_profile"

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
 * with full backstack state management, system back gesture support, and Material 3 horizontal slide motion.
 */
@Composable
fun AppScreenNavigation(
    initialIntent: Intent? = null
) {
    val navController = rememberNavController()
    val startDestination = AppDestinations.fromIntent(initialIntent)
    var activeEditingProfile by remember { mutableStateOf<TargetAnalysisEntity?>(null) }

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
                }
            )
        }
        composable(AppDestinations.BALLISTIC_TABLE) {
            BallisticTableRoute(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable(AppDestinations.FAVORITES) {
            FavoritesRoute(
                onNavigateBack = {
                    navController.popBackStack()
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
    }
}
