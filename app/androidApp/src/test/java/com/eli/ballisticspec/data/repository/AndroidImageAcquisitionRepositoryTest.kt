package com.eli.ballisticspec.data.repository

import android.content.Context
import android.content.ContextWrapper
import android.content.ContentResolver
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidImageAcquisitionRepositoryTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val dispatcher = UnconfinedTestDispatcher()
    private fun repository(ctx: Context = context) = AndroidImageAcquisitionRepository(TargetImageFileHelper(ctx, dispatcher))
    private fun source(bytes: ByteArray) = File.createTempFile("acquisition_source_", ".jpg", context.cacheDir).apply { writeBytes(bytes) }

    @Before fun clearFileProviderCache() = resetFileProviderPathCache()

    @After fun resetFileProviderCache() = resetFileProviderPathCache()

    private fun resetFileProviderPathCache() {
        val field = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val cache = field.get(null) as MutableMap<*, *>
        synchronized(cache) { cache.clear() }
    }

    @Test fun fileCopyPreservesActualBytesAndRequestedPrefix() = runTest(dispatcher) {
        val bytes = byteArrayOf(0, 1, 127, -1, 42)
        val file = source(bytes)
        val result = repository().copyUriToCache(Uri.fromFile(file).toString(), "profile_photo_")
        val cached = File(Uri.parse(result).path!!)
        assertNotEquals(Uri.fromFile(file).toString(), result)
        assertEquals("file", Uri.parse(result).scheme)
        assertTrue(cached.name.startsWith("profile_photo_"))
        assertArrayEquals(bytes, cached.readBytes())
        assertArrayEquals(bytes, file.readBytes())
    }

    @Test fun contentProviderCopyReadsRealBytesWithDefaultPrefix() = runTest(dispatcher) {
        assumeTrue("Real AndroidX FileProvider requires POSIX canonical paths; Android device verification remains NOT_RUN", File.separatorChar == '/')
        val bytes = byteArrayOf(13, 10, 0, -128, 7)
        val file = source(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val result = repository().copyUriToCache(uri.toString())
        assertEquals("file", Uri.parse(result).scheme)
        val cached = File(Uri.parse(result).path!!)
        assertTrue(cached.name.startsWith("target_photo_"))
        assertArrayEquals(bytes, cached.readBytes())
    }

    @Test fun fileFallbackSurvivesAllResolverFailures() = runTest(dispatcher) {
        val resolver = mockk<ContentResolver>()
        every { resolver.openInputStream(any()) } throws SecurityException("stream")
        every { resolver.openFileDescriptor(any(), any()) } throws SecurityException("descriptor")
        every { resolver.openAssetFileDescriptor(any(), any()) } throws SecurityException("asset")
        val ctx = object : ContextWrapper(context) { override fun getContentResolver() = resolver }
        val file = source(byteArrayOf(9, 0, 8))
        val result = repository(ctx).copyUriToCache(Uri.fromFile(file).toString(), "scanned_target_")
        val cached = File(Uri.parse(result).path!!)
        assertTrue(cached.name.startsWith("scanned_target_"))
        assertArrayEquals(file.readBytes(), cached.readBytes())
    }

    @Test fun emptyImageReturnsOriginalUriAndRetainsSource() = runTest(dispatcher) {
        val file = source(byteArrayOf())
        val uri = Uri.fromFile(file).toString()
        assertEquals(uri, repository().copyUriToCache(uri))
        assertTrue(file.exists())
        assertEquals(0L, file.length())
    }

    @Test fun unreadableAndEmptySourcesReturnExactOriginalStrings() = runTest(dispatcher) {
        for (uri in listOf("", "content://missing.acquisition/original%20name", "file:///missing-acquisition/image.jpg")) {
            assertEquals(uri, repository().copyUriToCache(uri))
        }
    }

    @Test fun cameraReturnsSeparateLocalAndRealProviderUrisWithoutCreatingBytes() {
        assumeTrue("Real AndroidX FileProvider requires POSIX canonical paths; Android device verification remains NOT_RUN", File.separatorChar == '/')
        val image = requireNotNull(repository().createCameraTempImage())
        val fileUri = Uri.parse(image.fileUriString)
        val captureUri = Uri.parse(image.captureUriString)
        val file = File(fileUri.path!!)
        assertEquals("file", fileUri.scheme)
        assertTrue(file.name.startsWith("camera_target_"))
        assertTrue(file.name.endsWith(".jpg"))
        assertEquals("content", captureUri.scheme)
        assertEquals("${context.packageName}.fileprovider", captureUri.authority)
        assertEquals(FileProvider.getUriForFile(context, captureUri.authority!!, file).toString(), image.captureUriString)
        assertFalse(file.exists())
        file.writeBytes(byteArrayOf(4, 0, 6))
        assertArrayEquals(file.readBytes(), context.contentResolver.openInputStream(captureUri)!!.use { it.readBytes() })
    }

    @Test fun contentStreamCopyPreservesActualBytes() = runTest(dispatcher) {
        val bytes = byteArrayOf(13, 10, 0, -128, 7)
        val uri = Uri.parse("content://acquisition.fixture/image")
        // Labelled resolver stream fixture; this does not certify AndroidX provider mapping.
        org.robolectric.Shadows.shadowOf(context.contentResolver).registerInputStream(uri, bytes.inputStream())
        val result = repository().copyUriToCache(uri.toString())
        val cached = File(Uri.parse(result).path!!)
        assertTrue(cached.name.startsWith("target_photo_"))
        assertArrayEquals(bytes, cached.readBytes())
    }

    @Test fun cameraBoundaryForwardsAuthorityAndSeparateFileAndCaptureUris() {
        io.mockk.mockkStatic(FileProvider::class)
        var captured: File? = null
        try {
            every { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", any()) } answers {
                captured = thirdArg<File>()
                Uri.parse("content://${context.packageName}.fileprovider/cache_images/${captured!!.name}")
            }
            val image = requireNotNull(repository().createCameraTempImage())
            val file = requireNotNull(captured)
            assertEquals(Uri.fromFile(file).toString(), image.fileUriString)
            assertEquals("content://${context.packageName}.fileprovider/cache_images/${file.name}", image.captureUriString)
            assertTrue(file.name.startsWith("camera_target_"))
            assertEquals(context.cacheDir.canonicalFile, file.parentFile!!.canonicalFile)
            assertFalse(file.exists())
        } finally { io.mockk.unmockkStatic(FileProvider::class) }
    }

    @Test fun unavailableCameraProviderPreservesNullableFailure() {
        val ctx = object : ContextWrapper(context) { override fun getPackageName() = "missing.acquisition" }
        assertNull(repository(ctx).createCameraTempImage())
    }
}
