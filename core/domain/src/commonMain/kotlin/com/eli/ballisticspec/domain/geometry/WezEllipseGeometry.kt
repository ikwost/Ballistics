package com.eli.ballisticspec.domain.geometry

import com.eli.ballisticspec.core.model.WezConfidenceEllipse
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class WezScatterCentroid(val xCm: Double, val yCm: Double)

data class WezEllipseProjection(
    val centerX: Float,
    val centerY: Float,
    val fullWidthPx: Float,
    val fullHeightPx: Float,
    val localLeft: Float,
    val localTop: Float,
    val canvasAngleDeg: Float,
    val lineStartX: Float,
    val lineStartY: Float,
    val lineEndX: Float,
    val lineEndY: Float,
    val isLine: Boolean
)

/**
 * Pure WEZ scatter centroid and confidence-ellipse geometric projection math
 * shared across Android Canvas overlays and iOS SwiftUI/TCA visualization features.
 */
object WezEllipseGeometry {
    /** Compensated Double sums reduce cancellation of stored Float coordinates; no universal exactness guarantee. */
    fun validatedCentroid(packed: FloatArray): WezScatterCentroid? {
        if (packed.isEmpty() || packed.size % 2 != 0) return null
        var x = 0.0
        var y = 0.0
        var xCorrection = 0.0
        var yCorrection = 0.0
        for (i in packed.indices step 2) {
            if (!packed[i].isFinite() || !packed[i + 1].isFinite()) return null
            val sampleX = packed[i].toDouble()
            val sampleY = packed[i + 1].toDouble()
            val nextX = x + sampleX
            val nextY = y + sampleY
            xCorrection += if (abs(x) >= abs(sampleX)) (x - nextX) + sampleX else (sampleX - nextX) + x
            yCorrection += if (abs(y) >= abs(sampleY)) (y - nextY) + sampleY else (sampleY - nextY) + y
            x = nextX
            y = nextY
        }
        val count = packed.size / 2
        val meanX = (x + xCorrection) / count
        val meanY = (y + yCorrection) / count
        if (!meanX.isFinite() || !meanY.isFinite()) return null
        return WezScatterCentroid(meanX, meanY)
    }

    /** Bounded local-frame projection; no covariance floor or arbitrary finite-angle cap. */
    fun projectEllipse(
        centroid: WezScatterCentroid,
        ellipse: WezConfidenceEllipse,
        originX: Double,
        originY: Double,
        pixelsPerCm: Double
    ): WezEllipseProjection? {
        val major = ellipse.semiMajorAxisCm
        val minor = ellipse.semiMinorAxisCm
        val tilt = ellipse.tiltAngleDegrees
        if (!major.isFinite() || !minor.isFinite() || !tilt.isFinite() ||
            major < 0f || minor < 0f || minor > major || major == 0f ||
            !pixelsPerCm.isFinite() || pixelsPerCm <= 0.0
        ) {
            return null
        }
        val centerX = originX + centroid.xCm * pixelsPerCm
        val centerY = originY - centroid.yCm * pixelsPerCm
        val a = major.toDouble() * pixelsPerCm
        val b = minor.toDouble() * pixelsPerCm
        val fullWidth = a * 2.0
        val fullHeight = b * 2.0
        var physicalAngle = tilt.toDouble() % 180.0
        if (physicalAngle >= 90.0) physicalAngle -= 180.0
        if (physicalAngle < -90.0) physicalAngle += 180.0
        val canvasAngle = -physicalAngle
        val radians = canvasAngle * PI / 180.0
        val c = cos(radians)
        val s = sin(radians)
        val extentX = abs(a * c) + abs(b * s)
        val extentY = abs(a * s) + abs(b * c)
        val startX = centerX - a * c
        val startY = centerY - a * s
        val endX = centerX + a * c
        val endY = centerY + a * s
        if (!pixel(centerX) || !pixel(centerY) || !pixel(a) || !pixel(b) ||
            !pixel(-a) || !pixel(-b) || !pixel(fullWidth) || !pixel(fullHeight) ||
            !pixel(centerX - extentX) || !pixel(centerX + extentX) ||
            !pixel(centerY - extentY) || !pixel(centerY + extentY) ||
            !pixel(startX) || !pixel(startY) || !pixel(endX) || !pixel(endY)
        ) {
            return null
        }
        val widthFloat = fullWidth.toFloat()
        val heightFloat = fullHeight.toFloat()
        // A positive Double size that underflows in the drawing API is unrepresentable.
        if (widthFloat <= 0f || (minor > 0f && heightFloat <= 0f)) return null
        return WezEllipseProjection(
            centerX = centerX.toFloat(),
            centerY = centerY.toFloat(),
            fullWidthPx = widthFloat,
            fullHeightPx = heightFloat,
            localLeft = (-a).toFloat(),
            localTop = (-b).toFloat(),
            canvasAngleDeg = canvasAngle.toFloat(),
            lineStartX = startX.toFloat(),
            lineStartY = startY.toFloat(),
            lineEndX = endX.toFloat(),
            lineEndY = endY.toFloat(),
            isLine = minor == 0f
        )
    }

    private fun pixel(value: Double): Boolean =
        value.isFinite() && abs(value) <= Float.MAX_VALUE.toDouble()
}
