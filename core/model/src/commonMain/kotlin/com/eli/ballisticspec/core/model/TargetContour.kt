package com.eli.ballisticspec.core.model

import kotlin.math.abs
import kotlin.math.cos

/** Prepared software-template geometry. Dimensions are cm; normalized y is upward.
 * Type is authoritative; legacy isCircular is retained only for serialized compatibility.
 * Static vertices and Double projection are reused by hit loops and actual renderers.
 * These app templates do not certify official silhouettes or empirical hit probability.
 */
class TargetContour private constructor(
    val type: TargetGeometryType,
    val projectedHalfWidthCm: Double,
    val halfHeightCm: Double,
    private val vertices: DoubleArray?
) {
    val isEllipse: Boolean get() = vertices == null
    val vertexCount: Int get() = (vertices?.size ?: 0) / 2
    fun vertexX(index: Int): Double = vertices!![index * 2]
    fun vertexY(index: Int): Double = vertices!![index * 2 + 1]

    /** No allocation or trigonometry per impact; unsupported coordinates are misses. */
    fun contains(xCm: Float, yCm: Float): Boolean {
        if (!xCm.isFinite() || !yCm.isFinite()) return false
        val u = abs(xCm.toDouble() / projectedHalfWidthCm)
        val v = yCm.toDouble() / halfHeightCm
        if (v < -1.0 || v > 1.0) return false
        return when (type) {
            TargetGeometryType.IPSC_A_ZONE -> u <= 1.0
            TargetGeometryType.IPSC_FULL_SILHOUETTE -> u <= if (v <= .6) 1.0 else 1.0 / 3.0
            TargetGeometryType.NATO_E_TYPE -> u <= when {
                v <= .5 -> 1.0
                v <= .7 -> 1.0 - 2.5 * (v - .5)
                else -> .5
            }
            else -> u * u + v * v <= 1.0
        }
    }

    companion object {
        private val RECTANGLE = doubleArrayOf(-1.0,-1.0, 1.0,-1.0, 1.0,1.0, -1.0,1.0)
        private val IPSC = doubleArrayOf(-1.0,-1.0, 1.0,-1.0, 1.0,.6,
            1.0/3.0,.6, 1.0/3.0,1.0, -1.0/3.0,1.0, -1.0/3.0,.6, -1.0,.6)
        private val NATO = doubleArrayOf(-1.0,-1.0, 1.0,-1.0, 1.0,.5,
            .5,.7, .5,1.0, -.5,1.0, -.5,.7, -1.0,.5)

        fun prepare(target: TargetDimensions): TargetContour? {
            if (!target.widthCm.isFinite() || target.widthCm <= 0f ||
                !target.heightCm.isFinite() || target.heightCm <= 0f ||
                !target.aspectAngleDegrees.isFinite() || abs(target.aspectAngleDegrees) >= 90f) return null
            val projection = cos(target.aspectAngleDegrees.toDouble() * kotlin.math.PI / 180.0)
            val halfWidth = target.widthCm.toDouble() * .5 * projection
            val halfHeight = target.heightCm.toDouble() * .5
            if (!halfWidth.isFinite() || halfWidth <= 0.0 || !halfHeight.isFinite() || halfHeight <= 0.0) return null
            val vertices = when (target.type) {
                TargetGeometryType.IPSC_A_ZONE -> RECTANGLE
                TargetGeometryType.IPSC_FULL_SILHOUETTE -> IPSC
                TargetGeometryType.NATO_E_TYPE -> NATO
                else -> null
            }
            return TargetContour(target.type, halfWidth, halfHeight, vertices)
        }
    }
}
