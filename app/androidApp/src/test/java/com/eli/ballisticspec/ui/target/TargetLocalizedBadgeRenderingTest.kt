package com.eli.ballisticspec.ui.target

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.*
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.ui.target.components.canvas.*
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files
import java.util.Locale

/** Actual overlay versus localized badge paint at fixed physical anchors. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1400dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetLocalizedBadgeRenderingTest {
    @get:Rule val rule = createComposeRule()
    private val localeTag = mutableStateOf("he")
    private val rtl = mutableStateOf(false)
    private val calibration = TargetCalibration(PointF(.1f,.1f), PointF(.6f,.1f), 10f, MeasurementUnit.CENTIMETERS)
    private fun result(moa: Float) = ShotGroupResult(1f, moa, .3f, 0f, 0f, 0f, 0f, 0, 0,
        turretIncrement = TurretIncrement.MOA_QUARTER, shotCount = 2, furthestShotIndexA = 0, furthestShotIndexB = 1)
    private fun group(id: String, y: Float, color: Long, moa: Float) = ShotGroup(id, id, color,
        aimPoint = PointF(.25f,y-.2f), impacts = persistentListOf(
            BulletImpact("a", PointF(.4f,y)), BulletImpact("b", PointF(.5f,y))), result = result(moa))
    @Test fun actualOverlayMultipleGroupsUsesResourcesAndUpdatesLocaleWithoutMovingPhysicalPaint() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Bitmap.createBitmap(400,400,Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
        val file = File(context.cacheDir,"localized-target.png")
        file.outputStream().use { source.compress(Bitmap.CompressFormat.PNG,100,it) }
        val groups = persistentListOf(group("Alpha",.5f,0xFFFF0000,1.234f),group("Beta",.9f,0xFF0000FF,2.345f))
        var loaded = false
        rule.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag(localeTag.value)) }
            val localized = context.createConfigurationContext(config)
            CompositionLocalProvider(LocalContext provides localized, LocalConfiguration provides config,
                LocalLayoutDirection provides if(rtl.value) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                MaterialTheme { Column {
                    Box(Modifier.size(400.dp)) { TargetCanvasOverlay(
                        TargetCanvasState(AnalysisMode.MARK_IMPACTS, calibration, groups, 0, persistentListOf(), null,
                            targetImageUri = Uri.fromFile(file).toString()), TargetCanvasScannerState(), TargetCanvasCallbacks(onAspectRatioMeasured = { loaded = true })) }
                    val measurer = rememberTextMeasurer()
                    val tertiary = MaterialTheme.colorScheme.tertiary
                    val secondary = MaterialTheme.colorScheme.secondary
                    val poa = groups.map { stringResource(R.string.poa_group_format,it.name) }
                    val es = groups.mapIndexed { index,_ -> stringResource(R.string.es_group_format,groups[index].name,if(index==0)1.23f else 2.35f) }
                    Canvas(Modifier.size(400.dp).testTag("localized-reference")) {
                        drawRect(Color.White)
                        drawPhysicalTargetGrid(source.asImageBitmap(),calibration,true,tertiary,1f)
                        // Include markers painted over the ES badge by the actual drawer.
                        // Explicit resource inputs remain independent of the Overlay caller.
                        drawShotGroupsOverlay(source.asImageBitmap(), false, groups,
                            groups.indices.map { ShotGroupBadgeLabels({ poa[it] }, { _ -> es[it] }) },
                            0, calibration, secondary, measurer)
                    }
                } }
            }
        }
        rule.waitUntil(10000) { loaded }
        rule.mainClock.advanceTimeBy(200); rule.waitForIdle()
        val first = check("he-ltr")
        rule.runOnIdle { localeTag.value="ar"; rtl.value=true }
        rule.waitForIdle()
        val second = check("ar-rtl")
        // Literal physical impact/aim/grid strips exclude text and the layout-aware sidebar.
        val a=first.toPixelMap(); val b=second.toPixelMap()
        fun physicalMask(c:Color):Int = when {
            c.red > .75f && c.red > c.green*1.5f && c.red > c.blue*1.5f -> 1
            c.blue > .75f && c.blue > c.green*1.5f && c.blue > c.red*1.5f -> 2
            maxOf(c.red,c.green,c.blue) < .7f -> 3
            else -> 0
        }
        for(y in listOf(120,200,280,360,390)) for(x in 20..300) {
            if(y==120 || y==280 || x in 155..205 || y==390)
                assertEquals("physical red/blue/grid occupancy $x,$y",physicalMask(a[x,y]),physicalMask(b[x,y]))
        }
    }
    // Public UI-boundary fixtures: these do not claim ordinary UI produces NaN.
    @Test fun hiddenBadgesSkipNonfiniteExtremeSpread() = assertSkippedSpread(showBadges = false)
    @Test fun scannerSkipsNonfiniteExtremeSpread() = assertSkippedSpread(scanner = true)
    @Test fun fewerThanTwoImpactsSkipNonfiniteExtremeSpread() = assertSkippedSpread(impactCount = 1)
    @Test fun invalidFurthestPairSkipsNonfiniteExtremeSpread() = assertSkippedSpread(pairB = 4)

    private fun assertSkippedSpread(showBadges: Boolean = true, scanner: Boolean = false,
        impactCount: Int = 2, pairB: Int = 1) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Bitmap.createBitmap(400,400,Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
        val file = File(context.cacheDir,"guard-target.png")
        file.outputStream().use { source.compress(Bitmap.CompressFormat.PNG,100,it) }
        val original = group("Alpha",.5f,0xFFFF0000,Float.NaN)
        val fixture = original.copy(
            impacts = kotlinx.collections.immutable.persistentListOf(*original.impacts.take(impactCount).toTypedArray()),
            result = original.result!!.copy(furthestShotIndexB = pairB))
        var loaded = false
        rule.setContent {
            MaterialTheme {
                Box(Modifier.size(400.dp)) { TargetCanvasOverlay(
                    TargetCanvasState(AnalysisMode.MARK_IMPACTS,calibration,persistentListOf(fixture),0,
                        persistentListOf(),null,targetImageUri=Uri.fromFile(file).toString(),
                        styling=TargetCanvasStyling(showImpactNumbersOnCanvas=showBadges)),
                    TargetCanvasScannerState(isScannerMode=scanner),
                    TargetCanvasCallbacks(onAspectRatioMeasured={loaded=true})) }
            }
        }
        rule.waitUntil(10000) { loaded }
        rule.mainClock.advanceTimeBy(200); rule.waitForIdle()
        val image = rule.onNodeWithTag("target-canvas-transform-state").captureToImage()
        assertEquals(400,image.width); assertEquals(400,image.height)
        // A successful bitmap draw is required, rather than merely composing Loading.
        assertEquals(Color.White,image.toPixelMap()[390,390])
    }
    private fun check(label:String):ImageBitmap {
        val actual=rule.onNodeWithTag("target-canvas-transform-state").captureToImage()
        val reference=rule.onNodeWithTag("localized-reference").captureToImage()
        val root = System.getenv("LOCALIZED_EXPORT_EVIDENCE")?.takeIf { it.isNotBlank() }?.let { baseDir ->
            File(baseDir, System.getenv("EXPORT_RUN")?.takeIf { it.isNotBlank() } ?: "default").apply { mkdirs() }
        } ?: Files.createTempDirectory("ballisticspec-localized-badge-").toFile()
        for((name,image) in listOf("actual" to actual,"reference" to reference)) File(root,"target-$label-$name.png").outputStream().use {
            image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it)
        }
        assertEquals(400,actual.width); assertEquals(400,actual.height)
        val a=actual.toPixelMap();val e=reference.toPixelMap()
        for(base in listOf(0,160)) for(region in listOf(intArrayOf(125,55+base,300,74+base),intArrayOf(110,167+base,250,185+base))) {
            var mismatch=0
            for(y in region[1] until region[3]) for(x in region[0] until region[2]) if(a[x,y]!=e[x,y]) mismatch++
            // At most two edge pixels differ from rasterization at different root origins.
            // A wrong localized word differs by hundreds of pixels in the frozen RED.
            assertTrue("$label localized badge native pixels at ${region.toList()}: $mismatch",mismatch <= 2)
        }
        return actual
    }
}
