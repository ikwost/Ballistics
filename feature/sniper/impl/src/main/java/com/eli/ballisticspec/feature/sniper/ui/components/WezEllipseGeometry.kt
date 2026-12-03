package com.eli.ballisticspec.feature.sniper.ui.components

import com.eli.ballisticspec.core.model.WezConfidenceEllipse
import com.eli.ballisticspec.domain.geometry.WezEllipseGeometry

internal typealias WezScatterCentroid = com.eli.ballisticspec.domain.geometry.WezScatterCentroid
internal typealias WezEllipseProjection = com.eli.ballisticspec.domain.geometry.WezEllipseProjection

/** Compensated Double sums reduce cancellation of stored Float coordinates; no universal exactness guarantee. */
internal fun validatedWezCentroid(packed: FloatArray): WezScatterCentroid? =
    WezEllipseGeometry.validatedCentroid(packed)

/** Bounded local-frame projection; no covariance floor or arbitrary finite-angle cap. */
internal fun projectWezEllipse(
    centroid: WezScatterCentroid,
    ellipse: WezConfidenceEllipse,
    originX: Double,
    originY: Double,
    pixelsPerCm: Double
): WezEllipseProjection? =
    WezEllipseGeometry.projectEllipse(
        centroid = centroid,
        ellipse = ellipse,
        originX = originX,
        originY = originY,
        pixelsPerCm = pixelsPerCm
    )
