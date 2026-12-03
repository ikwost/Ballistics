package com.eli.ballisticspec.ui.target

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.components.canvas.*
import kotlinx.collections.immutable.persistentListOf
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale

/** Actual Overlay routes; read-only semantics observes its existing remembered transform. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetCanvasPanBoundaryTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var priorLocale: Locale
    private val files = mutableListOf<File>()
    private val size = mutableStateOf(IntSize(400, 300))
    private val uri = mutableStateOf<String?>(null)
    private val scanner = mutableStateOf(false)
    private var density = 0f
    private val node get() = rule.onNodeWithTag("target-canvas-transform-state", useUnmergedTree = true)

    @Before fun prepareLocale() { priorLocale = Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun cleanup() { Locale.setDefault(priorLocale); files.forEach { it.delete() } }

    @Test fun sidebarZoomOutClampsPanAtOneAndHalf() {
        mount(); preparePanned()
        zoomOut()
        assertTransform(1.5f, 100f, -75f)
    }

    @Test fun sidebarZoomOutToOneClearsPan() {
        mount(); preparePanned()
        zoomOut(); zoomOut()
        assertTransform(1f, 0f, 0f)
    }

    @Test fun resizedViewportClampsExistingPan() {
        mount(); preparePanned()
        rule.runOnIdle { size.value = IntSize(200, 100) }
        rule.waitForIdle()
        assertSize(200f, 100f)
        assertTransform(2f, 100f, -50f)
    }

    @Test fun initialLoadedCanvasHasIdentityTransform() {
        mount(); assertTransform(1f, 0f, 0f)
    }

    @Test fun zoomInKeepsAlreadyValidPan() {
        mount(); preparePanned(); zoomIn()
        assertTransform(2.5f, 180f, -140f)
    }

    @Test fun explicitResetRetainsExistingIdentityPolicy() {
        mount(); preparePanned()
        rule.onNodeWithContentDescription("Reset Zoom").performClick()
        rule.waitForIdle(); assertTransform(1f, 0f, 0f)
    }

    @Test fun changingPhotoRetainsExistingResetPolicy() {
        mount(); preparePanned()
        val other = imageFile()
        rule.runOnIdle { uri.value = Uri.fromFile(other).toString() }
        awaitLoaded(); assertTransform(1f, 0f, 0f)
    }

    @Test fun enteringScannerRetainsExistingResetPolicy() {
        mount(); preparePanned()
        rule.runOnIdle { scanner.value = true }
        rule.waitForIdle(); assertTransform(1f, 0f, 0f)
    }

    @Test fun existingSinglePointerGestureClampsAtCurrentZoomBounds() {
        mount(); zoomIn(); zoomIn(); assertTransform(2f, 0f, 0f)
        // Root physical delta (+240,-160) becomes local (+120,-80) at zoom2.
        node.performTouchInput { down(Offset(60f, 240f)); moveTo(Offset(300f, 80f)); up() }
        rule.waitForIdle(); assertTransform(2f, 200f, -150f)
    }

    private fun mount() {
        uri.value = Uri.fromFile(imageFile()).toString()
        rule.setContent {
            density = LocalDensity.current.density
            MaterialTheme {
                Box(Modifier.size(size.value.width.dp, size.value.height.dp)) {
                    TargetCanvasOverlay(
                        state = TargetCanvasState(mode = AnalysisMode.CALIBRATE_SCALE,
                            calibration = TargetCalibration(), groups = persistentListOf(),
                            activeGroupIndex = 0, impacts = persistentListOf(), result = null,
                            targetImageUri = uri.value, showTargetGrid = false),
                        scannerState = TargetCanvasScannerState(isScannerMode = scanner.value),
                        callbacks = TargetCanvasCallbacks()
                    )
                }
            }
        }
        awaitLoaded()
        assertEquals(1f, density, 0f)
        assertSize(400f, 300f)
        val bounds = node.fetchSemanticsNode().boundsInRoot
        assertEquals(400f, bounds.width, .001f); assertEquals(300f, bounds.height, .001f)
        println("T02_VIEWPORT density=$density bounds=$bounds")
    }

    private fun awaitLoaded() {
        rule.waitUntil(10_000) {
            rule.onAllNodesWithContentDescription("Zoom In").fetchSemanticsNodes().isNotEmpty()
        }
        // Complete the existing 180ms Crossfade; this is load preparation, not a defect wait.
        rule.mainClock.advanceTimeBy(200)
        rule.waitForIdle()
    }

    private fun preparePanned() {
        zoomIn(); zoomIn(); assertTransform(2f, 0f, 0f)
        // On the untransformed root, physical (+180,-140) maps to local (+90,-70).
        // The unchanged gesture factor2 therefore produces pan (+180,-140).
        // x remains below the right Sidebar hit region; no reference handles exist.
        node.performTouchInput { down(Offset(80f, 220f)); moveTo(Offset(260f, 80f)); up() }
        rule.waitForIdle(); assertTransform(2f, 180f, -140f)
    }

    private fun zoomIn() { rule.onNodeWithContentDescription("Zoom In").performClick(); rule.waitForIdle() }
    private fun zoomOut() { rule.onNodeWithContentDescription("Zoom Out").performClick(); rule.waitForIdle() }
    private fun value(name: String): Float = node.fetchSemanticsNode().config
        .first { it.key.name == name }.value as Float
    private fun assertSize(w: Float, h: Float) {
        assertEquals(w, value("TargetCanvasWidth"), .001f)
        assertEquals(h, value("TargetCanvasHeight"), .001f)
    }
    private fun assertTransform(z: Float, x: Float, y: Float) {
        println("T02_TRANSFORM zoom=${value("TargetCanvasZoom")} pan=${value("TargetCanvasPanX")},${value("TargetCanvasPanY")}")
        assertEquals(z, value("TargetCanvasZoom"), .001f)
        assertEquals(x, value("TargetCanvasPanX"), .001f)
        assertEquals(y, value("TargetCanvasPanY"), .001f)
    }
    private fun imageFile(): File {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = File.createTempFile("t02-photo-", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle(); files += file; return file
    }
}
