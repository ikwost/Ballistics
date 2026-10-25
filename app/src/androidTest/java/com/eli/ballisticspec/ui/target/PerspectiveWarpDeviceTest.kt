package com.eli.ballisticspec.ui.target

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.data.scanner.PerspectiveWarpUtil
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class PerspectiveWarpDeviceTest {

    @Test
    fun cyclicCornerOrderRendersExpectedQuadrantsOnAndroid() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val input = File.createTempFile("warp_device_input_", ".jpg", context.cacheDir)
        val pixels = IntArray(400 * 400) { index ->
            val x = index % 400
            val y = index / 400
            when {
                x < 200 && y < 200 -> Color.RED
                x >= 200 && y < 200 -> Color.GREEN
                x >= 200 -> Color.BLUE
                else -> Color.YELLOW
            }
        }
        val source = Bitmap.createBitmap(pixels, 400, 400, Bitmap.Config.ARGB_8888)
        try {
            FileOutputStream(input).use { out ->
                assertTrue(source.compress(Bitmap.CompressFormat.JPEG, 100, out))
            }
        } finally {
            source.recycle()
        }

        var output: File? = null
        try {
            val uri = PerspectiveWarpUtil.applyDocumentScan(
                context = context,
                sourceImageUri = input.toURI().toString(),
                quad = PerspectiveQuad(
                    PointF(380f, 20f), PointF(380f, 380f),
                    PointF(20f, 380f), PointF(20f, 20f)
                ),
                canvasWidth = 400f,
                canvasHeight = 400f
            )
            output = File(requireNotNull(uri.path))
            val cropped = requireNotNull(BitmapFactory.decodeFile(output.absolutePath))
            try {
                assertEquals(360, cropped.width)
                assertEquals(360, cropped.height)
                val samples = listOf(
                    Triple(20, 20, Color.GREEN),
                    Triple(340, 20, Color.BLUE),
                    Triple(340, 340, Color.YELLOW),
                    Triple(20, 340, Color.RED)
                )
                samples.forEach { (x, y, expected) ->
                    val actual = cropped.getPixel(x, y)
                    assertTrue("Pixel ($x, $y) expected $expected, got $actual",
                        abs(Color.red(actual) - Color.red(expected)) < 40 &&
                            abs(Color.green(actual) - Color.green(expected)) < 40 &&
                            abs(Color.blue(actual) - Color.blue(expected)) < 40)
                }
            } finally {
                cropped.recycle()
            }
        } finally {
            output?.delete()
            input.delete()
        }
    }
}
