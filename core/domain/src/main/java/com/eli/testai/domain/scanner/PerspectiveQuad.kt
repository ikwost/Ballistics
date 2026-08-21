package com.eli.testai.domain.scanner

import com.eli.testai.core.model.PointF

data class PerspectiveQuad(
    val topLeft: PointF,
    val topRight: PointF,
    val bottomRight: PointF,
    val bottomLeft: PointF
)
