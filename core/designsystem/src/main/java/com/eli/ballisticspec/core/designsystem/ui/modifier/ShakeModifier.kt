package com.eli.ballisticspec.core.designsystem.ui.modifier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.KeyframesSpec
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Telegram-style elastic horizontal shake animation triggered on validation errors.
 */
fun Modifier.shakeOnError(
    trigger: Any?,
    shakeOffsetPx: Float = 24f
): Modifier = composed {
    val offsetX = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(trigger) {
        if (trigger != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            offsetX.snapTo(0f)
            val shakeSpec: KeyframesSpec<Float> = keyframes {
                durationMillis = 400
                0f at 0
                -shakeOffsetPx at 50
                shakeOffsetPx * 0.8f at 100
                -shakeOffsetPx * 0.6f at 150
                shakeOffsetPx * 0.4f at 200
                -shakeOffsetPx * 0.2f at 250
                shakeOffsetPx * 0.1f at 300
                0f at 400
            }
            offsetX.animateTo(0f, animationSpec = shakeSpec)
        }
    }

    this.graphicsLayer {
        translationX = offsetX.value
    }
}
