package com.eli.ballisticspec.data.repository

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.Result
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AndroidImageFileRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val dispatcher = StandardTestDispatcher()
    private val repository = AndroidImageFileRepository(context, dispatcher)

    @Test
    fun copyKeepsBytesAndRequestedPrefix() = runTest(dispatcher) {
        val bytes = byteArrayOf(38, 15, 0, -35)
        val source = cacheFile("document.jpg", bytes)
        val copied = repository.copyUriToCache(Uri.fromFile(source).toString(), prefix = "profile_photo_")
        check(copied is Result.Success)
        val destination = File(requireNotNull(Uri.parse(copied.data).path))

        assertTrue(destination.name.startsWith("profile_photo_"))
        assertArrayEquals(bytes, destination.readBytes())
        assertArrayEquals(bytes, source.readBytes())
    }

    @Test
    fun cleanupDeletesOnlyOwnedCacheNames() = runTest(dispatcher) {
        val profile = cacheFile("profile_photo_fixture.jpg")
        val camera = cacheFile("camera_target_fixture.jpg")
        val unrelated = cacheFile("document_fixture.jpg")

        repository.deleteTempImage(null)
        repository.deleteTempImage(Uri.fromFile(profile).toString())
        repository.deleteTempImage(Uri.fromFile(camera).toString())
        repository.deleteTempImage(Uri.fromFile(unrelated).toString())

        assertFalse(profile.exists())
        assertFalse(camera.exists())
        assertTrue(unrelated.exists())
    }

    private fun cacheFile(name: String, bytes: ByteArray = byteArrayOf(1)): File =
        File(context.cacheDir, name).apply { writeBytes(bytes) }
}
