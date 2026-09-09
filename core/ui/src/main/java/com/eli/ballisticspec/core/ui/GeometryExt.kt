package com.eli.ballisticspec.core.ui

import androidx.compose.ui.geometry.Offset
import com.eli.ballisticspec.core.model.PointF

fun PointF.toOffset(): Offset = Offset(x, y)
fun Offset.toPointF(): PointF = PointF(x, y)
