package com.eli.ballisticspec.ui.sniper

import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.util.SniperBallisticsSolver
import com.eli.ballisticspec.feature.sniper.ui.components.ReticleCanvasView
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import kotlin.math.roundToInt
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Literal software-template paint probes; not official target dimensions or hardware optics. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WezTargetContourRenderingTest {
    @get:Rule val rule = createComposeRule()
    private val colors = lightColorScheme(surfaceContainerLowest = Color.Black,
        surfaceContainerHighest = Color.Red, tertiary = Color.Red)
    private fun solution() = SniperBallisticsSolver.solve(
        dragModel = DragModel.G7, ballisticCoefficient = .243f, bulletWeightGrains = 175f,
        calibratedMuzzleVelocityMps = 800f, powderTempSensitivityFpsPerF = 0f,
        totalSightHeightInches = 1.5f, zeroConditions = ZeroConditions(100f),
        currentAtmosphere = AtmosphericConditions.standardSeaLevel(),
        targetInput = SniperTargetInput(distanceMeters = 100f), windBracket = WindBracket())
        .copy(elevationMil = 0f, elevationMoa = 0f, windageMilAvg = 0f,
            windageMoaAvg = 0f, windageMilGust = 0f, windageMoaGust = 0f, movingTargetLeadMil = 0f)
    private fun reticle(target: TargetDimensions, probes: List<Triple<Int, Int, Boolean>>) {
        rule.mainClock.autoAdvance = false
        rule.setContent { MaterialTheme(colorScheme = colors) {
            ReticleCanvasView(ReticleDefinition("literal", "literal", ReticleType.MIL_DOT,
                unit = AngularCorrectionUnit.MIL, elements = emptyList()), solution(),
                modifier = Modifier.size(276.dp).testTag("literal_scope"),
                targetDistanceMeters = 100f, targetDimensions = target, showImpactMarker = false)
        } }
        rule.mainClock.advanceTimeByFrame(); rule.waitForIdle()
        val pixels = rule.onNodeWithTag("literal_scope").captureToImage().toPixelMap()
        assertEquals(276, pixels.width); assertEquals(276, pixels.height)
        println("W03_RETICLE outer=276x276 density=1 padding=8 lens=260 center=138 range_m=100 cm_scale=1 target=$target")
        val background = pixels[58, 58]
        for ((x, y, inside) in probes) {
            val actual = pixels[138 + x, 138 + y]
            assertEquals("literal reticle probe ($x,$y) target=$target", inside, actual != background)
        }
    }
    @Test fun reticleIpscNormalizedHead() = reticle(TargetDimensions(TargetGeometryType.IPSC_FULL_SILHOUETTE, 100f, 160f),
        listOf(Triple(25,-64,false), Triple(5,-64,true), Triple(40,-32,true)))
    @Test fun reticleNatoShouldersAndHead() = reticle(TargetDimensions(TargetGeometryType.NATO_E_TYPE, 80f, 160f),
        listOf(Triple(25,-64,false), Triple(5,-64,true), Triple(35,-48,false), Triple(25,-48,true)))
    @Test fun reticleEllipseUsesHeight() = reticle(TargetDimensions(TargetGeometryType.CIRCULAR_GONG,40f,80f,true), listOf(Triple(5,-30,true)))
    @Test fun reticleEllipseIgnoresLegacyFalseFlag() = reticle(TargetDimensions(TargetGeometryType.CIRCULAR_GONG,40f,80f,false), listOf(Triple(17,-30,false)))
    @Test fun reticleRectangleIgnoresLegacyTrueFlag() = reticle(TargetDimensions(TargetGeometryType.IPSC_A_ZONE,80f,80f,true), listOf(Triple(32,-32,true)))
    @Test fun reticleAspectProjectsWidth() = reticle(TargetDimensions(TargetGeometryType.CIRCULAR_GONG,80f,80f,true,60f), listOf(Triple(30,-10,false)))
    @Test fun reticlePositiveNinetySuppressesOverlay() = reticle(TargetDimensions(TargetGeometryType.CIRCULAR_GONG,80f,80f,true,90f), listOf(Triple(20,-10,false)))
    @Test fun reticleNegativeNinetySuppressesOverlay() = reticle(TargetDimensions(TargetGeometryType.CIRCULAR_GONG,80f,80f,true,-90f), listOf(Triple(20,-10,false)))
    @Test fun reticleNonfiniteAspectSuppressesOverlay() = reticle(TargetDimensions(TargetGeometryType.CIRCULAR_GONG,80f,80f,true,Float.NaN), listOf(Triple(20,-10,false)))
    private fun scatter(type: WezTargetSilhouette, probes: List<Triple<Float,Float,Boolean>>) {
        val empty = WezSimulationResult(hitsCount=0,hitProbabilityPercent=0f,dangerSpaceMeters=0f,
            primaryMissFactor="",elevationSpreadCm=0f,windageSpreadCm=0f)
        var requested: TargetDimensions? = null
        var actualDensity = Float.NaN
        rule.setContent {
            actualDensity = LocalDensity.current.density
            MaterialTheme(colorScheme = colors) { WezSimulationSheet(empty, { target, _ -> requested=target }, {}) }
        }
        rule.onNodeWithText(type.displayName).performScrollTo().performClick()
        rule.onNodeWithText("Run 1,000-Shot Monte Carlo WEZ").performScrollTo().performClick()
        assertEquals(type.type, requested!!.type)
        rule.onNodeWithTag("wez_target_plot").performScrollTo()
        rule.waitForIdle(); rule.mainClock.autoAdvance=false
        val pixels=rule.onNodeWithTag("wez_target_plot").captureToImage().toPixelMap()
        assertEquals("Scatter fixture density precondition", 2f, actualDensity, 0f)
        assertEquals("Scatter fixture height precondition", 440, pixels.height)
        assertTrue("Scatter fixture minimum dimension precondition", minOf(pixels.width,pixels.height) >= 440)
        val scale=minOf(pixels.width,pixels.height)/(maxOf(type.widthCm,type.heightCm).coerceAtLeast(40f)*2.2f)
        println("W03_SCATTER type=$type width=${pixels.width} height=${pixels.height} density=$actualDensity cm_scale=$scale")
        for ((x,y,inside) in probes) {
            val pixel=pixels[(pixels.width/2f+x*scale).roundToInt(),(pixels.height/2f-y*scale).roundToInt()]
            assertEquals("literal scatter ($x,$y) type=$type",inside,pixel==Color.Red)
        }
    }
    @Test @Config(qualifiers = "w400dp-xhdpi") fun scatterIpscHasHeadAndBody() = scatter(WezTargetSilhouette.IPSC_FULL,listOf(Triple(15f,30f,false),Triple(4f,30f,true),Triple(15f,10f,true)))
    @Test @Config(qualifiers = "w400dp-xhdpi") fun scatterNatoHasHeadAndTaper() = scatter(WezTargetSilhouette.NATO_E_TYPE,listOf(Triple(20f,42f,false),Triple(5f,42f,true),Triple(23f,30f,false),Triple(15f,30f,true)))
}
