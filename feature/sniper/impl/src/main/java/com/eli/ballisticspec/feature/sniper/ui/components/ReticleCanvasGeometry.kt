package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.geometry.Offset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.isMoaFamily
import com.eli.ballisticspec.domain.geometry.ReticleGeometryMath

/** Internal mapping shared by actual Canvas marks and physical overlays. */
internal data class ReticleCanvasGeometry(
    val center: Offset,
    val markPixelsPerUnit: Float,
    val physicalPixelsPerUnit: Float,
    val unit: AngularCorrectionUnit = AngularCorrectionUnit.MIL
) {
    val isMoa: Boolean get() = unit.isMoaFamily
    @Deprecated(
        message = "Use AngularCorrectionUnit constructor",
        replaceWith = ReplaceWith("ReticleCanvasGeometry(center, markPixelsPerUnit, physicalPixelsPerUnit, if (isMoa) AngularCorrectionUnit.MOA else AngularCorrectionUnit.MIL)")
    )
    constructor(center: Offset, markPixelsPerUnit: Float, physicalPixelsPerUnit: Float, isMoa: Boolean) :
        this(center, markPixelsPerUnit, physicalPixelsPerUnit, if (isMoa) AngularCorrectionUnit.MOA else AngularCorrectionUnit.MIL)
    fun mark(x: Float, y: Float) = center + Offset(x * markPixelsPerUnit, y * markPixelsPerUnit)
    fun physical(x: Float, y: Float) = center + Offset(x * physicalPixelsPerUnit, y * physicalPixelsPerUnit)
    fun milUnits(mil: Float) = ReticleGeometryMath.milUnits(mil, isMoa)
    fun hold(solution: SniperFiringSolution, dialElevationMil: Float, dialWindageMil: Float): Offset =
        physical(
            ReticleGeometryMath.holdUnitsX(solution, dialWindageMil, isMoa),
            ReticleGeometryMath.holdUnitsY(solution, dialElevationMil, isMoa)
        )
    fun targetSizePx(sizeCm: Float, rangeM: Float): Float =
        ReticleGeometryMath.targetSizePx(sizeCm, rangeM, physicalPixelsPerUnit, isMoa)
    fun lead(leadMil: Float): Offset? =
        ReticleGeometryMath.leadUnitsX(leadMil, isMoa)?.let { physical(it, 0f) }
    companion object {
        fun create(reticle: ReticleDefinition, lensMinPx: Float, gesture: Float = 1f,
            center: Offset = Offset.Zero): ReticleCanvasGeometry? {
            if (!center.x.isFinite() || !center.y.isFinite()) return null
            val scale = ReticleGeometryMath.createScale(reticle, lensMinPx, gesture) ?: return null
            return ReticleCanvasGeometry(center, scale.markPixelsPerUnit, scale.physicalPixelsPerUnit, scale.unit)
        }
    }
}
