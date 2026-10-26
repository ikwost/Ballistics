package com.eli.ballisticspec.ui.target

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.AnalysisMode
import com.eli.ballisticspec.core.model.BulletImpact
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.TargetCalibration
import com.eli.ballisticspec.ui.target.components.canvas.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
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

/** Real Overlay gestures after the photo has loaded and point state has changed. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w600dp-h1000dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TargetCanvasDragRegressionTest {
    @get:Rule val rule = createComposeRule()
    private lateinit var priorLocale: Locale
    private var image: File? = null
    private val state = mutableStateOf(TargetCanvasState(
        calibration = TargetCalibration(), groups = persistentListOf(group()),
        activeGroupIndex = 0, impacts = persistentListOf(), result = null,
        showTargetGrid = false
    ))
    private val callbacks = mutableStateOf(TargetCanvasCallbacks())
    private val canvas get() = rule.onNodeWithTag("target-canvas-transform-state", useUnmergedTree = true)

    @Before fun prepareLocale() { priorLocale = Locale.getDefault(); Locale.setDefault(Locale.US) }
    @After fun cleanup() { Locale.setDefault(priorLocale); image?.delete() }

    @Test fun newlyPlacedFirstCalibrationPointCanBeDragged() {
        mount(AnalysisMode.CALIBRATE_SCALE)
        tap(100f, 120f)
        assertPoint(PointF(.25f, .4f), state.value.calibration.referenceP1)
        drag(Offset(100f, 120f), Offset(180f, 160f))
        assertPoint(PointF(.45f, 160f / 300f), state.value.calibration.referenceP1)
    }

    @Test fun newlyPlacedSecondCalibrationPointCanBeDragged() {
        mount(AnalysisMode.CALIBRATE_SCALE)
        tap(100f, 120f); tap(260f, 220f)
        assertPoint(PointF(.65f, 220f / 300f), state.value.calibration.referenceP2)
        drag(Offset(260f, 220f), Offset(200f, 180f))
        assertPoint(PointF(.5f, .6f), state.value.calibration.referenceP2)
        assertPoint(PointF(.25f, .4f), state.value.calibration.referenceP1)
    }

    @Test fun newlyPlacedAimPointCanBeDragged() {
        mount(AnalysisMode.SET_AIM_POINT)
        tap(100f, 120f)
        assertPoint(PointF(.25f, .4f), state.value.groups.single().aimPoint)
        drag(Offset(100f, 120f), Offset(180f, 160f))
        assertPoint(PointF(.45f, 160f / 300f), state.value.groups.single().aimPoint)
    }

    @Test fun newlyMarkedImpactCanBeDraggedWithoutAddingAnotherImpact() {
        mount(AnalysisMode.MARK_IMPACTS)
        tap(100f, 120f)
        assertEquals(1, state.value.impacts.size)
        drag(Offset(100f, 120f), Offset(180f, 160f))
        assertEquals(1, state.value.impacts.size)
        assertPoint(PointF(.45f, 160f / 300f), state.value.impacts.single().offset)
    }

    @Test fun secondDragFindsPointAtItsUpdatedLocation() {
        state.value = state.value.copy(calibration = TargetCalibration(referenceP1 = PointF(.25f, .4f)))
        mount(AnalysisMode.CALIBRATE_SCALE)
        drag(Offset(100f, 120f), Offset(200f, 160f))
        assertPoint(PointF(.5f, 160f / 300f), state.value.calibration.referenceP1)
        drag(Offset(200f, 160f), Offset(280f, 200f))
        assertPoint(PointF(.7f, 200f / 300f), state.value.calibration.referenceP1)
    }

    @Test fun dragUsesCallbackReplacedAfterCanvasBecameInteractive() {
        state.value = state.value.copy(calibration = TargetCalibration(referenceP1 = PointF(.25f, .4f)))
        mount(AnalysisMode.CALIBRATE_SCALE)
        // Start pointerInput before replacing callbacks; an empty-area drag at
        // zoom 1 neither places a point nor changes the viewport.
        drag(Offset(260f, 220f), Offset(280f, 200f))
        var latestPosition: Offset? = null
        rule.runOnIdle {
            callbacks.value = callbacks.value.copy(onDragP1 = { latestPosition = it })
        }
        drag(Offset(100f, 120f), Offset(180f, 160f))
        assertNotNull("The current callback must receive the drag", latestPosition)
        assertEquals(.45f, latestPosition!!.x, .001f)
        assertEquals(160f / 300f, latestPosition!!.y, .001f)
        assertPoint(PointF(.25f, .4f), state.value.calibration.referenceP1)
    }

    private fun mount(mode: AnalysisMode) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = File.createTempFile("target-drag-", ".png", context.cacheDir)
        image = file
        val bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.WHITE)
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        bitmap.recycle()
        state.value = state.value.copy(mode = mode, targetImageUri = Uri.fromFile(file).toString())
        callbacks.value = TargetCanvasCallbacks(
            onTap = { offset ->
                val current = state.value
                val point = PointF(offset.x, offset.y)
                state.value = when (mode) {
                    AnalysisMode.CALIBRATE_SCALE -> current.copy(calibration =
                        if (current.calibration.referenceP1 == null) current.calibration.copy(referenceP1 = point)
                        else current.calibration.copy(referenceP2 = point))
                    AnalysisMode.SET_AIM_POINT -> current.copy(groups = persistentListOf(current.groups.single().copy(aimPoint = point)))
                    AnalysisMode.MARK_IMPACTS -> current.copy(impacts = current.impacts.toPersistentList().add(BulletImpact("impact-${current.impacts.size}", point)))
                }
            },
            onDragP1 = { offset -> state.value = state.value.copy(calibration = state.value.calibration.copy(referenceP1 = PointF(offset.x, offset.y))) },
            onDragP2 = { offset -> state.value = state.value.copy(calibration = state.value.calibration.copy(referenceP2 = PointF(offset.x, offset.y))) },
            onDragAimPoint = { offset -> state.value = state.value.copy(groups = persistentListOf(state.value.groups.single().copy(aimPoint = PointF(offset.x, offset.y)))) },
            onDragImpact = { index, offset -> state.value = state.value.copy(impacts = state.value.impacts.toPersistentList().set(index, state.value.impacts[index].copy(offset = PointF(offset.x, offset.y)))) }
        )
        rule.setContent {
            MaterialTheme {
                Box(Modifier.size(400.dp, 300.dp)) {
                    TargetCanvasOverlay(state.value, TargetCanvasScannerState(), callbacks.value)
                }
            }
        }
        val readyDescription = context.getString(
            if (mode == AnalysisMode.CALIBRATE_SCALE) com.eli.ballisticspec.core.common.R.string.cd_target_zoom_in
            else com.eli.ballisticspec.core.common.R.string.cd_target_undo_back
        )
        rule.waitUntil(10_000) {
            rule.onAllNodesWithContentDescription(readyDescription).fetchSemanticsNodes().isNotEmpty()
        }
        // Finish the photo's normal 180ms Crossfade before injecting input.
        rule.mainClock.advanceTimeBy(200)
        rule.waitForIdle()
        val bounds = canvas.fetchSemanticsNode().boundsInRoot
        assertEquals(400f, bounds.width, .001f)
        assertEquals(300f, bounds.height, .001f)
    }

    private fun tap(x: Float, y: Float) {
        canvas.performTouchInput { click(Offset(x, y)) }
        rule.waitForIdle()
    }

    private fun drag(from: Offset, to: Offset) {
        canvas.performTouchInput { down(from); moveTo(to); up() }
        rule.waitForIdle()
    }

    private fun assertPoint(expected: PointF, actual: PointF?) {
        assertNotNull("Expected a placed point", actual)
        assertEquals(expected.x, actual!!.x, .001f)
        assertEquals(expected.y, actual.y, .001f)
    }

    companion object {
        private fun group() = ShotGroup("group", "1", 0xFFFF0000)
    }
}
