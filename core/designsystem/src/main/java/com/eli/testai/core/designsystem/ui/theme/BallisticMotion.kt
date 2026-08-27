package com.eli.testai.core.designsystem.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith

/**
 * BallisticSpec Motion Design Tokens.
 *
 * Centralized, physics-based animation presets for navigation transitions,
 * content switches, and overlay entrances/exits — following the
 * Material 3 Expressive Motion system.
 *
 * All spatial animations use tuned spring physics specs, which are interruptible,
 * retargetable, and produce naturally fluid and smooth motion.
 *
 * Usage:
 * ```
 * NavDisplay(
 *     transitionSpec = { BallisticMotion.slideForward() },
 *     popTransitionSpec = { BallisticMotion.slideBack() },
 *     predictivePopTransitionSpec = { BallisticMotion.slideBack() },
 *     ...
 * )
 * ```
 */
object BallisticMotion {

    /** Parallax divisor — outgoing screen slides 33% of its width. */
    const val ParallaxDivisor: Int = 3

    // ── Motion Physics Tuning Constants ────────────────────────────────
    // Tuned ~25% slower with higher damping for an ultra-smooth, fluid feel.

    /** Stiffness for default screen navigation (slide forward/back, modal entrance). */
    const val DefaultSpatialStiffness: Float = 270f

    /** Damping ratio for default screen navigation — subtle settling with velvet-smooth deceleration. */
    const val DefaultSpatialDampingRatio: Float = 0.88f

    /** Stiffness for fast spatial dismissals (modal slide down). */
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

    // ── Spring Specification Factories ────────────────────────────────

    /**
     * Standard navigation spring for spatial movements (slide/offset).
     * Tuned for relaxed speed and silky-smooth natural deceleration.
     */
    fun <T> defaultSpatialSpring(): FiniteAnimationSpec<T> = spring(
        dampingRatio = DefaultSpatialDampingRatio,
        stiffness = DefaultSpatialStiffness
    )

    /**
     * Fast spring for quick feedback and smooth dismissals (overlays, sheets).
     * Critically damped (1.0f) to prevent overshoot.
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
     * Effects spring for alpha / fade transitions harmonized with spatial movement.
     */
    fun fastEffectsSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = EffectsDampingRatio,
        stiffness = EffectsStiffness
    )

    // ── Navigation Transitions ───────────────────────────────────────

    /**
     * Forward (push) navigation: incoming screen slides in from the right (100%),
     * current screen slides out to the left with parallax (33%).
     *
     * Uses [defaultSpatialSpring] — smooth, interruptible, physics-based.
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
     * Pop (back) navigation: previous screen slides in from the left with parallax (33%),
     * current screen slides out to the right (100%).
     *
     * Uses [defaultSpatialSpring] — smooth, interruptible, physics-based.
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

    // ── Overlay / Modal Transitions ──────────────────────────────────

    /**
     * Modal overlay entrance (e.g. AddProfile sheet/screen):
     * Content slides up from bottom while underlying screen remains in place.
     */
    fun slideUpOverlay(): ContentTransform =
        (slideInVertically(
            initialOffsetY = { it },
            animationSpec = defaultSpatialSpring()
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

    // ── Utility Transitions ──────────────────────────────────────────

    /**
     * Fade-through transition: outgoing content fades out, incoming content fades in.
     * Ideal for tab switches or same-level destination swaps.
     */
    fun fadeThrough(): ContentTransform =
        fadeIn(
            animationSpec = fastEffectsSpring()
        ) togetherWith fadeOut(
            animationSpec = fastEffectsSpring()
        )
}
