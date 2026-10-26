package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.geometry.Offset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.isMoaFamily
import kotlin.math.abs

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
    fun milUnits(mil: Float) = if (isMoa) mil * 3.43775f else mil
    fun hold(solution: SniperFiringSolution, dialElevationMil: Float, dialWindageMil: Float): Offset {
        val elevation = if (isMoa) solution.elevationMoa else solution.elevationMil
        val windage = if (isMoa) solution.windageMoaAvg else solution.windageMilAvg
        return physical(-windage + milUnits(dialWindageMil), elevation - milUnits(dialElevationMil))
    }
    fun targetSizePx(sizeCm: Float, rangeM: Float): Float {
        require(sizeCm.isFinite() && sizeCm > 0f) { "Target size must be finite and positive" }
        require(rangeM.isFinite() && rangeM > 0f) { "Target range must be finite and positive" }
        require(physicalPixelsPerUnit.isFinite() && physicalPixelsPerUnit > 0f) { "Physical scale must be finite and positive" }
        val angularSize = sizeCm.toDouble() * 10.0 / rangeM.toDouble()
        val unitSize = if (isMoa) angularSize * 3.43775f.toDouble() else angularSize
        val pixels = (unitSize * physicalPixelsPerUnit.toDouble()).toFloat()
        require(pixels.isFinite() && pixels > 0f) { "Target pixels must be finite and positive" }
        return pixels
    }
    fun lead(leadMil: Float): Offset? = if (leadMil.isFinite() && abs(leadMil) > .05f)
        physical(milUnits(-leadMil), 0f) else null
    companion object {
        fun create(reticle: ReticleDefinition, lensMinPx: Float, gesture: Float = 1f,
            center: Offset = Offset.Zero): ReticleCanvasGeometry? {
            if (!lensMinPx.isFinite() || lensMinPx <= 0f || !gesture.isFinite() || gesture <= 0f ||
                !center.x.isFinite() || !center.y.isFinite() ||
                !reticle.currentMagnification.isFinite() || reticle.currentMagnification <= 0f ||
                !reticle.calibrationMagnification.isFinite() || reticle.calibrationMagnification <= 0f) return null
            val isMoa = reticle.unit.isMoaFamily
            val markScale = lensMinPx / (if (isMoa) 80f else 26f) * gesture
            val physicalScale = markScale * reticle.zoomStadiaScale
            if (!markScale.isFinite() || markScale <= 0f || !physicalScale.isFinite() || physicalScale <= 0f) return null
            return ReticleCanvasGeometry(center, markScale, physicalScale, reticle.unit)
        }
    }
}
