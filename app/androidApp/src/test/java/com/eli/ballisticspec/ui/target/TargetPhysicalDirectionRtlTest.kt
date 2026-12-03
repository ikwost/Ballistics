package com.eli.ballisticspec.ui.target

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.usecase.RotateTargetImageUseCase
import com.eli.ballisticspec.ui.target.components.*
import com.eli.ballisticspec.ui.target.components.canvas.TargetCanvasActionSidebar
import org.junit.Assert.*
import org.junit.Before
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import android.graphics.Bitmap
import org.junit.rules.TestName

/** Fixed nonmirrored reference glyphs test presentation, not turret click quantization. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetPhysicalDirectionRtlTest {
    @get:Rule val rule = createComposeRule()
    @get:Rule val testName=TestName()
    private lateinit var priorLocale:Locale
    @Before fun forceEnglish() { priorLocale=Locale.getDefault();Locale.setDefault(Locale.US) }
    @After fun restoreLocale() { Locale.setDefault(priorLocale) }
    private val scheme = darkColorScheme(primary=Color.Red, secondary=Color.Red,
        onSurfaceVariant=Color.Red, surface=Color.Black, surfaceVariant=Color.Black,
        surfaceContainer=Color.Black, surfaceContainerHigh=Color.Black,
        surfaceContainerHighest=Color.Black)

    @Test fun fullRightSevenKeepsPhysicalArrowInRtl() = fullArrow(TurretDirection.RIGHT, 7, Icons.Filled.ArrowForward)
    @Test fun fullLeftMinusSevenKeepsPhysicalArrowInRtl() = fullArrow(TurretDirection.LEFT, -7, Icons.Filled.ArrowBack)
    @Test fun clockwiseBadgeKeepsClockwiseShapeInRtl() = spin(true)
    @Test fun counterclockwiseBadgeKeepsExplicitOppositeShapeInRtl() = spin(false)
    @Test fun compactRightSevenKeepsPhysicalArrowInRtl() = compact(7, Icons.Filled.ArrowForward)
    @Test fun compactLeftMinusSevenKeepsPhysicalArrowInRtl() = compact(-7, Icons.Filled.ArrowBack)
    @Test fun upwardGlyphRemainsUnmirrored() = fullArrow(TurretDirection.UP, 7, Icons.Filled.ArrowUpward)
    @Test fun downwardGlyphRemainsUnmirrored() = fullArrow(TurretDirection.DOWN, -7, Icons.Filled.ArrowDownward)

    @Test fun noneStillConfirmsWithoutDirectionArrow() {
        var calls=0
        rule.setContent { MaterialTheme(colorScheme=scheme) {
            TurretDialTile("Wind", "Prescription", 0, TurretDirection.NONE, "NONE", "", "", Color.Red,
                modifier=Modifier.width(180.dp).testTag("tile"), onToggleConfirm={ calls++ })
        } }
        rule.onNodeWithContentDescription("NONE", useUnmergedTree=true).assertDoesNotExist()
        rule.onNodeWithTag("tile").performClick()
        assertEquals(1,calls)
    }

    @Test fun photoClockwiseGlyphMatchesCallbackInBothLayouts() {
        var calls=0
        var rotation=0f
        rule.setContent { MaterialTheme(colorScheme=scheme) { Row {
            for (direction in listOf(LayoutDirection.Ltr, LayoutDirection.Rtl)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    TargetCanvasActionSidebar(AnalysisMode.CALIBRATE_SCALE,ImageBitmap(1,1),1f,Offset.Zero,
                        {},{},{ calls++; rotation=RotateTargetImageUseCase()(rotation,TargetCalibration(),emptyList(),100f,100f).newRotationDegrees },{},{},{},{},
                        Modifier.testTag(direction.name))
                }
            }
            reference(Icons.Filled.RotateRight,24,48)
        } } }
        val candidates=rule.onAllNodes(hasClickAction() and hasContentDescription("Rotate",substring=true),useUnmergedTree=true)
        assertEquals(2,candidates.fetchSemanticsNodes().size)
        val expectedImage=capture(rule.onNodeWithTag("reference"),"reference",48)
        val expected=mask(expectedImage)
        asymmetric(expected,expectedImage.width)
        for (i in 0..1) {
            val actual=mask(capture(candidates[i],"actual-$i",48))
            candidates[i].performClick()
            assertEquals(i+1,calls)
            assertEquals(90f*(i+1),rotation,0f)
            equalMasks(expected,actual)
        }
    }

    @Test fun undoKeepsNavigationMirroringAndBackCallback() {
        var calls=0
        rule.setContent { MaterialTheme(colorScheme=scheme) { Row {
            for(direction in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    TargetCanvasActionSidebar(AnalysisMode.SET_AIM_POINT,ImageBitmap(1,1),1f,Offset.Zero,
                        {},{},{},{},{},{calls++},{},Modifier.testTag(direction.name))
                }
            }
        } } }
        val nodes=rule.onAllNodes(hasClickAction(),useUnmergedTree=true)
        assertEquals(2,nodes.fetchSemanticsNodes().size)
        val ltrImage=capture(nodes[0],"ltr",48)
        val ltr=mask(ltrImage);val rtl=mask(capture(nodes[1],"rtl",48))
        assertFalse("Navigation Undo must continue mirroring",ltr.contentEquals(rtl))
        equalMasks(mirror(ltr,ltrImage.width),rtl)
        nodes[1].performClick();assertEquals(1,calls)
    }

    @Test fun absentBitmapKeepsSidebarAbsent() {
        rule.setContent { MaterialTheme { TargetCanvasActionSidebar(AnalysisMode.CALIBRATE_SCALE,null,1f,Offset.Zero,
            {},{},{},{},{},{},{},Modifier.testTag("sidebar")) } }
        rule.onNodeWithTag("sidebar").assertDoesNotExist()
    }

    private fun fullArrow(direction:TurretDirection, clicks:Int, expected:ImageVector) {
        var calls=0
        rule.setContent { MaterialTheme(colorScheme=scheme) { Row {
            for(layout in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
                CompositionLocalProvider(LocalLayoutDirection provides layout) {
                    TurretDialTile("Wind", "Prescription", clicks,direction,direction.name,"","",Color.Red,
                        modifier=Modifier.width(180.dp).testTag(layout.name),onToggleConfirm={calls++})
                }
            }
            reference(expected,18,backdrop="full")
        } } }
        val referenceImage=capture(rule.onNodeWithTag("reference"),"reference",18)
        val target=mask(referenceImage)
        if(direction==TurretDirection.LEFT || direction==TurretDirection.RIGHT) asymmetric(target,referenceImage.width)
        for(layout in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
            val parent=hasAnyAncestor(hasTestTag(layout.name))
            rule.onNode(hasText("7") and parent,useUnmergedTree=true).assertExists()
            val actual=mask(capture(rule.onNode(hasContentDescription(direction.name) and parent,useUnmergedTree=true),layout.name,18))
            rule.onNodeWithTag(layout.name).performClick();assertEquals(if(layout==LayoutDirection.Ltr)1 else 2,calls)
            equalMasks(target,actual)
        }
    }

    private fun spin(clockwise:Boolean) {
        rule.setContent { MaterialTheme(colorScheme=scheme) { Row {
            for(layout in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
                CompositionLocalProvider(LocalLayoutDirection provides layout) {
                    TurretDialTile("Wind","Prescription",7,TurretDirection.RIGHT,"RIGHT","Turn","",Color.Red,
                        modifier=Modifier.width(180.dp).testTag(layout.name),isClockwise=clockwise)
                }
            }
            reference(Icons.Filled.RotateRight,11,backdrop="badge")
        } } }
        val referenceImage=capture(rule.onNodeWithTag("reference"),"reference",11)
        val raw=mask(referenceImage)
        asymmetric(raw,referenceImage.width)
        val target=if(clockwise)raw else mirror(raw,referenceImage.width)
        for(layout in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
            equalMasks(target,mask(capture(rule.onNode(hasTestTag("t17-turret-rotation") and hasAnyAncestor(hasTestTag(layout.name)),useUnmergedTree=true),layout.name,11)))
        }
    }

    private fun compact(clicks:Int,expected:ImageVector) {
        rule.setContent { MaterialTheme(colorScheme=scheme) { Column {
            for(layout in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
                CompositionLocalProvider(LocalLayoutDirection provides layout) {
                    TargetGroupStatsCard(TargetCalibration(),null,
                        ShotGroupResult(1f,1f,1f,0f,0f,0f,0f,0,clicks, null,TurretIncrement.MOA_QUARTER,3,0,1),
                        Modifier.width(500.dp).testTag(layout.name))
                }
            }
            reference(expected,12,backdrop="compact")
        } } }
        val referenceImage=capture(rule.onNodeWithTag("reference"),"reference",12)
        val target=mask(referenceImage)
        asymmetric(target,referenceImage.width)
        for(layout in listOf(LayoutDirection.Ltr,LayoutDirection.Rtl)) {
            equalMasks(target,mask(capture(rule.onNode(hasTestTag("t17-compact-wind") and hasAnyAncestor(hasTestTag(layout.name)),useUnmergedTree=true),layout.name,12)))
        }
    }

    @androidx.compose.runtime.Composable
    private fun reference(vector:ImageVector,size:Int,outer:Int=size,backdrop:String="sidebar") {
        assertEquals("Measured Compose density",2f,LocalDensity.current.density,0f)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when(backdrop) {
                "full" -> Surface(color=MaterialTheme.colorScheme.surfaceContainerHigh,tonalElevation=2.dp) {
                    Box(Modifier.size(28.dp).background(Color.Red.copy(alpha=.18f),CircleShape),contentAlignment=Alignment.Center) {
                        Icon(vector,null,tint=Color.Red,modifier=Modifier.size(size.dp).testTag("reference"))
                    }
                }
                "badge" -> Surface(color=MaterialTheme.colorScheme.surfaceContainerHigh,tonalElevation=2.dp) {
                    Surface(color=MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha=.5f)) {
                        Icon(vector,null,tint=Color.Red,modifier=Modifier.size(size.dp).testTag("reference"))
                    }
                }
                "compact" -> Surface(color=MaterialTheme.colorScheme.surfaceContainerHigh,tonalElevation=0.dp) {
                    Surface(color=MaterialTheme.colorScheme.secondary.copy(alpha=.12f)) {
                        Icon(vector,null,tint=Color.Red,modifier=Modifier.size(size.dp).testTag("reference"))
                    }
                }
                else -> Box(Modifier.size(outer.dp).background(Color.Black).testTag("reference"),contentAlignment=Alignment.Center) {
                    Icon(vector,null,tint=Color.Red,modifier=Modifier.size(size.dp))
                }
            }
        }
    }
    private fun mask(image:ImageBitmap):BooleanArray {
        val pixels=image.toPixelMap()
        return BooleanArray(image.width*image.height) { i ->
            val color=pixels[i%image.width,i/image.width]
            color.red>.65f && color.green<.25f && color.blue<.25f
        }.also { assertTrue("Actual glyph must contain at least 8 red pixels",it.count { p->p }>=8) }
    }
    private fun capture(node:SemanticsNodeInteraction,leaf:String,expectedDp:Int):ImageBitmap {
        val image=node.captureToImage()
        val root=generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
            .first { File(it,"settings.gradle.kts").isFile }
        val directory=System.getenv("LOCALIZED_EXPORT_EVIDENCE")?.let { File(it, System.getenv("EXPORT_RUN")).apply { mkdirs() } }
            ?: File(root,"build/test-evidence").apply { mkdirs() }
        val path=File(directory,"t17-native-green-${testName.methodName}-$leaf.png").toPath()
        Files.newOutputStream(path,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.WRITE).use {
            check(image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it))
        }
        val pixels=image.toPixelMap()
        val count=(0 until image.width*image.height).count { i ->
            val c=pixels[i%image.width,i/image.width];c.red>.65f && c.green<.25f && c.blue<.25f
        }
        println("T17_CAPTURE ${testName.methodName}/$leaf ${image.width}x${image.height} red=$count")
        assertEquals("Measured capture width at density2",expectedDp*2,image.width)
        assertEquals("Measured capture height at density2",expectedDp*2,image.height)
        return image
    }
    private fun asymmetric(data:BooleanArray,width:Int) {
        val reflected=mirror(data,width)
        assertTrue("Fixed asymmetric reference must distinguish its horizontal mirror",data.indices.count { data[it]!=reflected[it] }>2)
    }
    private fun mirror(data:BooleanArray,width:Int)=BooleanArray(data.size) { i -> data[(i/width)*width+width-1-i%width] }
    private fun equalMasks(expected:BooleanArray,actual:BooleanArray) {
        assertEquals("Measured icon capture size",expected.size,actual.size)
        val mismatch=expected.indices.count { expected[it]!=actual[it] }
        assertTrue("Physical glyph mismatch: $mismatch / ${expected.size}",mismatch<=2)
    }
}
