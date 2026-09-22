package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.StabilityClassification
import kotlin.math.pow

object StabilityCalculator {

    /**
     * Calculates the Gyroscopic Stability Factor (Sg) using the Miller Twist Rule.
     *
     * Miller Twist Rule:
     * Sg = (30 * m) / (t^2 * d^3 * l * (1 + l^2)) * (V / 2800)^(1/3) * ((T_F + 460) / 519) * (29.92 / P_inHg)
     *
     * @param bulletWeightGrains Bullet weight in grains (m)
     * @param bulletDiameterInches Bullet caliber in inches (d)
     * @param bulletLengthInches Bullet overall length in inches
     * @param barrelTwistInches Barrel twist rate in inches per turn
     * @param muzzleVelocityFps Muzzle velocity in feet per second (V)
     * @param temperatureFahrenheit Ambient temperature in °F (default 59°F)
     * @param pressureInHg Atmospheric station pressure in inHg (default 29.92 inHg)
     */
    fun calculateStabilityFactor(
        bulletWeightGrains: Float,
        bulletDiameterInches: Float,
        bulletLengthInches: Float,
        barrelTwistInches: Float,
        muzzleVelocityFps: Float = 2800f,
        temperatureFahrenheit: Float = 59f,
        pressureInHg: Float = 29.92f
    ): Float {
        if (bulletWeightGrains <= 0f || bulletDiameterInches <= 0f || bulletLengthInches <= 0f || barrelTwistInches <= 0f) {
            return 0f
        }

        // t = twist rate in calibers per turn
        val t = barrelTwistInches / bulletDiameterInches
        // l = bullet length in calibers
        val l = bulletLengthInches / bulletDiameterInches
        val d = bulletDiameterInches
        val m = bulletWeightGrains

        val baseSg = (30f * m) / (t * t * d.pow(3) * l * (1f + l * l))

        // Velocity correction: (V / 2800)^(1/3)
        val vCorrection = if (muzzleVelocityFps > 0f) {
            (muzzleVelocityFps / 2800f).pow(1f / 3f)
        } else {
            1.0f
        }

        // Atmospheric correction: ((T_F + 460) / 519) * (29.92 / P_inHg)
        val tempCorrection = (temperatureFahrenheit + 460f) / 519f
        val pressCorrection = if (pressureInHg > 0f) 29.92f / pressureInHg else 1.0f

        val finalSg = baseSg * vCorrection * tempCorrection * pressCorrection
        return if (finalSg.isNaN() || finalSg.isInfinite()) 0f else finalSg
    }

    fun classify(sg: Float): StabilityClassification {
        return when {
            sg >= 1.50f -> StabilityClassification.OPTIMAL
            sg >= 1.00f -> StabilityClassification.MARGINAL
            else -> StabilityClassification.UNSTABLE
        }
    }
}
