package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Keeps a bounded viewer independent of deck scrolling. In constrained windows the entire
 * cockpit scrolls around a bounded viewer, so neither weighted region can consume zero height.
 */
@Composable
fun TacticalSplitScreenScaffold(
    isViewerExpanded: Boolean,
    viewerContent: @Composable () -> Unit,
    controllerDeckContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    isConstrained: Boolean = false,
    stickyDopeContent: (@Composable () -> Unit)? = null,
    forceScrollViewer: Boolean = false
) {
    val scrollState = androidx.compose.foundation.rememberScrollState()
    if ((isConstrained && !isViewerExpanded) || (isViewerExpanded && forceScrollViewer)) {
        val showSticky = !isViewerExpanded && scrollState.value > 100 && stickyDopeContent != null
        Box(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.fillMaxWidth()) { viewerContent() }
                if (!isViewerExpanded) controllerDeckContent()
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showSticky,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.slideInVertically(),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.slideOutVertically(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                stickyDopeContent?.invoke()
            }
        }
    } else {
        Column(modifier = modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth()) { viewerContent() }
            if (!isViewerExpanded) controllerDeckContent()
        }
    }
}
