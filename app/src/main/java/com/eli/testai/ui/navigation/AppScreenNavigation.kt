package com.eli.testai.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.eli.testai.ui.ballistics.BallisticTableRoute
import com.eli.testai.ui.target.TargetAnalysisRoute

enum class Screen {
    TARGET_ANALYSIS,
    BALLISTIC_TABLE
}

/**
 * Top-Level App Screen Orchestrator managing navigation between Target Analysis and Ballistic Trajectory Table.
 */
@Composable
fun AppScreenNavigation() {
    var currentScreen by remember { mutableStateOf(Screen.TARGET_ANALYSIS) }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "AppScreenTransition"
    ) { screen ->
        when (screen) {
            Screen.TARGET_ANALYSIS -> {
                TargetAnalysisRoute(
                    onNavigateToBallisticTable = {
                        currentScreen = Screen.BALLISTIC_TABLE
                    }
                )
            }
            Screen.BALLISTIC_TABLE -> {
                BallisticTableRoute(
                    onNavigateBack = {
                        currentScreen = Screen.TARGET_ANALYSIS
                    }
                )
            }
        }
    }
}
