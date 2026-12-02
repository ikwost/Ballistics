package com.eli.ballisticspec.domain.geometry

import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.SniperFiringSolution
import com.eli.ballisticspec.core.model.isMoaFamily
import kotlin.math.abs

data class ReticleScale(
    val markPixelsPerUnit: Float,
    val physicalPixelsPerUnit: Float,
    val unit: AngularCorrectionUnit
)

object ReticleGeometryMath {
    const val MIL_TO_MOA_FACTOR: Float = 3.43775f

    fun milUnits(mil: Float, isMoa: Boolean): Float = if (isMoa) mil * MIL_TO_MOA_FACTOR else mil

    fun holdUnitsX(solution: SniperFiringSolution, dialWindageMil: Float, isMoa: Boolean): Float {
        val windage = if (isMoa) solution.windageMoaAvg else solution.windageMilAvg
        return -windage + milUnits(dialWindageMil, isMoa)
    }

    fun holdUnitsY(solution: SniperFiringSolution, dialElevationMil: Float, isMoa: Boolean): Float {
        val elevation = if (isMoa) solution.elevationMoa else solution.elevationMil
        return elevation - milUnits(dialElevationMil, isMoa)
    }

    fun targetSizePx(sizeCm: Float, rangeM: Float, physicalPixelsPerUnit: Float, isMoa: Boolean): Float {
        require(sizeCm.isFinite() && sizeCm > 0f) { "Target size must be finite and positive" }
        require(rangeM.isFinite() && rangeM > 0f) { "Target range must be finite and positive" }
        require(physicalPixelsPerUnit.isFinite() && physicalPixelsPerUnit > 0f) { "Physical scale must be finite and positive" }
        val angularSize = sizeCm.toDouble() * 10.0 / rangeM.toDouble()
        val unitSize = if (isMoa) angularSize * MIL_TO_MOA_FACTOR.toDouble() else angularSize
        val pixels = (unitSize * physicalPixelsPerUnit.toDouble()).toFloat()
        require(pixels.isFinite() && pixels > 0f) { "Target pixels must be finite and positive" }
        return pixels
    }

    fun leadUnitsX(leadMil: Float, isMoa: Boolean): Float? =
        if (leadMil.isFinite() && abs(leadMil) > .05f) milUnits(-leadMil, isMoa) else null

    fun createScale(
        reticle: ReticleDefinition,
        lensMinPx: Float,
        gesture: Float = 1f
    ): ReticleScale? {
        if (!lensMinPx.isFinite() || lensMinPx <= 0f || !gesture.isFinite() || gesture <= 0f ||
            !reticle.currentMagnification.isFinite() || reticle.currentMagnification <= 0f ||
            !reticle.calibrationMagnification.isFinite() || reticle.calibrationMagnification <= 0f
        ) {
            return null
        }
        val isMoa = reticle.unit.isMoaFamily
        val markScale = lensMinPx / (if (isMoa) 80f else 26f) * gesture
        val physicalScale = markScale * reticle.zoomStadiaScale
        if (!markScale.isFinite() || markScale <= 0f || !physicalScale.isFinite() || physicalScale <= 0f) return null
        return ReticleScale(markScale, physicalScale, reticle.unit)
    }
}
