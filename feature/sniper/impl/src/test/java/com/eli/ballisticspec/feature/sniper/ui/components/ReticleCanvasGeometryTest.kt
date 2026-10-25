package com.eli.ballisticspec.feature.sniper.ui.components

import androidx.compose.ui.geometry.Offset
import com.eli.ballisticspec.core.model.*
import org.junit.Assert.*
import org.junit.Test

class ReticleCanvasGeometryTest {
    private fun reticle(mag: Float = 10f, ffp: Boolean = false, unit: AngularCorrectionUnit = AngularCorrectionUnit.MIL) =
        ReticleDefinition("test", "direct SFP fixture", ReticleType.MIL_DOT, unit = unit,
            isFirstFocalPlane = ffp, calibrationMagnification = 10f, currentMagnification = mag)
    private fun geometry(mag: Float = 10f, ffp: Boolean = false, unit: AngularCorrectionUnit = AngularCorrectionUnit.MIL,
        lens: Float = 260f, gesture: Float = 1f, pan: Offset = Offset.Zero) =
        requireNotNull(ReticleCanvasGeometry.create(reticle(mag, ffp, unit), lens, gesture, pan))
    private fun point(x: Float, y: Float, actual: Offset) {
        assertEquals(x, actual.x, .001f); assertEquals(y, actual.y, .001f)
    }
    private fun solution(elevationMil: Float = 5f, windageMil: Float = 2f) = SniperFiringSolution(
        elevationMil, elevationMil * 3.43775f, 0, 0f, 0f,
        windageMil, windageMil * 3.43775f, 0, 0f, 0f, 0,
        0f, 0f, 0f, 0f, 0f, 0f, TransonicState.SUPERSONIC)
    @Test fun sfpMarksStayFixedWhilePhysicalAnglesScaleAcrossMagnifications() {
        listOf(5f to 25f, 10f to 50f, 20f to 100f).forEach { (mag, expected) ->
            val g = geometry(mag)
            point(10f, 0f, g.mark(1f, 0f)); point(0f, expected, g.physical(0f, 5f))
            assertEquals(mag / 10f, g.physicalPixelsPerUnit / g.markPixelsPerUnit, 1e-5f)
        }
    }
    @Test fun ffpRelativePhysicalAndMarkScalesStayMatched() {
        listOf(5f, 10f, 20f).forEach { mag ->
            val g = geometry(mag, ffp = true)
            point(10f, 0f, g.mark(1f, 0f)); point(0f, 50f, g.physical(0f, 5f))
        }
    }
    @Test fun dialInterlockPrecedesSfpPhysicalProjection() { point(-5f, 20f, geometry(5f).hold(solution(), 1f, 1f)) }
    @Test fun leadIsSignedHoldComponentInEitherDirection() {
        point(-5f, 0f, requireNotNull(geometry(5f).lead(1f)))
        point(5f, 0f, requireNotNull(geometry(5f).lead(-1f)))
        assertNull(geometry().lead(.05f)); assertNull(geometry().lead(-.05f))
    }
    @Test fun moaConvertsPhysicalMilExactlyOnceAndUsesEightyUnitLens() {
        val g = geometry(5f, unit = AngularCorrectionUnit.MOA, lens = 800f)
        point(10f, 0f, g.mark(1f, 0f)); point(-17.18875f, 68.755f, g.hold(solution(), 1f, 1f))
        point(0f, 25f, g.physical(0f, 5f))
    }
    @Test fun moaOverlaysUseStoredMoaFieldsIndependentOfMilFields() {
        val s = solution(99f, -99f).copy(elevationMoa = 8f, windageMoaAvg = 6f)
        // 800px / 80 MOA at calibrated 10x; only dialed MIL converts once.
        point(-25.6225f, 45.6225f, geometry(unit = AngularCorrectionUnit.MOA, lens = 800f).hold(s, 1f, 1f))
        point(990f, 990f, geometry().hold(s, 0f, 0f))
    }
    @Test fun gestureScalesBothMappingsAndPanTranslatesBothEqually() {
        val g = geometry(5f, gesture = 2f, pan = Offset(7f, 11f))
        point(27f, 11f, g.mark(1f, 0f)); point(7f, 61f, g.physical(0f, 5f))
    }
    @Test fun targetApparentSizeUsesPhysicalScaleBeforeArtisticFloor() {
        assertEquals(20f, geometry(ffp = true).targetSizePx(100f, 500f), .001f)
        assertEquals(10f, geometry(5f).targetSizePx(100f, 500f), .001f)
    }
    @Test fun unsupportedOpticalInputsDoNotProduceValidMapping() {
        listOf(Float.NaN, Float.POSITIVE_INFINITY, 0f, -1f).forEach { bad ->
            assertNull(ReticleCanvasGeometry.create(reticle(bad), 260f))
            assertNull(ReticleCanvasGeometry.create(reticle().copy(calibrationMagnification = bad), 260f))
            assertNull(ReticleCanvasGeometry.create(reticle(), 260f, bad))
            assertNull(ReticleCanvasGeometry.create(reticle(), bad))
        }
        assertNull(ReticleCanvasGeometry.create(reticle(), 260f, center = Offset(Float.NaN, 0f)))
    }
}
