package com.eli.ballisticspec.data.scanner

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
class PerspectiveWarpUtilTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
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
