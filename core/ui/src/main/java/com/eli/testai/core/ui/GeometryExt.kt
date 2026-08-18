package com.eli.testai.core.ui

import androidx.compose.ui.geometry.Offset
import com.eli.testai.domain.model.PointF

fun PointF.toOffset(): Offset = Offset(x, y)
fun Offset.toPointF(): PointF = PointF(x, y)
