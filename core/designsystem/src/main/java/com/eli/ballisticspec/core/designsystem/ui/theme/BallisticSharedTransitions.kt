package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

internal fun createSlideForwardTelegram(): ContentTransform {
    val transform = (
        slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = BallisticMotion.navFadeEffectsSpring()
        )
    ) togetherWith (
        slideOutHorizontally(
            targetOffsetX = { -it / BallisticMotion.ParallaxDivisor },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + scaleOut(
            targetScale = BallisticMotion.DepthScale,
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = BallisticMotion.fastExitFadeSpec()
        )
    )
    transform.targetContentZIndex = 1f
    return transform
}

internal fun createSlideBackTelegram(): ContentTransform {
    val transform = (
        slideInHorizontally(
            initialOffsetX = { -it / BallisticMotion.ParallaxDivisor },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + scaleIn(
            initialScale = BallisticMotion.DepthScale,
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = BallisticMotion.navFadeEffectsSpring()
        )
    ) togetherWith (
        slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = BallisticMotion.fastExitFadeSpec()
        )
    )
    transform.targetContentZIndex = 0f
    return transform
}

internal fun createScalePopIn(): ContentTransform =
    (scaleIn(
        initialScale = 0.88f,
        animationSpec = BallisticMotion.telegramBouncySpring()
    ) + fadeIn(
        animationSpec = BallisticMotion.fastEffectsSpring()
    )) togetherWith (scaleOut(
        targetScale = 0.94f,
        animationSpec = BallisticMotion.fastSpatialSpring()
    ) + fadeOut(
        animationSpec = BallisticMotion.fastEffectsSpring()
    ))

internal fun createSlideUpOverlay(): ContentTransform {
    val transform = (
        slideInVertically(
            initialOffsetY = { it },
            animationSpec = BallisticMotion.telegramDecelSpring()
        ) + fadeIn(
            animationSpec = BallisticMotion.fastEffectsSpring()
        )
    ) togetherWith (
        scaleOut(
            targetScale = BallisticMotion.DepthScale,
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeOut(
            targetAlpha = 0.4f,
            animationSpec = BallisticMotion.fastEffectsSpring()
        )
    )
    transform.targetContentZIndex = 1f
    return transform
}

internal fun createSlideDownOverlay(): ContentTransform {
    val transform = (
        scaleIn(
            initialScale = BallisticMotion.DepthScale,
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeIn(
            initialAlpha = 0.4f,
            animationSpec = BallisticMotion.fastEffectsSpring()
        )
    ) togetherWith (
        slideOutVertically(
            targetOffsetY = { it },
            animationSpec = BallisticMotion.fastSpatialSpring()
        ) + fadeOut(
            animationSpec = BallisticMotion.fastEffectsSpring()
        )
    )
    transform.targetContentZIndex = 0f
    return transform
}

internal fun createSlideDirectional(isForward: Boolean): ContentTransform =
    (slideInHorizontally(
        initialOffsetX = { if (isForward) it / 2 else -it / 2 },
        animationSpec = BallisticMotion.telegramSpatialSpring()
    ) + fadeIn(
        animationSpec = BallisticMotion.fastEffectsSpring()
    )) togetherWith (slideOutHorizontally(
        targetOffsetX = { if (isForward) -it / 2 else it / 2 },
        animationSpec = BallisticMotion.telegramSpatialSpring()
    ) + fadeOut(
        animationSpec = BallisticMotion.fastEffectsSpring()
    ))

internal fun <T> createUltraFastFadeSpec(): FiniteAnimationSpec<T> = tween(
    durationMillis = 90,
    easing = FastOutSlowInEasing
)

internal fun createDrawerCurtainReveal(): ContentTransform {
    val transform = EnterTransition.None togetherWith ExitTransition.None
    transform.targetContentZIndex = 1f
    return transform
}

internal fun createSharedAxisForward(): ContentTransform {
    val transform = (
        slideInHorizontally(
            initialOffsetX = { it / 4 },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = BallisticMotion.navFadeEffectsSpring()
        )
    ) togetherWith (
        slideOutHorizontally(
            targetOffsetX = { -it / 4 },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = BallisticMotion.navFadeEffectsSpring()
        )
    )
    transform.targetContentZIndex = 1f
    return transform
}

internal fun createSharedAxisBackward(): ContentTransform {
    val transform = (
        slideInHorizontally(
            initialOffsetX = { -it / 4 },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = BallisticMotion.navFadeEffectsSpring()
        )
    ) togetherWith (
        slideOutHorizontally(
            targetOffsetX = { it / 4 },
            animationSpec = BallisticMotion.telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = BallisticMotion.navFadeEffectsSpring()
        )
    )
    transform.targetContentZIndex = 0f
    return transform
}

internal fun createFadeThrough(): ContentTransform =
    fadeIn(
        animationSpec = BallisticMotion.fastEffectsSpring()
    ) togetherWith fadeOut(
        animationSpec = BallisticMotion.fastEffectsSpring()
    )
