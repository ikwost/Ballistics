package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.WezConfidenceEllipse
import kotlin.math.*

/** Population moments of the exact stored Float samples, centered on the first sample. */
internal class WezSampleMoments {
    private var count = 0
    private var originX = 0.0
    private var originY = 0.0
    private var meanDeltaX = 0.0
    private var meanDeltaY = 0.0
    private var m2X = 0.0
    private var m2Y = 0.0
    private var crossMoment = 0.0

    fun add(xCm: Float, yCm: Float) {
        require(xCm.isFinite() && yCm.isFinite()) { "WEZ sample is nonfinite" }
        val x = xCm.toDouble()
        val y = yCm.toDouble()
        if (count == 0) {
            originX = x
            originY = y
        }
        count++
        val centeredX = x - originX
        val centeredY = y - originY
        val dx = centeredX - meanDeltaX
        val dy = centeredY - meanDeltaY
        meanDeltaX += dx / count
        meanDeltaY += dy / count
        m2X += dx * (centeredX - meanDeltaX)
        m2Y += dy * (centeredY - meanDeltaY)
        crossMoment += dx * (centeredY - meanDeltaY)
    }

    fun hasFiniteMoments(): Boolean = originX.isFinite() && originY.isFinite() &&
        meanDeltaX.isFinite() && meanDeltaY.isFinite() && m2X.isFinite() &&
        m2Y.isFinite() && crossMoment.isFinite()

    fun finish(totalRounds: Int): WezSampleMomentsResult {
        // Internal cardinality policy; public simulator still supplies its actual 1,000 samples.
        require(count > 0 && totalRounds == count) { "WEZ moment count must match nonempty samples" }
        require(hasFiniteMoments()) { "WEZ input or derived value is nonfinite" }
        val meanX = originX + meanDeltaX
        val meanY = originY + meanDeltaY
        require(meanX.isFinite() && meanY.isFinite()) { "WEZ mean is nonfinite" }
        val varX = m2X / count
        val varY = m2Y / count
        val covXY = crossMoment / count
        val eigen = calculateWezEigenSystem(varX, varY, covXY)
        val ellipse50 = ellipse(eigen, 1.1774f, 50)
        val ellipse90 = ellipse(eigen, 2.1460f, 90)
        return WezSampleMomentsResult(meanX, meanY, varX, varY, covXY,
            eigen.trace, eigen.diff, eigen.discriminant, eigen.lambda1, eigen.lambda2,
            eigen.tiltAngleDeg, ellipse50, ellipse90)
    }

    private fun ellipse(eigen: WezEigenSystem, multiplier: Float, percent: Int): WezConfidenceEllipse {
        val major = (multiplier.toDouble() * sqrt(eigen.lambda1)).toFloat()
        val minor = (multiplier.toDouble() * sqrt(eigen.lambda2)).toFloat()
        val tilt = eigen.tiltAngleDeg.toFloat()
        require(major.isFinite() && minor.isFinite() && tilt.isFinite()) { "WEZ ellipse is not representable" }
        return WezConfidenceEllipse(major, minor, tilt, percent)
    }
}

/** Engineering roundoff allowance for negative determinant only; no absolute variance floor. */
internal fun calculateWezEigenSystem(varX: Double, varY: Double, covXY: Double): WezEigenSystem {
    require(varX.isFinite() && varY.isFinite() && covXY.isFinite() && varX >= 0.0 && varY >= 0.0) {
        "WEZ covariance must be finite with nonnegative variances"
    }
    val trace = varX + varY
    val diff = varX - varY
    val discriminant = hypot(diff, 2.0 * covXY)
    val lambda1 = (trace + discriminant) / 2.0
    val varianceProduct = varX * varY
    val covarianceSquare = covXY * covXY
    val productScale = max(abs(varianceProduct), covarianceSquare)
    var determinant = varianceProduct - covarianceSquare
    require(trace.isFinite() && diff.isFinite() && discriminant.isFinite() && lambda1.isFinite() &&
        varianceProduct.isFinite() && covarianceSquare.isFinite() && productScale.isFinite() && determinant.isFinite()) {
        "WEZ covariance eigenvalues overflow"
    }
    if (determinant < 0.0) {
        require(-determinant <= 64.0 * Math.ulp(productScale)) { "WEZ covariance is not positive semidefinite" }
        determinant = 0.0
    }
    var lambda2 = if (lambda1 == 0.0) {
        require(varX == 0.0 && varY == 0.0 && covXY == 0.0) { "WEZ zero major eigenvalue is unsupported" }
        0.0
    } else determinant / lambda1
    if (lambda2 > lambda1) {
        // Bounded positive ordering roundoff; retain every genuinely positive tiny minor.
        require(lambda2 - lambda1 <= 4.0 * Math.ulp(lambda1)) { "WEZ eigenvalue ordering is unsupported" }
        lambda2 = lambda1
    }
    val tiltAngleDeg = 0.5 * atan2(2.0 * covXY, diff) * (180.0 / Math.PI)
    require(lambda2.isFinite() && lambda2 >= 0.0 && lambda2 <= lambda1 && tiltAngleDeg.isFinite()) {
        "WEZ covariance eigenvalues are unsupported"
    }
    return WezEigenSystem(trace, diff, discriminant, lambda1, lambda2, tiltAngleDeg)
}

internal data class WezEigenSystem(
    val trace: Double,
    val diff: Double,
    val discriminant: Double,
    val lambda1: Double,
    val lambda2: Double,
    val tiltAngleDeg: Double
)

internal data class WezSampleMomentsResult(
    val meanX: Double,
    val meanY: Double,
    val varX: Double,
    val varY: Double,
    val covXY: Double,
    val trace: Double,
    val diff: Double,
    val discriminant: Double,
    val lambda1: Double,
    val lambda2: Double,
    val tiltAngleDeg: Double,
    val ellipse50: WezConfidenceEllipse,
    val ellipse90: WezConfidenceEllipse
)
