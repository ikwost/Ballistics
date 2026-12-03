package com.eli.ballisticspec.ui.target

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.components.canvas.drawTouchPreviewIndicator
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.util.Locale
import kotlin.math.roundToInt

/** Literal actual-drawer probes; no mirrored crop/transform implementation in the fixture. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetLoupeEdgeRenderingTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val testName = TestName()
    private lateinit var priorLocale: Locale
    private val padding = intArrayOf(16, 18, 26)
    private val white = intArrayOf(255, 255, 255)
    private val blue = intArrayOf(0, 0, 255)
    @Before fun forceEnglish() { priorLocale = Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun restoreLocale() { Locale.setDefault(priorLocale) }

    @Test fun leftEdgeHasCenteredPadding() = paddingCase(10,300,Offset(8.666667f,260f),-34,70,-18,70)
    @Test fun rightEdgeHasCenteredPadding() = paddingCase(590,300,Offset(511.33334f,260f),34,70,18,70)
    @Test fun topEdgeHasCenteredPadding() = paddingCase(300,10,Offset(260f,8.666667f),70,-34,70,-18)
    @Test fun bottomEdgeHasCenteredPadding() = paddingCase(300,590,Offset(260f,511.33334f),70,34,70,18)
    @Test fun leftTouchedMarkerRemainsAtCrosshair() = markerCase(10,300,Offset(8.666667f,260f))
    @Test fun rightTouchedMarkerRemainsAtCrosshair() = markerCase(590,300,Offset(511.33334f,260f))
    @Test fun topTouchedMarkerRemainsAtCrosshair() = markerCase(300,10,Offset(260f,8.666667f))
    @Test fun bottomTouchedMarkerRemainsAtCrosshair() = markerCase(300,590,Offset(260f,511.33334f))
    @Test fun topLeftCornerHasCenteredPadding() = paddingCase(10,10,Offset(8.666667f,8.666667f),-34,-34,-18,-18)
    @Test fun bottomRightCornerHasCenteredPadding() = paddingCase(590,590,Offset(511.33334f,511.33334f),34,34,18,18)
    @Test fun topLeftCornerMarkerRemainsAtCrosshair() = markerCase(10,10,Offset(8.666667f,8.666667f))
    @Test fun bottomRightCornerMarkerRemainsAtCrosshair() = markerCase(590,590,Offset(511.33334f,511.33334f))
    @Test fun leftEdgeZoomTwoHasCenteredPadding() = paddingCase(10,300,Offset(8.666667f,260f),-60,70,-44,70,2f)
    @Test fun rightEdgeZoomTwoHasCenteredPadding() = paddingCase(590,300,Offset(511.33334f,260f),60,70,44,70,2f)
    @Test fun leftMarkerZoomTwoRemainsAtCrosshair() = markerCase(10,300,Offset(8.666667f,260f),2f)
    @Test fun rightMarkerZoomTwoRemainsAtCrosshair() = markerCase(590,300,Offset(511.33334f,260f),2f)
    @Test fun interiorMarkerHasExistingCenteredMapping() = markerCase(300,300,Offset(260f,260f))
    @Test fun narrowBitmapUsesCenteredHorizontalFit() = markerCase(150,300,Offset(260f,260f),width=300,height=600)
    @Test fun shortBitmapUsesTopAlignedFit() = markerCase(300,150,Offset(260f,130f),width=600,height=300)

    private fun paddingCase(x:Int,y:Int,touch:Offset,outX:Int,outY:Int,inX:Int,inY:Int,zoom:Float=1f) {
        val image=render(x,y,touch,zoom)
        color(image,260+outX,154+outY,padding)
        color(image,260+inX,154+inY,white)
    }
    private fun markerCase(x:Int,y:Int,touch:Offset,zoom:Float=1f,width:Int=600,height:Int=600) {
        val image=render(x,y,touch,zoom,width,height)
        for ((dx,dy) in listOf(-8 to -8,8 to -8,-8 to 8,8 to 8)) color(image,260+dx,154+dy,blue)
    }
    private fun render(x:Int,y:Int,touch:Offset,zoom:Float,width:Int=600,height:Int=600):androidx.compose.ui.graphics.ImageBitmap {
        val bitmap=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        // Exact frozen ten-by-ten marker [touch-5,touch+5), created once outside drawing.
        for (py in y-5 until y+5) for (px in x-5 until x+5) bitmap.setPixel(px,py,android.graphics.Color.BLUE)
        val source=bitmap.asImageBitmap()
        var density=0f
        rule.setContent {
            density=LocalDensity.current.density
            val measurer=rememberTextMeasurer()
            MaterialTheme {
                Canvas(Modifier.size(520.dp).testTag("actual-loupe")) {
                    drawRect(Color.Black)
                    drawTouchPreviewIndicator(activeTouchPos=touch,targetBitmap=source,
                        isScannerMode=true,mode=AnalysisMode.CALIBRATE_SCALE,
                        calibration=TargetCalibration(),groups=emptyList(),activeGroupIndex=0,
                        calibrationAccentColor=Color.Red,gridTertiaryColor=Color.Red,
                        textMeasurer=measurer,loupeCenterXOverride=260f,zoomScale=zoom,
                        showImpactNumbers=false)
                }
            }
        }
        rule.waitForIdle()
        assertEquals(1f,density,0f)
        val image=rule.onNodeWithTag("actual-loupe").captureToImage()
        assertEquals(520,image.width);assertEquals(520,image.height)
        println("T03_VIEWPORT density=$density capture=${image.width}x${image.height} bitmap=${width}x${height} touch=$touch zoom=$zoom")
        val root=generateSequence(File(System.getProperty("user.dir")).absoluteFile){it.parentFile}
            .first{File(it,"settings.gradle.kts").isFile}
        val directory=System.getenv("LOCALIZED_EXPORT_EVIDENCE")?.let { File(it, System.getenv("EXPORT_RUN")).apply { mkdirs() } }
            ?: File(root,"build/test-evidence").apply { mkdirs() }
        val path=File(directory,"t03-native-green-${testName.methodName}.png").toPath()
        Files.newOutputStream(path,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE).use {
            assertTrue(image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it))
        }
        return image
    }
    private fun color(image:androidx.compose.ui.graphics.ImageBitmap,x:Int,y:Int,expected:IntArray) {
        val c=image.toPixelMap()[x,y]
        val actual=intArrayOf((c.red*255).roundToInt(),(c.green*255).roundToInt(),(c.blue*255).roundToInt())
        println("T03_PIXEL $x,$y actual=${actual.toList()} expected=${expected.toList()}")
        for(i in 0..2) assertEquals("Pixel $x,$y channel$i",expected[i].toFloat(),actual[i].toFloat(),20f)
    }
}
