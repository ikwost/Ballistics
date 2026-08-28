package com.eli.testai.core.designsystem.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import com.eli.testai.core.designsystem.ui.theme.BallisticMotion.DepthScale

/**
 * BallisticSpec Motion Design Tokens.
 *
 * Centralized, physics-based animation presets for navigation transitions,
 * content switches, and overlay entrances/exits — following modern
 * Telegram, iOS, and Material 3 Expressive motion dynamics.
 *
 * All spatial animations use tuned spring physics specs, which are interruptible,
 * retargetable, and produce naturally fluid and smooth motion.
 */
object BallisticMotion {

    /** Parallax divisor — outgoing screen slides 33% of its width. */
    const val ParallaxDivisor: Int = 3

    /** Depth scale factor for outgoing screens during Telegram-style navigation. */
    const val DepthScale: Float = 0.94f

    // ── Motion Physics Tuning Constants ────────────────────────────────

    /** Stiffness for default screen navigation (slide forward/back, modal entrance). */
    const val DefaultSpatialStiffness: Float = 270f

    /** Damping ratio for default screen navigation — subtle settling with velvet-smooth deceleration. */
    const val DefaultSpatialDampingRatio: Float = 0.88f

    /** Fast spatial stiffness for dismissals and responsive springs. */
    const val FastSpatialStiffness: Float = 950f

    /** Damping ratio for fast spatial transitions — critically damped to eliminate bounce. */
    const val FastSpatialDampingRatio: Float = 1.0f

    /** Stiffness for ambient / full-screen slow transitions. */
    const val SlowSpatialStiffness: Float = 135f

    /** Damping ratio for slow ambient transitions. */
    const val SlowSpatialDampingRatio: Float = 0.9f

    /** Stiffness for alpha/fade effects — harmonized with the spatial slide duration. */
    const val EffectsStiffness: Float = 500f

    /** Damping ratio for alpha/fade effects. */
    const val EffectsDampingRatio: Float = 1.0f

    // ── Telegram & Modern iOS Physics Presets ──────────────────────────

    /** Telegram-style snappy spatial stiffness for screen transitions and drawer animations. */
    const val TelegramSpatialStiffness: Float = 380f

    /** Telegram-style spatial damping ratio — subtle bounce/settling. */
    const val TelegramSpatialDampingRatio: Float = 0.78f

    /** Telegram-style tactile bouncy stiffness for press feedback, pops, and badges. */
    const val TelegramBouncyStiffness: Float = 500f

    /** Telegram-style bouncy damping ratio for tactile overshoot return. */
    const val TelegramBouncyDampingRatio: Float = 0.65f

    /** Telegram-style velvet deceleration stiffness for modal sheets. */
    const val TelegramDecelStiffness: Float = 240f

    /** Telegram-style velvet deceleration damping ratio. */
    const val TelegramDecelDampingRatio: Float = 0.88f

    // ── Spring Specification Factories ────────────────────────────────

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
     * Effects spring for alpha / fade / color transitions harmonized with spatial movement.
     */
    fun <T> fastEffectsSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = EffectsDampingRatio,
        stiffness = EffectsStiffness
    )

    // ── Navigation Transitions ───────────────────────────────────────

    /**
     * Standard forward (push) navigation.
     */
    fun slideForward(): ContentTransform =
        (slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = defaultSpatialSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (slideOutHorizontally(
            targetOffsetX = { -it / ParallaxDivisor },
            animationSpec = defaultSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    /**
     * Standard pop (back) navigation.
     */
    fun slideBack(): ContentTransform =
        (slideInHorizontally(
            initialOffsetX = { -it / ParallaxDivisor },
            animationSpec = defaultSpatialSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = defaultSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    /**
     * Telegram-Style Forward (Push) Navigation:
     * - Incoming screen slides in from the right (100%) with spring deceleration.
     * - Outgoing screen slides out left with parallax (33%), scales down to [DepthScale] (0.94),
     *   and subtly fades for a 3D layered card illusion.
     */
    fun slideForwardTelegram(): ContentTransform =
        (slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (slideOutHorizontally(
            targetOffsetX = { -it / ParallaxDivisor },
            animationSpec = telegramSpatialSpring()
        ) + scaleOut(
            targetScale = DepthScale,
            animationSpec = telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    /**
     * Telegram-Style Pop (Back) Navigation:
     * - Previous screen slides in from the left (-33% parallax), scales up from [DepthScale] (0.94) to 1.0,
     *   and fades in.
     * - Current screen slides out to the right (100%) and fades out.
     */
    fun slideBackTelegram(): ContentTransform =
        (slideInHorizontally(
            initialOffsetX = { -it / ParallaxDivisor },
            animationSpec = telegramSpatialSpring()
        ) + scaleIn(
            initialScale = DepthScale,
            animationSpec = telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    // ── Overlay / Modal Transitions ──────────────────────────────────

    /**
     * Modal overlay entrance (e.g. AddProfile sheet/screen):
     * Content slides up from bottom with spring deceleration.
     */
    fun slideUpOverlay(): ContentTransform =
        (slideInVertically(
            initialOffsetY = { it },
            animationSpec = telegramDecelSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith ExitTransition.None

    /**
     * Modal overlay dismissal:
     * Content slides down smoothly to reveal the underlying screen.
     */
    fun slideDownOverlay(): ContentTransform =
        EnterTransition.None togetherWith (slideOutVertically(
            targetOffsetY = { it },
            animationSpec = fastSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    /**
     * Elastic scale-pop entrance for dialogs, action capsules, and floating badges.
     */
    fun scalePopIn(): ContentTransform =
        (scaleIn(
            initialScale = 0.80f,
            animationSpec = telegramBouncySpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (scaleOut(
            targetScale = 0.80f,
            animationSpec = fastSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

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

    // ── Utility Transitions ──────────────────────────────────────────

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
