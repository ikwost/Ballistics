package com.eli.ballisticspec.data.scanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.graphics.BitmapFactory
import com.eli.ballisticspec.core.model.PointF
import com.eli.ballisticspec.domain.scanner.PerspectiveQuad
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class PerspectiveWarpExifOrientationTest {
    @Test
    fun exif1manual0() = runBlocking {
        assertOrientation(1, 0f, 400, 300, intArrayOf(Color.RED, Color.GREEN, Color.YELLOW, Color.BLUE))
    }

    @Test
    fun exif2manual0() = runBlocking {
        assertOrientation(2, 0f, 400, 300, intArrayOf(Color.GREEN, Color.RED, Color.BLUE, Color.YELLOW))
    }

    @Test
    fun exif3manual0() = runBlocking {
        assertOrientation(3, 0f, 400, 300, intArrayOf(Color.BLUE, Color.YELLOW, Color.GREEN, Color.RED))
    }

    @Test
    fun exif4manual0() = runBlocking {
        assertOrientation(4, 0f, 400, 300, intArrayOf(Color.YELLOW, Color.BLUE, Color.RED, Color.GREEN))
    }

    @Test
    fun exif5manual0() = runBlocking {
        assertOrientation(5, 0f, 300, 400, intArrayOf(Color.RED, Color.YELLOW, Color.GREEN, Color.BLUE))
    }

    @Test
    fun exif6manual0() = runBlocking {
        assertOrientation(6, 0f, 300, 400, intArrayOf(Color.YELLOW, Color.RED, Color.BLUE, Color.GREEN))
    }

    @Test
    fun exif7manual0() = runBlocking {
        assertOrientation(7, 0f, 300, 400, intArrayOf(Color.BLUE, Color.GREEN, Color.YELLOW, Color.RED))
    }

    @Test
    fun exif8manual0() = runBlocking {
        assertOrientation(8, 0f, 300, 400, intArrayOf(Color.GREEN, Color.BLUE, Color.RED, Color.YELLOW))
    }

    @Test
    fun exif1manual90() = runBlocking {
        assertOrientation(1, 90f, 300, 400, intArrayOf(Color.YELLOW, Color.RED, Color.BLUE, Color.GREEN))
    }

    @Test
    fun exif2manual90() = runBlocking {
        assertOrientation(2, 90f, 300, 400, intArrayOf(Color.BLUE, Color.GREEN, Color.YELLOW, Color.RED))
    }

    private suspend fun assertOrientation(orientation: Int, manual: Float, width: Int, height: Int, colors: IntArray) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = encodedSource(context, orientation)
        var output: File? = null
        try {
            val uri = PerspectiveWarpUtil.applyDocumentScan(context, source.toURI().toString(),
                PerspectiveQuad(PointF(0f, 0f), PointF(width.toFloat(), 0f),
                    PointF(width.toFloat(), height.toFloat()), PointF(0f, height.toFloat())),
                width.toFloat(), height.toFloat(), manual, false)
            output = File(requireNotNull(uri.path))
            val bitmap = requireNotNull(BitmapFactory.decodeFile(output.absolutePath))
            try { assertPixels(bitmap, width, height, colors) } finally { bitmap.recycle() }
        } finally { output?.delete(); source.delete() }
    }

    private fun encodedSource(context: Context, orientation: Int): File {
        val file = File.createTempFile("t13_exif_", ".jpg", context.cacheDir)
        val pixels = IntArray(400 * 300) { index ->
            val x = index % 400
            val y = index / 400
            when {
                y < 150 && x < 200 -> Color.RED
                y < 150 -> Color.GREEN
                x < 200 -> Color.YELLOW
                else -> Color.BLUE
            }
        }
        val bitmap = Bitmap.createBitmap(pixels, 400, 300, Bitmap.Config.ARGB_8888)
        try {
            FileOutputStream(file).use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)) }
        } finally {
            bitmap.recycle()
        }
        ExifInterface(file.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            saveAttributes()
        }
        assertEquals(orientation, ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0))
        return file
    }

    private fun assertPixels(bitmap: Bitmap, width: Int, height: Int, colors: IntArray) {
        println("T13 actualSdk=${android.os.Build.VERSION.SDK_INT} actualDimensions=${bitmap.width}x${bitmap.height} expected=${width}x${height}")
        assertEquals(width, bitmap.width)
        assertEquals(height, bitmap.height)
        val points = arrayOf(width / 4 to height / 4, 3 * width / 4 to height / 4,
            width / 4 to 3 * height / 4, 3 * width / 4 to 3 * height / 4)
        points.forEachIndexed { index, (x, y) ->
            val actual = bitmap.getPixel(x, y)
            val expected = colors[index]
            println("T13 quadrant=$index rgb=${Color.red(actual)},${Color.green(actual)},${Color.blue(actual)}")
            assertTrue("quadrant $index red", kotlin.math.abs(Color.red(actual) - Color.red(expected)) <= 40)
            assertTrue("quadrant $index green", kotlin.math.abs(Color.green(actual) - Color.green(expected)) <= 40)
            assertTrue("quadrant $index blue", kotlin.math.abs(Color.blue(actual) - Color.blue(expected)) <= 40)
        }
    }
}
