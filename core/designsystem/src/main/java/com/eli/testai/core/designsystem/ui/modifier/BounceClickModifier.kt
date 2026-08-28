package com.eli.testai.core.designsystem.ui.modifier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.eli.testai.core.designsystem.ui.theme.BallisticMotion
import kotlinx.coroutines.launch

/**
 * Universal Telegram-style bouncy tactile touch modifier.
 *
 * Depresses the composable scale slightly (e.g. [pressedScale]) on press with phase-deferred
 * graphicsLayer rendering, and produces a lively spring overshoot bounce on release.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
    performHaptics: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    if (!enabled) return@composed this

    val scale = remember { Animatable(1.0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(enabled, pressedScale) {
            detectTapGestures(
                onPress = {
                    if (performHaptics) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    scope.launch {
                        scale.animateTo(
                            targetValue = pressedScale,
                            animationSpec = BallisticMotion.telegramBouncySpring()
                        )
                    }
                    val released = tryAwaitRelease()
                    scope.launch {
                        scale.animateTo(
                            targetValue = 1.0f,
                            animationSpec = BallisticMotion.telegramBouncySpring()
                        )
                    }
                    if (released && onClick != null) {
                        onClick()
                    }
                }
            )
        }
}

/**
 * Ambient pulse beacon animation for active badges, active reticle pointers, or live indicators.
 */
fun Modifier.pulseBeacon(
    isPulsing: Boolean = true,
    minScale: Float = 0.94f,
    maxScale: Float = 1.06f,
    durationMillis: Int = 1200
): Modifier = composed {
    if (!isPulsing) return@composed this

    val pulseScale = remember { Animatable(minScale) }

    LaunchedEffect(isPulsing) {
        pulseScale.animateTo(
            targetValue = maxScale,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
    }

    this.graphicsLayer {
        scaleX = pulseScale.value
        scaleY = pulseScale.value
    }
}
