package com.eli.testai.ui.target.components.canvas

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
class TargetCanvasBitmapDecoderTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `decodeTargetImageSafely returns non-null ImageBitmap for valid file URI`() {
        val testFile = File(context.cacheDir, "valid_test_target.jpg")
        val bitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        FileOutputStream(testFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }

        val decoded = decodeTargetImageSafely(context, "file://${testFile.absolutePath}", 0f)

        assertNotNull(decoded)
        assertEquals(200, decoded?.width)
        assertEquals(100, decoded?.height)
        testFile.delete()
    }

    @Test
    fun `decodeTargetImageSafely handles 90 degree rotation correctly`() {
        val testFile = File(context.cacheDir, "rotated_test_target.jpg")
        val bitmap = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        FileOutputStream(testFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }

        val decoded = decodeTargetImageSafely(context, "file://${testFile.absolutePath}", 90f)

        assertNotNull(decoded)
        // With 90 degree rotation, width and height swap
        assertEquals(100, decoded?.width)
        assertEquals(200, decoded?.height)
        testFile.delete()
    }

    @Test
    fun `decodeTargetImageSafely returns null for non-existent file URI`() {
        val nonExistentUri = "file://${context.cacheDir.absolutePath}/non_existent_file.jpg"
        val decoded = decodeTargetImageSafely(context, nonExistentUri, 0f)

        assertNull(decoded)
    }

    @Test
    fun `decodeTargetImageSafely returns null for empty zero-byte file`() {
        val emptyFile = File(context.cacheDir, "empty_zero_byte.jpg")
        emptyFile.createNewFile()

        val decoded = decodeTargetImageSafely(context, "file://${emptyFile.absolutePath}", 0f)

        assertNull(decoded)
        emptyFile.delete()
    }

    @Test
    fun `TargetBitmapState sealed hierarchy represents all four states accurately`() {
        val emptyState: TargetBitmapState = TargetBitmapState.Empty
        val loadingState: TargetBitmapState = TargetBitmapState.Loading
        val dummyBitmap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888).asImageBitmap()
        val successState: TargetBitmapState = TargetBitmapState.Success(dummyBitmap)
        val errorState: TargetBitmapState = TargetBitmapState.Error("Decode failed")

        assertTrue(emptyState is TargetBitmapState.Empty)
        assertTrue(loadingState is TargetBitmapState.Loading)
        assertTrue(successState is TargetBitmapState.Success)
        assertEquals(10, (successState as TargetBitmapState.Success).bitmap.width)
        assertTrue(errorState is TargetBitmapState.Error)
        assertEquals("Decode failed", (errorState as TargetBitmapState.Error).message)
    }
}
