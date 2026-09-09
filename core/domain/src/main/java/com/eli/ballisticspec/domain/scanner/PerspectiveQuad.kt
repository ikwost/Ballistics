package com.eli.ballisticspec.domain.scanner

import com.eli.ballisticspec.core.model.PointF

data class PerspectiveQuad(
    val topLeft: PointF,
    val topRight: PointF,
    val bottomRight: PointF,
    val bottomLeft: PointF
)
