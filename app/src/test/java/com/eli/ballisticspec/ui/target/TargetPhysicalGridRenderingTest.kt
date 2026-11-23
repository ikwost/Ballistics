package com.eli.ballisticspec.ui.target

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.components.canvas.drawPhysicalTargetGrid
import org.junit.Assert.*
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

/** Actual scaled drawer; literal screen probes do not reproduce grid arithmetic. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetPhysicalGridRenderingTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val name = TestName()

    private fun exact(length: Float = 100f) = TargetCalibration(
        referenceP1 = PointF(.25f,.25f), referenceP2 = PointF(.75f,.25f),
        referenceLength = length, unit = MeasurementUnit.CENTIMETERS)

    @Test fun finePhysicalSpacingIsHiddenAtZoomOne() = absent(render(exact(),1f))
    @Test fun exactTenScreenPixelSpacingIsVisibleAtZoomFive() {
        val image = render(exact(),5f)
        for (x in listOf(10,20,30,40)) redNear(image,x,213)
        blackAt(image,15,213)
    }
    @Test fun storedFloatNearThresholdRemainsHiddenAtZoomFive() = absent(render(
        exact(10f).copy(referenceP1=PointF(.15f,.2f),referenceP2=PointF(.2f,.2f)),5f))
    @Test fun missingBothReferencesHasNoPhysicalGrid() = absent(render(TargetCalibration(),1f))
    @Test fun oneReferenceHasNoPhysicalGrid() = absent(render(exact().copy(referenceP2=null),1f))
    @Test fun absentBitmapHasNoPhysicalGrid() = absent(render(exact(10f),1f,false))
    @Test fun coincidentReferencesHaveNoPhysicalGrid() = absent(render(exact().copy(referenceP2=PointF(.25f,.25f)),1f))
    @Test fun zeroLengthHasNoPhysicalGrid() = absent(render(exact(0f),1f))
    @Test fun nanLengthHasNoPhysicalGrid() = absent(render(exact(Float.NaN),1f))
    @Test fun infiniteLengthHasNoPhysicalGrid() = absent(render(exact(Float.POSITIVE_INFINITY),1f))
    @Test fun nonfiniteReferenceAlreadySuppressesDrawing() = absent(render(exact().copy(referenceP1=PointF(Float.NaN,.25f)),1f))
    @Test fun disabledGridRemainsAbsent() = absent(render(exact(10f),1f,show=false))
    @Test fun ordinaryTwentyPixelCalibrationKeepsPhysicalPeriod() {
        val image=render(exact(10f),1f)
        for (x in listOf(100,120,140,160)) redNear(image,x,213)
        blackAt(image,110,213)
    }
    @Test fun centimeterUnitUsesEightLocalPixelPeriod() {
        val image=render(exact(6.25f).copy(referenceP1=PointF(.125f,.25f),referenceP2=PointF(.25f,.25f)),2f)
        for (x in listOf(12,28,44,60)) redNear(image,x,213)
        blackAt(image,20,213)
    }
    @Test fun inchUnitUsesTwentyPointThreeTwoLocalPixelPeriod() {
        val image=render(exact(6.25f/2.54f).copy(referenceP1=PointF(.125f,.25f),referenceP2=PointF(.25f,.25f),unit=MeasurementUnit.INCHES),2f)
        for (x in listOf(22,63,103,144)) redNear(image,x,213)
        blackAt(image,42,213)
    }

    private fun render(calibration:TargetCalibration,zoom:Float,bitmap:Boolean=true,show:Boolean=true):ImageBitmap {
        val source=if(bitmap) ImageBitmap(1000,1000) else null
        var density=0f
        rule.setContent {
            density=LocalDensity.current.density
            Canvas(Modifier.size(400.dp).testTag("physical-grid")) {
                drawRect(Color.Black)
                scale(zoom,zoom,pivot=Offset(200f,200f)) {
                    drawPhysicalTargetGrid(source,calibration,show,Color.Red,zoom)
                }
            }
        }
        rule.waitForIdle()
        assertEquals(1f,density,0f)
        val image=rule.onNodeWithTag("physical-grid").captureToImage()
        assertEquals(400,image.width); assertEquals(400,image.height)
        val root=generateSequence(File(System.getProperty("user.dir")).absoluteFile){it.parentFile}
            .first{File(it,"settings.gradle.kts").isFile}
        val dir=System.getenv("LOCALIZED_EXPORT_EVIDENCE")?.let { File(it, System.getenv("EXPORT_RUN")).apply { mkdirs() } }
            ?: File(root,"build/test-evidence").apply { mkdirs() }
        val path=File(dir,"t15-native-green-${name.methodName}.png").toPath()
        Files.deleteIfExists(path)
        Files.newOutputStream(path,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE).use {
            assertTrue(image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
        }
        return image
    }
    private fun absent(image:ImageBitmap) {
        val pixels=image.toPixelMap()
        var red=0
        for(y in 0 until image.height) for(x in 0 until image.width) if(pixels[x,y].red>.1f) red++
        assertEquals("red pixels must be absent",0,red)
    }
    private fun redNear(image:ImageBitmap,x:Int,y:Int) {
        val pixels=image.toPixelMap()
        assertTrue("red line near literal $x,$y",(x-1..x+1).any { pixels[it,y].red>.1f })
    }
    private fun blackAt(image:ImageBitmap,x:Int,y:Int) {
        assertTrue("black gap at literal $x,$y",image.toPixelMap()[x,y].red<.02f)
    }
}
