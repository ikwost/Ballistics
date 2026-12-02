package com.eli.ballisticspec.domain.geometry

import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad

object PerspectiveQuadMath {
    inline fun <T> createDefaultQuad(
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
        createQuad: (PointF, PointF, PointF, PointF) -> T
    ): T {
        val scale = minOf(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        val drawWidth = bitmapWidth * scale
        val drawHeight = bitmapHeight * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f
        val insetX = drawWidth * 0.1f
        val insetY = drawHeight * 0.1f

        return createQuad(
            PointF(left + insetX, top + insetY),
            PointF(left + drawWidth - insetX, top + insetY),
            PointF(left + drawWidth - insetX, top + drawHeight - insetY),
            PointF(left + insetX, top + drawHeight - insetY)
        )
    }

    /** Retains the Float cross-product behavior used during corner editing. */
    fun isConvexQuad(topLeft: PointF, topRight: PointF, bottomRight: PointF, bottomLeft: PointF): Boolean {
        fun cross(a: PointF, b: PointF, c: PointF): Float =
            (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)

        val c0 = cross(topLeft, topRight, bottomRight)
        val c1 = cross(topRight, bottomRight, bottomLeft)
        val c2 = cross(bottomRight, bottomLeft, topLeft)
        val c3 = cross(bottomLeft, topLeft, topRight)
        return (c0 > 0 && c1 > 0 && c2 > 0 && c3 > 0) ||
            (c0 < 0 && c1 < 0 && c2 < 0 && c3 < 0)
    }

    fun requireOrderedConvexQuad(quad: PerspectiveQuad) {
        val tl = quad.topLeft
        val tr = quad.topRight
        val br = quad.bottomRight
        val bl = quad.bottomLeft
        require(
            tl.x.isFinite() && tl.y.isFinite() &&
                tr.x.isFinite() && tr.y.isFinite() &&
                br.x.isFinite() && br.y.isFinite() &&
                bl.x.isFinite() && bl.y.isFinite()
        ) { "Crop corners must be finite" }

        // Promote coordinates before subtracting to preserve the warp validator's precision.
        fun cross(a: PointF, b: PointF, c: PointF): Double =
            (b.x.toDouble() - a.x) * (c.y.toDouble() - b.y) -
                (b.y.toDouble() - a.y) * (c.x.toDouble() - b.x)

        val c0 = cross(tl, tr, br)
        val c1 = cross(tr, br, bl)
        val c2 = cross(br, bl, tl)
        val c3 = cross(bl, tl, tr)
        require(
            (c0 > 0.0 && c1 > 0.0 && c2 > 0.0 && c3 > 0.0) ||
                (c0 < 0.0 && c1 < 0.0 && c2 < 0.0 && c3 < 0.0)
        ) { "Crop corners must form an ordered, strictly convex quadrilateral" }
    }

    fun canvasToBitmapQuad(
        quad: PerspectiveQuad,
        canvasWidth: Float,
        canvasHeight: Float,
        bitmapWidth: Int,
        bitmapHeight: Int
    ): PerspectiveQuad {
        require(
            canvasWidth.isFinite() && canvasWidth > 0f &&
                canvasHeight.isFinite() && canvasHeight > 0f &&
                bitmapWidth > 0 && bitmapHeight > 0
        ) { "Crop dimensions must be finite and positive" }
        requireOrderedConvexQuad(quad)
        val scale = minOf(canvasWidth / bitmapWidth.toFloat(), canvasHeight / bitmapHeight.toFloat())
        require(scale.isFinite() && scale > 0f) { "Crop scale must be finite and positive" }
        val drawWidth = bitmapWidth * scale
        val left = (canvasWidth - drawWidth) / 2f
        val top = 0f

        fun mapPoint(point: PointF): PointF = PointF(
            ((point.x - left) / scale).coerceIn(0f, bitmapWidth.toFloat()),
            ((point.y - top) / scale).coerceIn(0f, bitmapHeight.toFloat())
        )

        val mapped = PerspectiveQuad(
            topLeft = mapPoint(quad.topLeft),
            topRight = mapPoint(quad.topRight),
            bottomRight = mapPoint(quad.bottomRight),
            bottomLeft = mapPoint(quad.bottomLeft)
        )
        requireOrderedConvexQuad(mapped)
        return mapped
    }
}
