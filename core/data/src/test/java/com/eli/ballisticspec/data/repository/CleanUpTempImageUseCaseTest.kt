package com.eli.ballisticspec.data.repository

import android.net.Uri
import com.eli.ballisticspec.domain.usecase.CleanUpTempImageUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CleanUpTempImageUseCaseTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var useCase: CleanUpTempImageUseCase

    @Before
    fun setUp() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val fileRepository = AndroidImageFileRepository(context, testDispatcher)
        useCase = CleanUpTempImageUseCase(fileRepository)
    }

    @Test
    fun invoke_deletes_file_starting_with_profile_photo() = runTest(testDispatcher) {
        val tempFile = tempFolder.newFile("profile_photo_12345.jpg")
        assertTrue(tempFile.exists())

        useCase(Uri.fromFile(tempFile).toString())

        assertFalse(tempFile.exists())
    }

    @Test
    fun invoke_does_not_delete_file_not_starting_with_profile_photo() = runTest(testDispatcher) {
        val tempFile = tempFolder.newFile("target_image_12345.jpg")
        assertTrue(tempFile.exists())

        useCase(Uri.fromFile(tempFile).toString())

        assertTrue(tempFile.exists())
    }

    @Test
    fun invoke_with_null_uri_completes_safely() = runTest(testDispatcher) {
        useCase(null)
    }

    @Test
    fun invoke_with_non_file_scheme_completes_safely() = runTest(testDispatcher) {
        useCase("content://media/external/images/media/1")
    }

    @Test
    fun invoke_with_non_existent_file_completes_safely() = runTest(testDispatcher) {
        val nonExistentPath = File(tempFolder.root, "profile_photo_missing.jpg")
        assertFalse(nonExistentPath.exists())

        useCase(Uri.fromFile(nonExistentPath).toString())
        assertFalse(nonExistentPath.exists())
    }
}
