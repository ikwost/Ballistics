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

    /** Depth scale factor for outgoing screens during layered navigation (0.95 = subtle depth recede). */
    const val DepthScale: Float = 0.95f

    // ── Motion Physics Tuning Constants ────────────────────────────────

    /** Default spatial stiffness for responsive screen transitions and drawer animations. */
    const val DefaultSpatialStiffness: Float = 380f

    /** Critically damped ratio for default screen navigation — eliminates bounce and wobble. */
    const val DefaultSpatialDampingRatio: Float = 1.0f

    /** Fast spatial stiffness for dismissals and responsive springs. */
    const val FastSpatialStiffness: Float = 950f

    /** Damping ratio for fast spatial transitions — critically damped to eliminate bounce. */
    const val FastSpatialDampingRatio: Float = 1.0f

    /** Stiffness for ambient / full-screen slow transitions. */
    const val SlowSpatialStiffness: Float = 135f

    /** Damping ratio for slow ambient transitions. */
    const val SlowSpatialDampingRatio: Float = 1.0f

    /** Stiffness for alpha/fade effects — harmonized with the spatial slide duration. */
    const val EffectsStiffness: Float = 500f

    /** Damping ratio for alpha/fade effects. */
    const val EffectsDampingRatio: Float = 1.0f

    // ── Telegram & Modern iOS Physics Presets ──────────────────────────

    /** Telegram/iOS snappy spatial stiffness for screen transitions and drawer animations. */
    const val TelegramSpatialStiffness: Float = 380f

    /** Telegram/iOS spatial damping ratio — critically damped for velvet-smooth glides without overshoot. */
    const val TelegramSpatialDampingRatio: Float = 1.0f

    /** Telegram-style tactile bouncy stiffness for press feedback, pops, and badges. */
    const val TelegramBouncyStiffness: Float = 500f

    /** Telegram-style bouncy damping ratio for tactile overshoot return on small controls. */
    const val TelegramBouncyDampingRatio: Float = 0.65f

    /** Velvet deceleration stiffness for modal sheets. */
    const val TelegramDecelStiffness: Float = 320f

    /** Velvet deceleration damping ratio. */
    const val TelegramDecelDampingRatio: Float = 1.0f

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
     * Standard forward (push) navigation:
     * - Incoming screen glides in from the right (100%) with spring deceleration and fades in.
     * - Outgoing (closing) screen slides out left with parallax (33%), scales down to [DepthScale] (0.95), and fades out.
     */
    fun slideForward(): ContentTransform =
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
     * Standard pop (back) navigation:
     * - Incoming screen glides in from the left (-33% parallax), scales up from [DepthScale] (0.95 -> 1.0), and fades in.
     * - Current (closing) screen slides out to the right (100%) and fades out.
     */
    fun slideBack(): ContentTransform =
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

    /**
     * Telegram/iOS-Style Forward (Push) Navigation:
     * High frame-rate parallax horizontal push with harmonized alpha fade.
     */
    fun slideForwardTelegram(): ContentTransform = slideForward()

    /**
     * Telegram/iOS-Style Pop (Back) Navigation:
     * High frame-rate parallax horizontal pop with harmonized alpha fade.
     */
    fun slideBackTelegram(): ContentTransform = slideBack()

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

    // ── Drawer Trailing & Specialized Navigation Transitions ────────

    /**
     * Drawer Trailing Edge Drag & Reveal Transition:
     * - Incoming screen slides in from the right (+100% -> 0%) concurrently with the closing drawer,
     *   appearing directly attached to and dragged in by the retreating drawer sheet.
     * - Outgoing (closing) screen translates left (-33% parallax), scales down to [DepthScale] (0.95),
     *   and fades out gracefully with spring physics.
     */
    fun drawerTrailingReveal(): ContentTransform =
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

    // ── Utility Transitions ──────────────────────────────────────────

    /**
     * Shared Axis X transition: ideal for switching between top-level peer tabs or drawer destinations.
     */
    fun sharedAxisForward(): ContentTransform =
        (slideInHorizontally(
            initialOffsetX = { it / 4 },
            animationSpec = telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (slideOutHorizontally(
            targetOffsetX = { -it / 4 },
            animationSpec = telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

    fun sharedAxisBackward(): ContentTransform =
        (slideInHorizontally(
            initialOffsetX = { -it / 4 },
            animationSpec = telegramSpatialSpring()
        ) + fadeIn(
            animationSpec = fastEffectsSpring()
        )) togetherWith (slideOutHorizontally(
            targetOffsetX = { it / 4 },
            animationSpec = telegramSpatialSpring()
        ) + fadeOut(
            animationSpec = fastEffectsSpring()
        ))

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
