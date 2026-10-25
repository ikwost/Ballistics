package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.geometry.Offset
import com.eli.ballisticspec.core.model.AngularCorrectionUnit
import com.eli.ballisticspec.core.model.ReticleDefinition
import com.eli.ballisticspec.core.model.SniperFiringSolution
import kotlin.math.abs

/** Internal mapping shared by actual Canvas marks and physical overlays. */
internal data class ReticleCanvasGeometry(
    val center: Offset,
    val markPixelsPerUnit: Float,
    val physicalPixelsPerUnit: Float,
    val isMoa: Boolean
) {
    fun mark(x: Float, y: Float) = center + Offset(x * markPixelsPerUnit, y * markPixelsPerUnit)
    fun physical(x: Float, y: Float) = center + Offset(x * physicalPixelsPerUnit, y * physicalPixelsPerUnit)
    fun milUnits(mil: Float) = if (isMoa) mil * 3.43775f else mil
    fun hold(solution: SniperFiringSolution, dialElevationMil: Float, dialWindageMil: Float): Offset {
        val elevation = if (isMoa) solution.elevationMoa else solution.elevationMil
        val windage = if (isMoa) solution.windageMoaAvg else solution.windageMilAvg
        return physical(-windage + milUnits(dialWindageMil), elevation - milUnits(dialElevationMil))
    }
    fun targetSizePx(sizeCm: Float, rangeM: Float) = milUnits(sizeCm * 10f / rangeM) * physicalPixelsPerUnit
    fun lead(leadMil: Float): Offset? = if (leadMil > .05f) physical(milUnits(leadMil), 0f) else null
    companion object {
        fun create(reticle: ReticleDefinition, lensMinPx: Float, gesture: Float = 1f,
            center: Offset = Offset.Zero): ReticleCanvasGeometry? {
            val isMoa = reticle.unit == AngularCorrectionUnit.MOA
            val scale = lensMinPx / (if (isMoa) 80f else 26f) * reticle.zoomStadiaScale * gesture
            return ReticleCanvasGeometry(center, scale, scale, isMoa)
        }
    }
}
