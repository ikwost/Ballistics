package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier

/**
 * Adaptive tactical split-screen scaffold providing single-handed thumb zone ergonomics.
 *
 * Smoothly animates the top [viewerContent] between 50% and 100% height, while collapsing
 * the bottom [controllerDeckContent] from 50% to 0%.
 *
 * Implements crash-safe animation guards to ensure [Modifier.weight] is never called with
 * values <= 0.0f, completely uncomposing [controllerDeckContent] when expanded.
 */
@Composable
fun TacticalSplitScreenScaffold(
    isViewerExpanded: Boolean,
    viewerContent: @Composable () -> Unit,
    controllerDeckContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val viewerWeight by animateFloatAsState(
        targetValue = if (isViewerExpanded) 1.0f else 0.50f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "viewerWeightAnimation"
    )

    Column(modifier = modifier.fillMaxSize()) {
        if (isViewerExpanded && viewerWeight >= 0.995f) {
            // Full screen viewer mode - zero weight allocation to controller
            Box(modifier = Modifier.fillMaxSize()) {
                viewerContent()
            }
        } else {
            val safeViewerWeight = viewerWeight.coerceIn(0.01f, 0.99f)
            val safeControllerWeight = (1.0f - safeViewerWeight).coerceIn(0.01f, 0.99f)

            Box(
                modifier = Modifier
                    .weight(safeViewerWeight)
                    .fillMaxWidth()
            ) {
                viewerContent()
            }

            Box(
                modifier = Modifier
                    .weight(safeControllerWeight)
                    .fillMaxWidth()
            ) {
                controllerDeckContent()
            }
        }
    }
}
