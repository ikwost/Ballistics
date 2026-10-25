package com.eli.ballisticspec.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PerspectiveWarpUtilTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    private val a = PointF(20f, 20f)
    private val b = PointF(380f, 20f)
    private val c = PointF(380f, 380f)
    private val d = PointF(20f, 380f)

    private fun quad(p0: PointF, p1: PointF, p2: PointF, p3: PointF) =
        PerspectiveQuad(p0, p1, p2, p3)

    private fun patternedSource(): File {
        val file = File(context.cacheDir, "perspective_geometry_source.jpg")
        val colors = intArrayOf(Color.RED, Color.GREEN, Color.YELLOW, Color.BLUE)
        val pixels = IntArray(400 * 400) { index ->
            val x = index % 400
            val y = index / 400
            colors[(if (y >= 200) 2 else 0) + (if (x >= 200) 1 else 0)]
        }
        val bitmap = Bitmap.createBitmap(pixels, 400, 400, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out) }
        bitmap.recycle()
        return file
    }

    private suspend fun assertInvalidScan(
        source: File,
        candidate: PerspectiveQuad,
        canvasWidth: Float = 400f,
        canvasHeight: Float = 400f,
        rotation: Float = 0f
    ) {
        val before = context.cacheDir.listFiles()?.map { it.name }?.toSet().orEmpty()
        try {
            PerspectiveWarpUtil.applyDocumentScan(
                context, source.toURI().toString(), candidate,
                canvasWidth, canvasHeight, rotation, false
            )
            fail("Invalid crop must not be exported: $candidate")
        } catch (_: IllegalArgumentException) {
            assertEquals(before, context.cacheDir.listFiles()?.map { it.name }?.toSet().orEmpty())
        } finally {
            context.cacheDir.listFiles()?.filter { it.name.startsWith("camscanner_") && it.name !in before }
                ?.forEach { it.delete() }
        }
    }

    private fun assertMappedCorners(
        candidate: PerspectiveQuad,
        canvasWidth: Float,
        expectedWidth: Int,
        expectedHeight: Int
    ) {
        val mappedQuad = PerspectiveWarpUtil.canvasToBitmapQuad(
            candidate, canvasWidth, 400f, 400, 400
        )
        val plan = PerspectiveWarpUtil.createWarpPlan(mappedQuad)
        assertEquals(expectedWidth, plan.width)
        assertEquals(expectedHeight, plan.height)
        val actual = floatArrayOf(
            mappedQuad.topLeft.x, mappedQuad.topLeft.y,
            mappedQuad.topRight.x, mappedQuad.topRight.y,
            mappedQuad.bottomRight.x, mappedQuad.bottomRight.y,
            mappedQuad.bottomLeft.x, mappedQuad.bottomLeft.y
        )
        plan.matrix.mapPoints(actual)
        val expected = floatArrayOf(
            0f, 0f, expectedWidth.toFloat(), 0f,
            expectedWidth.toFloat(), expectedHeight.toFloat(), 0f, expectedHeight.toFloat()
        )
        actual.indices.forEach { index -> assertEquals(expected[index], actual[index], 1f) }
    }

    @Test
    fun createWarpPlan_mapsTrapezoidInteriorToIndependentProjectiveReference() {
        // A symmetric trapezoid narrows from 200 px at y=0 to 100 px at y=100.
        // Its independent inverse projection is outputY = 111*y/(200-y).
        val plan = PerspectiveWarpUtil.createWarpPlan(quad(
            PointF(0f, 0f), PointF(200f, 0f),
            PointF(150f, 100f), PointF(50f, 100f)
        ))
        assertEquals(200, plan.width)
        assertEquals(111, plan.height)
        val center = floatArrayOf(100f, 50f)
        plan.matrix.mapPoints(center)
        assertEquals(100f, center[0], 0.5f)
        assertEquals(37f, center[1], 0.5f)
    }

    @Test
    fun applyDocumentScan_rejectsDegenerateAndCrossedQuadsBeforeExport() = runTest {
        val source = patternedSource()
        try {
            listOf(
                quad(a, a, c, d),
                quad(PointF(20f, 20f), PointF(140f, 140f), PointF(260f, 260f), PointF(380f, 380f)),
                quad(a, c, b, d),
                quad(a, b, PointF(150f, 150f), d),
                quad(PointF(450f, 20f), PointF(480f, 20f), PointF(480f, 380f), PointF(450f, 380f))
            ).forEach { assertInvalidScan(source, it) }
        } finally { source.delete() }
    }

    @Test
    fun applyDocumentScan_rejectsNonfiniteCoordinatesDimensionsAndRotation() = runTest {
        val source = patternedSource()
        try {
            listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY).forEach { invalid ->
                assertInvalidScan(source, quad(PointF(invalid, 20f), b, c, d))
                assertInvalidScan(source, quad(PointF(20f, invalid), b, c, d))
                assertInvalidScan(source, quad(a, PointF(invalid, 20f), c, d))
                assertInvalidScan(source, quad(a, b, PointF(380f, invalid), d))
                assertInvalidScan(source, quad(a, b, c, PointF(invalid, 380f)))
                assertInvalidScan(source, quad(a, b, c, d), canvasWidth = invalid)
                assertInvalidScan(source, quad(a, b, c, d), canvasHeight = invalid)
                assertInvalidScan(source, quad(a, b, c, d), rotation = invalid)
            }
            assertInvalidScan(source, quad(a, b, c, d), canvasWidth = 0f)
            assertInvalidScan(source, quad(a, b, c, d), canvasHeight = -1f)
        } finally { source.delete() }
    }

    @Test
    fun applyDocumentScan_keepsPositiveSubpixelQuadUnderExistingRasterPolicy() = runTest {
        val source = patternedSource()
        try {
            val uri = PerspectiveWarpUtil.applyDocumentScan(
                context, source.toURI().toString(),
                quad(PointF(20f, 20f), PointF(20.25f, 20f),
                    PointF(20.25f, 20.25f), PointF(20f, 20.25f)),
                400f, 400f, applyMagicColor = false
            )
            val output = File(uri.path!!)
            val bitmap = BitmapFactory.decodeFile(output.absolutePath)
            try {
                assertEquals(100, bitmap.width)
                assertEquals(100, bitmap.height)
            } finally {
                bitmap.recycle()
                output.delete()
            }
        } finally { source.delete() }
    }

    @Test
    fun applyDocumentScan_preservesOrderedCyclicAndReverseCorners() = runTest {
        val source = patternedSource()
        try {
            val decodedSource = BitmapFactory.decodeFile(source.absolutePath)
            try {
                assertTrue(Color.green(decodedSource.getPixel(360, 40)) > 180)
                assertTrue(Color.blue(decodedSource.getPixel(360, 360)) > 180)
            } finally { decodedSource.recycle() }
            listOf(
                quad(b, c, d, a),
                quad(a, d, c, b)
            ).forEach { candidate ->
                assertMappedCorners(candidate, 400f, 360, 360)
                val uri = PerspectiveWarpUtil.applyDocumentScan(
                    context, source.toURI().toString(), candidate, 400f, 400f, applyMagicColor = false
                )
                val output = File(uri.path!!)
                val bitmap = BitmapFactory.decodeFile(output.absolutePath)
                try {
                    assertEquals(360, bitmap.width)
                    assertEquals(360, bitmap.height)
                    val expectedColors = if (candidate.topLeft == b) {
                        listOf(Color.GREEN, Color.BLUE, Color.YELLOW, Color.RED)
                    } else {
                        listOf(Color.RED, Color.YELLOW, Color.BLUE, Color.GREEN)
                    }
                    val positions = listOf(20 to 20, 340 to 20, 340 to 340, 20 to 340)
                    positions.forEachIndexed { index, (x, y) ->
                        val actual = bitmap.getPixel(x, y)
                        val wanted = expectedColors[index]
                        assertTrue("Ordered corner $index color mismatch",
                            kotlin.math.abs(Color.red(actual) - Color.red(wanted)) < 40 &&
                                kotlin.math.abs(Color.green(actual) - Color.green(wanted)) < 40 &&
                                kotlin.math.abs(Color.blue(actual) - Color.blue(wanted)) < 40)
                    }
                } finally {
                    bitmap.recycle()
                    output.delete()
                }
            }
        } finally { source.delete() }
    }

    @Test
    fun applyDocumentScan_preservesClippingAndLetterboxMapping() = runTest {
        val source = patternedSource()
        try {
            listOf(
                Triple(quad(PointF(-20f, -20f), PointF(420f, -20f), PointF(420f, 420f), PointF(-20f, 420f)), 400f, 400 to 400),
                Triple(quad(PointF(110f, 20f), PointF(490f, 20f), PointF(490f, 380f), PointF(110f, 380f)), 600f, 380 to 360)
            ).forEach { (candidate, width, dimensions) ->
                assertMappedCorners(candidate, width, dimensions.first, dimensions.second)
                val uri = PerspectiveWarpUtil.applyDocumentScan(
                    context, source.toURI().toString(), candidate, width, 400f, applyMagicColor = false
                )
                val output = File(uri.path!!)
                val bitmap = BitmapFactory.decodeFile(output.absolutePath)
                try {
                    assertEquals(dimensions.first, bitmap.width)
                    assertEquals(dimensions.second, bitmap.height)
                } finally {
                    bitmap.recycle()
                    output.delete()
                }
            }
        } finally { source.delete() }
    }

    @Test
    fun canvasToBitmapQuad_scalesAndOffsetsPointsCorrectly() {
        val quad = PerspectiveQuad(
            topLeft = PointF(100f, 0f),
            topRight = PointF(900f, 0f),
            bottomRight = PointF(900f, 800f),
            bottomLeft = PointF(100f, 800f)
        )

        val bitmapQuad = PerspectiveWarpUtil.canvasToBitmapQuad(
            quad = quad,
            canvasWidth = 1000f,
            canvasHeight = 800f,
            bitmapWidth = 800,
            bitmapHeight = 800
        )

        assertNotNull(bitmapQuad)
        assertTrue(bitmapQuad.topLeft.x >= 0f)
        assertTrue(bitmapQuad.topRight.x <= 800f)
        assertEquals(0f, bitmapQuad.topLeft.y, 0.01f)
        assertEquals(800f, bitmapQuad.bottomLeft.y, 0.01f)
    }

    @Test
    fun applyDocumentScan_warpsAndSavesOutputJpg() = runTest {
        // Create a dummy test image
        val testFile = File(context.cacheDir, "test_input_image.jpg")
        val sampleBitmap = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        FileOutputStream(testFile).use { out ->
            sampleBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        sampleBitmap.recycle()

        val quad = PerspectiveQuad(
            topLeft = PointF(20f, 20f),
            topRight = PointF(380f, 20f),
            bottomRight = PointF(380f, 380f),
            bottomLeft = PointF(20f, 380f)
        )

        val outputUri = PerspectiveWarpUtil.applyDocumentScan(
            context = context,
            sourceImageUri = testFile.toURI().toString(),
            quad = quad,
            canvasWidth = 400f,
            canvasHeight = 400f,
            applyMagicColor = false
        )

        assertNotNull(outputUri)
        val outputFile = File(outputUri.path!!)
        assertTrue(outputFile.exists())
        assertTrue(outputFile.length() > 0L)
        assertTrue(outputFile.name.startsWith("camscanner_"))
        assertTrue(outputFile.name.endsWith(".jpg"))

        // Cleanup
        testFile.delete()
        outputFile.delete()
    }

    @Test
    fun applyDocumentScan_withRotationDegrees_warpsRotatedImageSuccessfully() = runTest {
        val testFile = File(context.cacheDir, "test_input_rotated.jpg")
        val sampleBitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
        FileOutputStream(testFile).use { out ->
            sampleBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        sampleBitmap.recycle()

        val quad = PerspectiveQuad(
            topLeft = PointF(10f, 10f),
            topRight = PointF(290f, 10f),
            bottomRight = PointF(290f, 390f),
            bottomLeft = PointF(10f, 390f)
        )

        val outputUri = PerspectiveWarpUtil.applyDocumentScan(
            context = context,
            sourceImageUri = testFile.toURI().toString(),
            quad = quad,
            canvasWidth = 300f,
            canvasHeight = 400f,
            imageRotationDegrees = 90f,
            applyMagicColor = false
        )

        assertNotNull(outputUri)
        val outputFile = File(outputUri.path!!)
        assertTrue(outputFile.exists())
        assertTrue(outputFile.length() > 0L)

        // Cleanup
        testFile.delete()
        outputFile.delete()
    }
}
