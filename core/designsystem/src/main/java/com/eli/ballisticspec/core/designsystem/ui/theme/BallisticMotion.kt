package com.eli.ballisticspec.core.designsystem.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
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
import com.eli.ballisticspec.core.designsystem.ui.theme.BallisticMotion.DepthScale

/**
 * BallisticSpec Motion Design Tokens.
 *
 * Centralized, physics-based animation presets for navigation transitions,
 * content switches, and overlay entrances/exits â€” following modern
 * Telegram, iOS, and Material 3 Expressive motion dynamics.
 *
 * All spatial animations use tuned spring physics specs, which are interruptible,
 * retargetable, and produce naturally fluid and smooth motion.
 */
object BallisticMotion {

    /** Parallax divisor â€” outgoing screen slides 33% of its width. */
    const val ParallaxDivisor: Int = 3

    /** Depth scale factor for outgoing screens during layered navigation (0.95 = subtle depth recede). */
    const val DepthScale: Float = 0.95f

    // â”€â”€ Motion Physics Tuning Constants â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /** Default spatial stiffness for responsive screen transitions and drawer animations. */
    const val DefaultSpatialStiffness: Float = 380f

    /** Default spatial damping ratio â€” elastic overshoot & settling for visible screen bounce (+30% bounce). */
    const val DefaultSpatialDampingRatio: Float = 0.70f

    /** Fast spatial stiffness for dismissals and responsive springs. */
    const val FastSpatialStiffness: Float = 950f

    /** Damping ratio for fast spatial transitions â€” critically damped to eliminate bounce. */
    const val FastSpatialDampingRatio: Float = 1.0f

    /** Stiffness for ambient / full-screen slow transitions. */
    const val SlowSpatialStiffness: Float = 135f

    /** Damping ratio for slow ambient transitions. */
    const val SlowSpatialDampingRatio: Float = 1.0f

    /** Stiffness for alpha/fade effects â€” harmonized with the spatial slide duration. */
    const val EffectsStiffness: Float = 500f

    /** Damping ratio for alpha/fade effects. */
    const val EffectsDampingRatio: Float = 1.0f

    // â”€â”€ Telegram & Modern iOS Physics Presets â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /** Telegram/iOS snappy spatial stiffness for screen transitions and drawer animations. */
    const val TelegramSpatialStiffness: Float = 380f

    /** Telegram/iOS spatial damping ratio â€” elastic overshoot & settling for visible screen bounce (+30% bounce). */
    const val TelegramSpatialDampingRatio: Float = 0.70f

    /** Telegram-style tactile bouncy stiffness for press feedback, pops, and badges. */
    const val TelegramBouncyStiffness: Float = 500f

    /** Telegram-style bouncy damping ratio for tactile overshoot return on small controls. */
    const val TelegramBouncyDampingRatio: Float = 0.65f

    /** Velvet deceleration stiffness for modal sheets. */
    const val TelegramDecelStiffness: Float = 320f

    /** Velvet deceleration damping ratio. */
    const val TelegramDecelDampingRatio: Float = 1.0f

