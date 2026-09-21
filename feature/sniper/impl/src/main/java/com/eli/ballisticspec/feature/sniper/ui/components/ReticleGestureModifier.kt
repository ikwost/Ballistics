package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Chained pointer input modifier that enables multi-touch pinch-to-zoom and pan
 * while preserving single and double-tap gestures without pointer event collisions.
 */
fun Modifier.reticlePinchPanAndReset(
    onResetZoom: () -> Unit,
    onTransform: (zoomChange: Float, panChange: Offset) -> Unit
): Modifier = this
    .pointerInput(Unit) {
        detectTapGestures(
            onDoubleTap = { onResetZoom() }
        )
    }
    .pointerInput(Unit) {
        awaitEachGesture {
            do {
                val event = awaitPointerEvent()
                val canceled = event.changes.any { it.isConsumed }
                if (!canceled && event.changes.size >= 2) {
                    val zoomChange = event.calculateZoom()
                    val panChange = event.calculatePan()
                    onTransform(zoomChange, panChange)
                    event.changes.forEach { it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }
