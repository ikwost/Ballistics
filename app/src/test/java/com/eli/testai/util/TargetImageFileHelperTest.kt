package com.eli.testai.util

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.eli.testai.data.util.TargetImageFileHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TargetImageFileHelperTest {

    private lateinit var context: Context
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var helper: TargetImageFileHelper

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        helper = TargetImageFileHelper(context, testDispatcher)
    }

    @Test
    fun `createCameraTempUri returns pair of file and uri`() {
        io.mockk.mockkStatic(androidx.core.content.FileProvider::class)
        io.mockk.every { androidx.core.content.FileProvider.getUriForFile(any(), any(), any()) } returns Uri.parse("content://dummy")
        
        val pair = helper.createCameraTempUri()
        assertNotNull(pair)
        assertTrue(pair!!.first.name.startsWith("camera_target_"))
        assertTrue(pair.first.name.endsWith(".jpg"))
        assertEquals("content", pair.second.scheme)
        
        io.mockk.unmockkStatic(androidx.core.content.FileProvider::class)
    }

    @Test
    fun `deleteCacheFiles deletes existing files`() = runTest(testDispatcher) {
        val file1 = File(context.cacheDir, "test1.jpg").apply { createNewFile() }
        val file2 = File(context.cacheDir, "test2.jpg").apply { createNewFile() }

        assertTrue(file1.exists())
        assertTrue(file2.exists())

        helper.deleteCacheFiles(listOf(Uri.fromFile(file1).toString(), Uri.fromFile(file2).toString()))

        assertFalse(file1.exists())
        assertFalse(file2.exists())
    }

    @Test
    fun `copyUriToCacheFile copies content`() = runTest(testDispatcher) {
        val sourceFile = File(context.cacheDir, "source.jpg").apply {
            FileOutputStream(this).use { it.write("test data".toByteArray()) }
        }
        val sourceUri = Uri.fromFile(sourceFile)
        val resultUri = helper.copyUriToCacheFile(sourceUri, "test_prefix_")

        assertNotNull(resultUri)
        assertEquals("file", resultUri.scheme)
        val resultFile = File(resultUri.path!!)
        assertTrue(resultFile.exists())
        assertTrue(resultFile.name.startsWith("test_prefix_"))
        assertEquals("test data", resultFile.readText())
    }

    @Test
    fun `copyUriToCacheFile handles invalid uri gracefully`() = runTest(testDispatcher) {
        val nonExistentUri = Uri.parse("file:///non_existent_folder/fake_image.jpg")
        val resultUri = helper.copyUriToCacheFile(nonExistentUri, "test_prefix_")

        assertEquals(nonExistentUri, resultUri)
    }
}
