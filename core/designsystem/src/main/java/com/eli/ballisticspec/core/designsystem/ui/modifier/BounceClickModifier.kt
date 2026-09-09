package com.eli.ballisticspec.core.designsystem.ui.modifier

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion

/**
 * Universal Telegram-style bouncy tactile touch modifier.
 *
 * Automatically tracks press state via [interactionSource] with zero gesture-detection latency,
 * depresses the composable scale slightly on press, and springs back with a lively overshoot on release.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.94f,
    enabled: Boolean = true,
    performHaptics: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    if (!enabled) return@composed this

    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1.0f,
        animationSpec = BallisticMotion.telegramBouncySpring(),
        label = "bounceScale"
    )

    LaunchedEffect(isPressed) {
        if (isPressed && performHaptics) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val baseModifier = this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }

    if (onClick != null) {
        baseModifier.clickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
    } else {
        baseModifier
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
