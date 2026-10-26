package com.eli.ballisticspec.domain.util

import kotlin.math.max

/** Analytical variance of represented range gains; ideal mixture, before Float sample rounding. */
internal fun rangeDisplacementVariance(a: Double, b: Double, sigma: Double, clutter: Boolean): Double {
    require(a.isFinite() && b.isFinite() && sigma.isFinite() && sigma >= 0.0)
    if (a == 0.0 && b == 0.0) return 0.0
    val sigma2 = sigma * sigma
    val meanClutter = if (clutter) .75 * a + 63.75 * b else 0.0
    fun conditional(c: Double, weight: Double): Double {
        val slope = a + 2.0 * b * c
        val centeredMean = a * c + b * c * c - meanClutter
        return weight * (sigma2 * slope * slope + centeredMean * centeredMean)
    }
    val conditionalVariance = if (clutter) conditional(0.0, .85) + conditional(-15.0, .075) + conditional(25.0, .075)
        else conditional(0.0, 1.0)
    val quadraticGaussian = b * sigma2
    return finiteWezVariance(conditionalVariance + 2.0 * quadraticGaussian * quadraticGaussian)
}

internal fun finiteWezVariance(value: Double): Double {
    require(value.isFinite() && value >= 0.0) { "WEZ variance must be finite and nonnegative" }
    return value
}

internal fun squaredWezEffect(sigma: Float, gain: Float): Double {
    val effect = sigma.toDouble() * gain.toDouble()
    return finiteWezVariance(effect * effect)
}

internal fun wezVarianceTotal(vararg values: Double): Double {
    var total = 0.0
    for (value in values) total += finiteWezVariance(value)
    return max(finiteWezVariance(total), 1e-9f.toDouble())
}

internal fun wezVariancePercent(variance: Double, total: Double): Float {
    finiteWezVariance(variance)
    require(total.isFinite() && total > 0.0)
    val percent = (variance / total * 100.0).toFloat()
    require(percent.isFinite() && percent >= 0f && percent <= 100f) { "WEZ variance share is unsupported" }
    return percent
}

typealias WezVarianceDriver = com.eli.ballisticspec.core.model.WezVarianceDriver

/** Greatest grouped two-dimensional variance trace, fixed first-wins tie order. */
internal fun selectWezVarianceDriver(traces: DoubleArray): WezVarianceDriver {
    require(traces.size == 10)
    var greatest = 0.0
    var driver = WezVarianceDriver.NONE
    for (index in traces.indices) {
        val trace = finiteWezVariance(traces[index])
        if (trace > greatest) {
            greatest = trace
            driver = WezVarianceDriver.entries[index]
        }
    }
    return driver
}