    // â”€â”€ Spring Specification Factories â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Standard navigation spring for spatial movements (slide/offset).
     */
    fun <T> defaultSpatialSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = DefaultSpatialDampingRatio,
        stiffness = DefaultSpatialStiffness
    )

    /**
     * Telegram-style spatial spring for snappy, physics-driven screen and container transitions.
     */
    fun <T> telegramSpatialSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = TelegramSpatialDampingRatio,
        stiffness = TelegramSpatialStiffness
    )

    /**
     * Telegram-style tactile spring for bouncy press-down feedback and pop-in scales.
     */
    fun <T> telegramBouncySpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = TelegramBouncyDampingRatio,
        stiffness = TelegramBouncyStiffness
    )

    /**
     * Telegram-style deceleration spring for modal sheet entrances and ambient reveals.
     */
    fun <T> telegramDecelSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = TelegramDecelDampingRatio,
        stiffness = TelegramDecelStiffness
    )

    /**
     * Fast spring for quick feedback and smooth dismissals (overlays, sheets).
     */
    fun <T> fastSpatialSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = FastSpatialDampingRatio,
        stiffness = FastSpatialStiffness
    )

    /**
     * Relaxed spring for full-screen or large-scale ambient transitions.
     */
    fun <T> slowSpatialSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = SlowSpatialDampingRatio,
        stiffness = SlowSpatialStiffness
    )

    /**
     * Navigation fade spring for alpha transitions harmonized with spatial movement.
     */
    fun <T> navFadeEffectsSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = TelegramSpatialDampingRatio,
        stiffness = TelegramSpatialStiffness
    )

    /**
     * Fast fade-out spring for rapid alpha clearance of outgoing screens during drawer transitions (stiffness = 950f).
     */
    fun <T> fastExitFadeSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = FastSpatialDampingRatio,
        stiffness = FastSpatialStiffness
    )

    /**
     * Fast fade-out keyframe specification for rapid alpha clearance of outgoing screens:
     * Starting point of fading is 70% faded / 30% opacity (0.30f) at t = 0ms, fading down smoothly to 0.0f by 100ms.
     */
    fun fastExitFadeSpec(): FiniteAnimationSpec<Float> = keyframes {
        durationMillis = 100
        0.30f at 0 using FastOutSlowInEasing
        0.0f at 100 using FastOutSlowInEasing
    }

    /**
     * Synchronized spatial spec for drawer trailing edge drag:
     * Perfectly tuned to match the Material 3 Drawer close duration (280ms) and FastOutSlowInEasing curve,
     * ensuring the Target screen translates left in exact lockstep with the retreating drawer sheet without exposing hidden content.
     */
    fun <T> drawerSpatialSpec(): FiniteAnimationSpec<T> = tween(
        durationMillis = 280,
        easing = FastOutSlowInEasing
    )

    /**
     * Delayed fade specification for drawer trailing drag:
     * - Stays 100% solid & opaque (1.0f) during the first 50% of the transition (0 - 140ms) while moving in sync with the drawer.
     * - Smoothly fades out from 1.0f down to 0.0f during the second 50% (140 - 280ms) as it reaches the screen edge.
     */
    fun drawerDelayedFadeSpec(): FiniteAnimationSpec<Float> = keyframes {
        durationMillis = 280
        1.0f at 140 using FastOutSlowInEasing
        0.0f at 280 using FastOutSlowInEasing
    }

    /**
     * Effects spring for alpha / fade / color transitions harmonized with fast spatial movement.
     */
    fun <T> fastEffectsSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = EffectsDampingRatio,
        stiffness = EffectsStiffness
    )

    // â”€â”€ Navigation Transitions â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Standard forward (push) navigation:
     * - Incoming (second) screen glides in from the right (100%) with spring deceleration and fades in over the outgoing screen.
     * - Outgoing (first) screen slides out left with parallax (33%), scales down to [DepthScale] (0.95), and rapidly fades out starting from 70% faded / 30% opacity (0.30f) to 0%.
     * - [ContentTransform.targetContentZIndex] is set to 1f so the incoming screen layers cleanly on top.
     */
    fun slideForward(): ContentTransform {
        val transform = (
            slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = telegramSpatialSpring()
            ) + fadeIn(
                animationSpec = navFadeEffectsSpring()
            )
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { -it / ParallaxDivisor },
                animationSpec = telegramSpatialSpring()
            ) + scaleOut(
                targetScale = DepthScale,
                animationSpec = telegramSpatialSpring()
            ) + fadeOut(
                animationSpec = fastExitFadeSpec()
            )
        )
        transform.targetContentZIndex = 1f
        return transform
    }

    /**
     * Standard pop (back) navigation:
     * - Incoming (first) screen glides in from the left (-33% parallax), scales up from [DepthScale] (0.95 -> 1.0), and fades back in.
     * - Current (second) screen slides out to the right (100%) and rapidly fades out starting from 70% faded / 30% opacity (0.30f) to 0%.
     */
    fun slideBack(): ContentTransform {
        val transform = (
            slideInHorizontally(
                initialOffsetX = { -it / ParallaxDivisor },
                animationSpec = telegramSpatialSpring()
            ) + scaleIn(
                initialScale = DepthScale,
                animationSpec = telegramSpatialSpring()
            ) + fadeIn(
                animationSpec = navFadeEffectsSpring()
            )
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = telegramSpatialSpring()
            ) + fadeOut(
                animationSpec = fastExitFadeSpec()
            )
        )
        transform.targetContentZIndex = 0f
        return transform
    }

    /**
     * Telegram/iOS-style physics-driven forward push transition with depth scaling.
     */
    fun slideForwardTelegram(): ContentTransform {
        val transform = (
            slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = telegramSpatialSpring()
            ) + fadeIn(
                animationSpec = navFadeEffectsSpring()
            )
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { -it / ParallaxDivisor },
                animationSpec = telegramSpatialSpring()
            ) + scaleOut(
                targetScale = DepthScale,
                animationSpec = telegramSpatialSpring()
            ) + fadeOut(
                animationSpec = fastExitFadeSpec()
            )
        )
        transform.targetContentZIndex = 1f
        return transform
    }

    /**
     * Telegram/iOS-style physics-driven pop transition with depth un-scaling.
     */
    fun slideBackTelegram(): ContentTransform {
        val transform = (
            slideInHorizontally(
                initialOffsetX = { -it / ParallaxDivisor },
                animationSpec = telegramSpatialSpring()
            ) + scaleIn(
                initialScale = DepthScale,
                animationSpec = telegramSpatialSpring()
            ) + fadeIn(
                animationSpec = navFadeEffectsSpring()
            )
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = telegramSpatialSpring()
            ) + fadeOut(
                animationSpec = fastExitFadeSpec()
            )
        )
        transform.targetContentZIndex = 0f
        return transform
    }

    // â”€â”€ Overlay / Modal Transitions â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Scale-and-pop entrance for modals and dialog cards.
     */
    fun scalePopIn(): ContentTransform =
        (scaleIn(
            initialScale = 0.88f,
            animationSpec = telegramBouncySpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (scaleOut(
            targetScale = 0.94f,
            animationSpec = fastSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    /**
     * Bottom-sheet / modal slide-up entrance with underlying screen recede & dimming:
     * - Incoming screen slides up vertically from the bottom (+100% -> 0%) with deceleration.
     * - Outgoing (underlying) screen scales down to [DepthScale] (0.95) and dims down smoothly to 0.4f alpha.
     */
    fun slideUpOverlay(): ContentTransform {
        val transform = (
            slideInVertically(
                initialOffsetY = { it },
                animationSpec = telegramDecelSpring()
            ) + fadeIn(
                animationSpec = fastEffectsSpring()
            )
        ) togetherWith (
            scaleOut(
                targetScale = DepthScale,
                animationSpec = telegramSpatialSpring()
            ) + fadeOut(
                targetAlpha = 0.4f,
                animationSpec = fastEffectsSpring()
            )
        )
        transform.targetContentZIndex = 1f
        return transform
    }

    /**
     * Bottom-sheet / modal slide-down dismissal with underlying screen restore:
     * - Current screen slides down vertically (+100%) and fades out.
     * - Underlying screen scales back up from [DepthScale] (0.95 -> 1.0) and restores from 0.4f alpha back to 1.0f.
     */
    fun slideDownOverlay(): ContentTransform {
        val transform = (
            scaleIn(
                initialScale = DepthScale,
                animationSpec = telegramSpatialSpring()
            ) + fadeIn(
                initialAlpha = 0.4f,
                animationSpec = fastEffectsSpring()
            )
        ) togetherWith (
            slideOutVertically(
                targetOffsetY = { it },
                animationSpec = fastSpatialSpring()
            ) + fadeOut(
                animationSpec = fastEffectsSpring()
            )
        )
        transform.targetContentZIndex = 0f
        return transform
    }

    /**
     * Direction-aware horizontal sliding for segmented controls and multi-step modes.
     */
    fun slideDirectional(isForward: Boolean): ContentTransform =
        (slideInHorizontally(
            initialOffsetX = { if (isForward) it / 2 else -it / 2 },
            animationSpec = telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (slideOutHorizontally(
            targetOffsetX = { if (isForward) -it / 2 else it / 2 },
            animationSpec = telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    /**
     * Ultra-fast fade-out specification for rapid clearance of outgoing screens during drawer transitions (90ms).
     */
    fun <T> ultraFastFadeSpec(): FiniteAnimationSpec<T> = tween(
        durationMillis = 90,
        easing = FastOutSlowInEasing
    )

    // â”€â”€ Drawer Navigation Transitions â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Drawer Synchronized Reveal Navigation Transition:
     * - Incoming screen replaces the content immediately and stationary behind the drawer with zero horizontal movement or delay.
     * - Outgoing screen exits immediately without lingering or flashing behind the retreating drawer.
     * - [ContentTransform.targetContentZIndex] is set to 1f so the incoming screen layers cleanly.
     * - Allows the drawer sheet to naturally glide closed over the newly active destination.
     */
    fun drawerCurtainReveal(isRtl: Boolean = false): ContentTransform {
        val transform = EnterTransition.None togetherWith ExitTransition.None
        transform.targetContentZIndex = 1f
        return transform
    }

    /**
     * Aliases for drawer navigation presets.
     */
    fun drawerDissolveAndSlide(isRtl: Boolean = false): ContentTransform = drawerCurtainReveal(isRtl)
    fun drawerTrailingReveal(isRtl: Boolean = false): ContentTransform = drawerCurtainReveal(isRtl)

    // â”€â”€ Utility Transitions â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Shared Axis X transition: ideal for switching between top-level peer tabs or drawer destinations.
     */
    fun sharedAxisForward(): ContentTransform {
        val transform = (
            slideInHorizontally(
                initialOffsetX = { it / 4 },
                animationSpec = telegramSpatialSpring()
            ) + fadeIn(
                animationSpec = navFadeEffectsSpring()
            )
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { -it / 4 },
                animationSpec = telegramSpatialSpring()
            ) + fadeOut(
                animationSpec = navFadeEffectsSpring()
            )
        )
        transform.targetContentZIndex = 1f
        return transform
    }

    fun sharedAxisBackward(): ContentTransform {
        val transform = (
            slideInHorizontally(
                initialOffsetX = { -it / 4 },
                animationSpec = telegramSpatialSpring()
            ) + fadeIn(
                animationSpec = navFadeEffectsSpring()
            )
        ) togetherWith (
            slideOutHorizontally(
                targetOffsetX = { it / 4 },
                animationSpec = telegramSpatialSpring()
            ) + fadeOut(
                animationSpec = navFadeEffectsSpring()
            )
        )
        transform.targetContentZIndex = 0f
        return transform
    }

    /**
     * Fade-through transition: outgoing content fades out, incoming content fades in.
     */
    fun fadeThrough(): ContentTransform =
        fadeIn(
            animationSpec = fastEffectsSpring()
        ) togetherWith fadeOut(
            animationSpec = fastEffectsSpring()
        )
}
