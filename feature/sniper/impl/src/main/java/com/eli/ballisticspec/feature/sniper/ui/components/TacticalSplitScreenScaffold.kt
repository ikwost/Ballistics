package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Adaptive tactical split-screen scaffold providing single-handed thumb zone ergonomics.
 *
 * Allocates all available dynamic viewport space ([Modifier.weight]) to the top [viewerContent]
 * so the reticle and turret views are never clipped or forced to scroll, while docking the bottom
 * [controllerDeckContent] at its natural wrapped height and uncomposing it when expanded.
 */
@Composable
fun TacticalSplitScreenScaffold(
    isViewerExpanded: Boolean,
    viewerContent: @Composable () -> Unit,
    controllerDeckContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            viewerContent()
        }

        AnimatedVisibility(
            visible = !isViewerExpanded,
            enter = fadeIn(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + expandVertically(
                expandFrom = Alignment.Bottom,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            ) + shrinkVertically(
                shrinkTowards = Alignment.Bottom,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
            ) {
                controllerDeckContent()
            }
        }
    }
}
