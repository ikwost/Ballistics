package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange

/**
 * Chained pointer input modifier that enables multi-touch pinch-to-zoom, conditional
 * single-finger pan when zoomed, and double-tap-to-reset without starving parent scroll.
 */
fun Modifier.reticlePinchPanAndReset(
    onResetZoom: () -> Unit,
    onTransform: (zoomChange: Float, panChange: Offset) -> Unit,
    isPanEnabled: () -> Boolean = { false }
): Modifier = this
    .pointerInput(Unit) {
        detectTapGestures(
            onDoubleTap = { onResetZoom() }
        )
    }
    .pointerInput(Unit) {
        awaitEachGesture {
            var accumulatedDrag = 0f
            var isSingleFingerPanActive = false
            do {
                val event = awaitPointerEvent()
                val canceled = event.changes.any { it.isConsumed }
                if (!canceled && event.changes.size >= 2) {
                    isSingleFingerPanActive = false
                    val zoomChange = event.calculateZoom()
                    val panChange = event.calculatePan()
                    onTransform(zoomChange, panChange)
                    event.changes.forEach { it.consume() }
                } else if (!canceled && event.changes.size == 1 && isPanEnabled()) {
                    val change = event.changes[0]
                    if (change.pressed) {
                        val delta = change.positionChange()
                        if (!isSingleFingerPanActive) {
                            accumulatedDrag += delta.getDistance()
                            if (accumulatedDrag > viewConfiguration.touchSlop) {
                                isSingleFingerPanActive = true
                            }
                        }
                        if (isSingleFingerPanActive && delta != Offset.Zero) {
                            onTransform(1f, delta)
                            change.consume()
                        }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
